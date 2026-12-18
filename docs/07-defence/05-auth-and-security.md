# 7. Authentication and Authorization Implementation

* **Authentication** = proving *who you are* (login).
* **Authorization** = deciding *what you are allowed to do*.
* **RBAC (Role-Based Access Control)** = permissions attached to roles instead of individuals.

CourseQ implements authentication with **JWT (JSON Web Token — a signed, compact token that proves
who the caller is)** + **BCrypt** password hashing, and authorization with **`@PreAuthorize` role
checks plus service-level ownership checks**.

## 7.1 Where each piece lives

| File | Role in auth |
|------|--------------|
| `config/SecurityConfig.java` | `PasswordEncoder` (BCrypt), `DaoAuthenticationProvider`, `AuthenticationManager`, `SecurityFilterChain`, CORS (Cross-Origin Resource Sharing), JSON 401/403 writers, `@EnableMethodSecurity` |
| `security/UserPrincipal.java` | Implements Spring Security `UserDetails`; carries `id, username, passwordHash, fullName, role, active`; authorities = `ROLE_<role>` |
| `security/CustomUserDetailsService.java` | `loadUserByUsername` → loads `User` from DB for the password check at login |
| `security/JwtService.java` | `generateToken(UserPrincipal)` and `extractUserId(token)` (verifies signature + expiry) |
| `security/JwtAuthenticationFilter.java` | `OncePerRequestFilter` executed before `UsernamePasswordAuthenticationFilter`; reads `Authorization: Bearer …`, validates, reloads user, sets `SecurityContext` |
| `security/CurrentUser.java` | `require()` returns the authenticated `UserPrincipal`; `id()` shortcut; throws 401 if anonymous |
| `auth/AuthController.java` | `POST /api/auth/login` (public), `GET /api/auth/me`, `PUT /api/auth/me/password` |
| `auth/AuthService.java` | `login()` via `AuthenticationManager`; `currentUserInfo()`; `changePassword()` |
| `auth/AuthDtos.java` | `LoginRequest`, `UserInfo`, `LoginResponse`, `ChangePasswordRequest` (Bean Validation) |
| `user/PasswordPolicy.java` | Shared regex + message for passwords |
| `user/AdminUserController.java`, `user/UserService.java` | `/api/admin/users` — ADMIN-only management |

## 7.2 Login — step by step with real code references

```
POST /api/auth/login   { "username": "student1", "password": "Student@123" }
```

1. `SecurityConfig.securityFilterChain` permits this single POST route; every other route requires
   authentication.
2. `AuthController.login(@Valid @RequestBody LoginRequest request)` checks `@NotBlank`/`@Size` on
   username and password.
3. `AuthService.login()` calls `authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(username, password))`.
4. The `DaoAuthenticationProvider` created in `SecurityConfig.authenticationProvider(...)` calls
   `CustomUserDetailsService.loadUserByUsername(username)` → `UserRepository.findByUsername` →
   `UserPrincipal.from(user)` (password hash + role + active flag).
5. `DaoAuthenticationProvider` checks `isEnabled()` (the `active` column) and compares the password
   with the stored BCrypt hash using `BCryptPasswordEncoder.matches`.
6. On success `AuthService` loads the `User`, calls `jwtService.generateToken(principal)`, and returns:
   ```json
   { "token": "eyJhbGciOiJIUzI1NiJ9...", "tokenType": "Bearer", "expiresInSeconds": 7200,
     "user": { "id": 4, "username": "student1", "fullName": "Chidi Okeke",
               "email": "student1@campus.edu", "role": "STUDENT" } }
   ```
7. On **any** `AuthenticationException` (unknown username, wrong password, disabled account) the
   service throws `UnauthorizedException("Invalid username or password")` → 401 `UNAUTHORIZED`.
   The identical message prevents attackers from discovering valid usernames.

### JWT content and signing (`JwtService`)

* Algorithm: **HMAC-SHA256** (`Jwts.SIG.HS256`) — a signature using a shared secret key
  (`Keys.hmacShaKeyFor(secret.getBytes(UTF_8))`).
* Claims: `sub` = user id (string), `username`, `role`, `iat` (issued at), `exp` (expiry).
* Lifetime: `app.security.jwt.expiration-minutes` (default **120 min** → `expiresInSeconds` 7200).
* Secret: `app.security.jwt.secret` environment variable, development default in `application.yml`.
  `JwtService` constructor refuses to start if the secret is **shorter than 32 bytes** (256 bits,
  the minimum for HS256) or if expiry is not positive.
* Example payload (decoded, from the real smoke test):
  `{"sub":"1","username":"admin","role":"ADMIN","iat":1797556860,"exp":1797564060}`.

## 7.3 Every later request — `JwtAuthenticationFilter`

```java
String header = request.getHeader("Authorization");
if (header != null && header.startsWith("Bearer ")
        && SecurityContextHolder.getContext().getAuthentication() == null) {
    String token = header.substring(BEARER_PREFIX.length()).trim();
    try {
        Long userId = jwtService.extractUserId(token);        // signature + expiry verified
        userRepository.findById(userId)
                .filter(user -> user.isActive())              // disabled → stays anonymous
                .ifPresent(user -> {
                    UserPrincipal principal = UserPrincipal.from(user);
                    var authentication = new UsernamePasswordAuthenticationToken(
                            principal, null, principal.getAuthorities()); // ROLE_<role>
                    authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                });
    } catch (JwtException | IllegalArgumentException ex) {
        SecurityContextHolder.clearContext();                 // invalid → anonymous → 401 later
    }
}
filterChain.doFilter(request, response);
```

**Why reload the user from the database on every request?** A token stays valid for two hours.
If an administrator disables a user or changes their role, the change must take effect immediately.
Reloading gives the current `role` and `active` value every time.

**Why is CSRF (Cross-Site Request Forgery) disabled?** CSRF attacks rely on the browser
automatically sending credentials (cookies) with cross-site requests. CourseQ's JWT lives in
`localStorage` and is added explicitly by Axios as an `Authorization` header, which a malicious
site cannot read or attach. Therefore `csrf(csrf -> csrf.disable())` is safe here, and the API is
stateless (`SessionCreationPolicy.STATELESS` — no HTTP session created).

**CORS (Cross-Origin Resource Sharing):** in development, the browser calls the Vite dev server
(`localhost:5173`) which proxies `/api` to `localhost:8080`, so requests are same-origin. As a
safety net `SecurityConfig.corsConfigurationSource()` allows `http://localhost:5173`,
`http://127.0.0.1:5173`, `http://localhost:4173`, `http://127.0.0.1:4173` with methods
GET/POST/PUT/DELETE/OPTIONS and headers `Authorization`, `Content-Type`.

**Security error JSON:** the authentication entry point (401 `UNAUTHENTICATED`) and access-denied
handler (403 `FORBIDDEN`) write the same JSON shape as `ApiError` via a fixed string builder in
`SecurityConfig.writeError(...)` — no sensitive details.

## 7.4 Authorization — three layers of defence

### Layer 1 — URL rules (`SecurityConfig.securityFilterChain`)

```java
.authorizeHttpRequests(auth -> auth
        .requestMatchers(HttpMethod.POST, "/api/auth/login").permitAll()
        .requestMatchers("/error").permitAll()
        .anyRequest().authenticated())
```
Everything else without a valid token → 401.

### Layer 2 — Role rules (`@EnableMethodSecurity` + `@PreAuthorize`)

| Controller / method | Annotation |
|---------------------|------------|
| `AdminUserController` (class) | `@PreAuthorize("hasRole('ADMIN')")` |
| `AdminStatsController.stats` | `@PreAuthorize("hasRole('ADMIN')")` |
| `CourseCategoryController.create/update/delete` | `@PreAuthorize("hasRole('ADMIN')")` |
| `CourseController.create/update/delete` | `@PreAuthorize("hasRole('ADMIN')")` |
| `CourseController.mine` | `@PreAuthorize("hasRole('INSTRUCTOR')")` |
| `DocumentController.upload/list/update/delete/reprocess/chunks` | `@PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")` |
| `FaqController.listForManagement/create/update/delete` | `@PreAuthorize("hasAnyRole('INSTRUCTOR','ADMIN')")` |

`UserPrincipal.getAuthorities()` returns `List.of(new SimpleGrantedAuthority("ROLE_" + role.name()))`
because `hasRole('ADMIN')` automatically expects the `ROLE_` prefix. A denial inside a controller
is mapped by `GlobalExceptionHandler.handleAccessDenied` → 403 `FORBIDDEN`.

### Layer 3 — Ownership and scope rules inside services (cannot be bypassed by calling the API directly)

| Rule | Code location | Result if violated |
|------|---------------|--------------------|
| Students cannot upload | `DocumentService.requireUploadRole` | 403 "Only instructors and administrators can upload documents" |
| Instructor uploads only to courses where `course.instructor.id == me` | `DocumentService.upload` | 403 "You can only upload documents to courses assigned to you" |
| Only the uploader or an ADMIN may edit / move / delete / reprocess / preview chunks | `DocumentService.requireManageAccess` | 403 "You can only manage documents that you uploaded" |
| Students cannot use the management list | `DocumentService.listManaged` | 403 |
| Students only see READY documents; non-READY returns 404 (hides existence) | `DocumentService.get` / `download` | 404 "Document not found" |
| Move document: instructor only to courses assigned to them | `DocumentService.update` | 403 |
| FAQ create: instructor must pass own course; general (NULL course) admin only | `FaqService.resolveCourse` | 403 |
| FAQ edit/delete: admin, or FAQ created by me, or FAQ course is mine | `FaqService.requireManageAccess` | 403 |
| FAQ management list scoped to own courses or own FAQs | `FaqService.listForManagement` | filtered out |
| History read/delete: only `history.user.id == me` | `HistoryService.findOwned` | 403 "You can only view your own query history"; unknown id → 404 |
| Admin user management safeguards | `UserService.update/delete` | 400 own role/disable/delete; 409 last active admin; 409 owns courses/docs/FAQs |
| Category/course deletion guards | `CourseCategoryService.delete`, `CourseService.delete` | 409 with counts |

## 7.5 Password handling

* **Registration/create:** admin supplies password → validated by `PasswordPolicy.REGEX`
  `^(?=.*[a-z])(?=.*[A-Z])(?=.*\d)(?=.*[^A-Za-z0-9]).{8,72}$` → `passwordEncoder.encode(...)` → BCrypt hash stored.
* **Change own password** (`PUT /api/auth/me/password`): current password must match
  (`passwordEncoder.matches`), else 400 `INVALID_CURRENT_PASSWORD`; new must differ from current
  (400 `SAME_PASSWORD`); new encoded and saved.
* **Admin reset password** (`PUT /api/admin/users/{id}/password`): new password validated by policy, encoded.
* **Never returned:** `UserInfo`, `UserResponse`, `UserPrincipal` JSON never expose `passwordHash`.

## 7.6 End-to-end permission proof (from tests and manual checks)

| Scenario | HTTP | Evidence |
|----------|------|----------|
| No token → `GET /api/auth/me` | 401 `UNAUTHENTICATED` | `AuthSecurityIntegrationTest.protectedEndpointsRejectMissingOrInvalidTokens`, MAN-02 |
| Invalid token | 401 | same test, MAN-03 |
| Wrong password / unknown user / disabled account | 401 generic message | IT `wrongPassword…`, `disabledAccountCanNoLongerSignIn` |
| Student POST `/api/categories` | 403 | IT `onlyAdminCanManageCategories`, MAN-04 |
| Student GET `/api/admin/users`, `/api/admin/stats` | 403 | IT `adminEndpointsAreClosed…`, MAN-04 |
| Student POST `/api/documents` | 403 | IT `studentsAndOtherInstructorsCannotUpload…`, MAN-04 |
| instructor2 PUT/DELETE/chunks instructor1's doc | 403 | same IT, MAN-04 |
| student2 GET/DELETE student1's history | 403 | IT `queryHistoryIsPrivateToItsOwner`, MAN-04 |
| instructor1 FAQ in instructor2's course | 403 | IT `instructorsMaintainOnlyFaqsOfTheirOwnCourses`, MAN-21 |
| Admin disables self / changes own role | 400 | IT `userManagementValidatesInputAndProtects…`, MAN-22 |
| `course_app` DB user runs `CREATE TABLE` | denied (1142) | MAN-25 |

## 7.7 Other security decisions (summary for questions)

| Threat | Protection in CourseQ |
|--------|-----------------------|
| Password theft from DB | BCrypt hashes only; cost 10 |
| Brute force timing | Generic error message for all login failures |
| Token tampering | HMAC-SHA256 signature + expiry checked by JJWT |
| Stolen/old token after disable | DB reload each request; `active=false` → anonymous |
| Privilege escalation via API | Role checks + ownership checks server-side (never rely on hidden UI buttons) |
| SQL injection | JPA parameter binding; FULLTEXT query built only from `[a-z0-9]` tokens + `*` |
| Path traversal upload | Server-generated UUID names; `DocumentStorage.resolveSafely` pattern + `startsWith(rootDir)` check; original filename never used on disk |
| Malicious file upload | Extension whitelist, magic-byte check (`%PDF-`), DOCX ZIP entry check, strict UTF-8 + NUL-byte check, 20 MB limit |
| XSS (Cross-Site Scripting) | Document text rendered via Vue text interpolation (`{{ }}`), never `v-html`; highlights are offset ranges rendered as `<mark>`; tested in `HighlightText.spec.js` |
| Sensitive data in errors | `GlobalExceptionHandler` hides stack traces/SQL (generic 500 message); `server.error.include-stacktrace: never` |
| Credentials in Git | `.env` and `.env.*` ignored (`.env.example` has only local defaults); JWT secret overridable via env var |
| DB over-privilege | `course_app` has only SELECT/INSERT/UPDATE/DELETE on `course_qa.*` |
| CSRF | Stateless API with explicit Authorization header, CSRF disabled deliberately |
