# 3. Technology Stack — Every Technology Used and Why

All versions below are taken from the actual build files (`backend/pom.xml`, `frontend/package.json`,
`env`/verified commands) on 18 December 2026.

## 3.1 Languages

| Technology | Version | Where it is used | Why selected |
|------------|---------|------------------|--------------|
| **Java** (object-oriented programming language) | Oracle JDK 27 (`jdk-27.jdk`) | Backend source (`*.java`) | Already installed and working on this Mac; Spring Boot 4.2 officially supports Java 27 (verified from `start.spring.io` metadata, which lists 17, 21, 25, 27). Earlier attempts to install Java 21 (a Long-Term Support release) failed on the slow network; using the existing JDK 27 avoided another large download. |
| **SQL** (Structured Query Language — language for relational databases) | MySQL dialect (MySQL 8.4) | `database/*.sql`, native queries in `KnowledgeChunkRepository`, JPQL in repositories | Required by the topic; relational integrity fits users/courses/documents/chunks/history; FULLTEXT gives an inverted index built into MySQL. |
| **JavaScript** (language of the browser) | ECMAScript 2020+ via Node 26 / modern browsers | All Vue `.vue` `<script setup>` blocks, `src/**/*.js` | Required stack; plain JavaScript (not TypeScript) matches the student's background and keeps files approachable. |
| **HTML** (Hypertext Markup Language — web page structure) | HTML5 | `frontend/index.html`, `<template>` sections of `.vue` files | Base structure of the single-page application. |
| **CSS** (Cascading Style Sheets — visual styling) | Modern CSS (custom properties, grid, flexbox) | `frontend/src/styles/main.css`, scoped component classes | Consistent academic design system (palette, cards, highlights) without a second UI framework. |
| **YAML** (YAML Ain't Markup Language — readable configuration format) | YAML 1.1 | `backend/src/main/resources/application.yml`, test config | Spring Boot's standard configuration format. |
| **Markdown** | CommonMark-like (our own parser handles `#`, lists, code fences, links, bold) | Docs, sample `.md` uploads | Standard for documentation; also one of the four supported upload formats. |

## 3.2 Backend libraries and tools (from `backend/pom.xml`)

| Technology | Version | Purpose in CourseQ | Why this choice |
|------------|---------|--------------------|-----------------|
| **Spring Boot** (framework that auto-configures a Spring application) | **4.2.1** (parent `spring-boot-starter-parent`) | Application bootstrap, dependency management, embedded Tomcat (web server), sensible defaults | Standard for Java web backends taught in the course; parent POM manages compatible library versions. `4.2.0.RELEASE` from Initializr's version id did **not** exist on Maven Central (404) — verified and used `4.2.1`. |
| `spring-boot-starter-webmvc` | BOM-managed | REST controllers, JSON via Jackson, multipart uploads, embedded Tomcat | Boot 4 renamed the old `spring-boot-starter-web` to **`spring-boot-starter-webmvc`** (verified from Initializr output). |
| `spring-boot-starter-security` | BOM-managed | Filter chain, authentication manager, `@PreAuthorize`, BCrypt encoder | Battle-tested security framework; avoids hand-written security filters. |
| `spring-boot-starter-data-jpa` | BOM-managed | Repositories, Hibernate ORM (Object–Relational Mapping), HikariCP connection pool, transaction management | Less boilerplate than raw JDBC; `ddl-auto=validate` checks entities against `init.sql`. |
| `spring-boot-starter-validation` | BOM-managed | Jakarta Bean Validation annotations on DTO records (`@NotBlank`, `@Size`, `@Email`, `@Pattern`, `@Min`, `@Max`) | Declarative request validation that returns field-level errors. |
| **Hibernate ORM** | pulled by Boot 4.2.1 | Implements JPA (Java Persistence API) mapping | Standard JPA provider. |
| **MySQL Connector/J** (`com.mysql:mysql-connector-j`) | BOM-managed (runtime) | JDBC (Java Database Connectivity) driver | Official MySQL driver. |
| **Apache PDFBox** | **3.0.8** | `PdfTextExtractor`: `Loader.loadPDF`, `PDFTextStripper` page by page | Recommended in the topic bank; reliable text-based PDF extraction with real page numbers. |
| **Apache POI** (`poi-ooxml`) | **6.0.1** | `DocxTextExtractor`: `XWPFDocument`, paragraphs, `getStyle()` headings, tables | Recommended in the topic bank; preserves headings & tables. |
| **JJWT** (`jjwt-api`, `jjwt-impl`, `jjwt-jackson`) | **0.13.0** | `JwtService`: build and verify HMAC-SHA256 tokens | Clean modern API; avoids writing cryptography by hand. |
| **Apache Maven** | **3.10.3** | Build, dependency resolution, `mvn test`, `mvn spring-boot:run`, `mvn package` | Standard Java build tool; installed manually (checksum-verified) into `~/tools/` because it was missing. |
| **Jackson** | 3.x (Boot default) + 2.x (pulled by jjwt-jackson) | JSON serialisation of DTOs | Default Spring Boot 4 JSON library. |
| **SLF4J + Logback** | Boot default | Logging (`log.info`, `log.warn`, `log.error`) | Default Spring Boot logging. |
| **HikariCP** | Boot default | JDBC connection pool | Fast, default pool. |
| **Apache Tomcat** | Boot default (embedded) | HTTP server on port 8080 | Default embedded container. |

## 3.3 Backend testing tools

| Technology | Version | Purpose |
|------------|---------|---------|
| **JUnit 5** (Jupiter) | Boot-managed | Unit & integration test framework (`@Test`, `@BeforeEach`, assertions) |
| **Mockito** | Boot-managed | Mock `FaqRepository` in `FaqMatcherTest` |
| **Spring Boot Test** (`spring-boot-starter-*-test` starters: webmvc-test, data-jpa-test, security-test, validation-test) | Boot 4.2.1 | `@SpringBootTest`, `MockMvc` request simulation, `spring-security-test` `springSecurity()` configurer |
| **MockMvc** | spring-test | Sends real HTTP requests through the filter chain to controllers without opening a port |
| **JsonPath** (`com.jayway.jsonpath`) | test classpath | Reads fields from JSON responses in tests |
| **Spring Test `ReflectionTestUtils`** | spring-test | Sets private `id` fields on entities in unit tests |
| **Hamcrest** | test classpath | Matchers (`hasSize`, `containsString`, `greaterThanOrEqualTo`) |

## 3.4 Database

| Technology | Version | Purpose | Why |
|------------|---------|---------|-----|
| **MySQL Community Server** | **8.4.13 LTS** (Homebrew `mysql@8.4`, keg-only) | Relational database storing all **9 tables** (8 before CR-5A); InnoDB engine | Required by the topic; LTS (Long-Term Support) release; InnoDB gives transactions, foreign keys and FULLTEXT indexes. |
| **MySQL FULLTEXT index (InnoDB)** | built-in | Inverted index on `knowledge_chunks(content, section_title)` searched with `MATCH … AGAINST (… IN BOOLEAN MODE)` | No extra search server to install; mandatory feature satisfied with MySQL alone. |
| `mysql` command-line client | 8.4.13 | Runs `init.sql` / `init-test.sql`, ad-hoc verification queries | MySQL Workbench was not actually installed; CLI is scriptable and reproducible. |

**Verified InnoDB FULLTEXT facts that shaped the design:** default `innodb_ft_min_token_size = 3`
(words shorter than 3 characters are not indexed), a default English stopword list is ignored, there
is **no stemming** (so `normaliz*` prefix wildcards are used), and **new rows become visible to
`MATCH` only after the writing transaction commits**.

## 3.5 Frontend libraries and tools (from `frontend/package.json`)

| Technology | Version | Purpose in CourseQ | Why |
|------------|---------|--------------------|-----|
| **Vue** | **3.5.47** | Component framework (`<script setup>`, `ref`, `computed`, `watch`, `onMounted`) | Required stack; approachable single-file components. |
| **Element Plus** | **2.14.9** | UI (User Interface) component library: tables, dialogs, drawers, forms, selects, tags, tooltips, messages | Required stack; consistent professional look; saves implementing accessible widgets by hand. |
| **@element-plus/icons-vue** | **2.3.2** | Sidebar menu icons | Official icon set. |
| **Vue Router** | **5.7.5** | Client-side routing, lazy `import()` views, `meta.roles`, navigation guard | Standard Vue routing; role-based page access. |
| **Pinia** | **4.1.1** | State management store (`useAuthStore`: token, user, role, homePath) | Official Vue state library. |
| **Axios** | **1.22.0** | HTTP (Hypertext Transfer Protocol) client with interceptors | One place to add the JWT header and normalise errors. |
| **Vite** | **8.4.4** | Dev server (port 5173) with `/api` proxy, production bundler | Required toolchain for Vue 3; instant dev startup. |
| **@vitejs/plugin-vue** | **6.1.1** | Compiles `.vue` files | Official Vue plugin. |
| **Vitest** | **5.1.2** | Frontend unit test runner | Native Vite integration. |
| **@vue/test-utils** | **2.6.0** | Mounts Vue components in tests (`mount(HighlightText, …)`) | Official Vue testing utility. |
| **jsdom** | **31.3.0** | Simulated browser DOM (Document Object Model) for Vitest | Lets component tests run in Node. |
| **playwright-core** | **1.66.1** | Drives the locally installed Google Chrome headlessly for the E2E (end-to-end) smoke test | No browser download needed; uses the student's real Chrome. |

## 3.6 Runtime tools and platform

| Tool / Platform | Version | Role |
|-----------------|---------|------|
| macOS (Darwin) on Apple Silicon (arm64) | Darwin 27.0.0, M1, 8 GB RAM | Development and runtime machine |
| Node.js | 26.15.1 (`/usr/local/bin/node`) | Runs Vite, npm, Vitest, Playwright script |
| npm | 11.21.3 | Installs frontend dependencies, runs scripts |
| Homebrew | 7.0.21 (`/opt/homebrew`) | Installed MySQL 8.4 |
| Git | 2.54.0 (Apple Git-157) | Version control; repository initialised 18 Dec 2026, **51 commits** across 18, 19, 21, 22 and 23 Dec (author Giftuju), pushed to GitHub (`Giftuju/Topic-5`); each real work day adds verified commits |
| Google Chrome | installed in `/Applications` | Browser for E2E test and manual demo |
| Python 3 | 3.9.6 (system) | Small helper only (e.g. creating two invalid sample files); not part of the application |

## 3.7 Alternatives considered and rejected (with honest reasons)

| Alternative | Why not chosen |
|-------------|----------------|
| Installing Java 21 | Two earlier downloads failed on the network; Spring Boot 4.2 supports the already-installed Java 27. |
| Gradle as build tool | Maven is the conventional choice in the topic bank and easier to explain (`pom.xml`); Maven 3.10.3 downloaded in seconds. |
| Thymeleaf server-rendered pages | The intended stack and topic bank specify Vue + Spring Boot separation. |
| Session-based login instead of JWT | JWT is stateless and fits the SPA + Axios pattern cleanly; a DB re-check each request keeps it safe. |
| Elasticsearch / vector database / SQLite FTS | Optional extensions; extra services to install and defend; MySQL FULLTEXT + Java re-ranking already meets every mandatory requirement. |
| LLM-generated answers | Optional; the brief prefers finishing and verifying the full-text retrieval system first. The code is structured so an answer-synthesis layer could consume `SearchResponse` later. |
| Lombok (annotation processor generating getters) | Hidden generated code is harder to explain at defence; explicit getters/setters are used instead. |
| Docker / containers | Not needed; native macOS setup keeps the toolchain small and transparent. |

## 3.8 Version-compatibility checks actually performed

1. `start.spring.io/metadata/client` → Boot 4.2.0 default, Java 17/21/25/**27** offered, starters named `spring-boot-starter-webmvc` and `*-test` variants.
2. Maven Central HEAD requests → `spring-boot-starter-parent` `4.2.0.RELEASE` = 404, `4.2.0` and **`4.2.1`** = 200.
3. Maven Central metadata → `pdfbox 3.0.8`, `poi-ooxml 6.0.1`, `jjwt 0.13.0` are the latest stable versions.
4. `npm view <pkg> version` → versions listed in §3.5; installed and exercised by `npm run build` and `npm test`.
5. MySQL `SELECT @@innodb_ft_min_token_size` → 3; `SHOW INDEX FROM knowledge_chunks` → FULLTEXT on `content`, `section_title`.
6. Hibernate `ddl-auto: validate` starts successfully against `database/init.sql` — entities match the SQL schema exactly.
