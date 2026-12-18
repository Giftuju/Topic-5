# User Interface Wireframes

Low-fidelity wireframes prepared during design. Real screenshots captured by the automated
browser test are in `docs/screenshots/` (referenced under each screen).

Global design language: dark navy sidebar (`#172544`), teal accent (`#0f8f83`), indigo primary
(`#2b5aa7`), light grey page background (`#f4f6fb`), white cards with subtle borders, consistent
Element Plus components, accessible contrast, loading skeletons, empty states and inline errors.

---

## 1. Login — `views/LoginView.vue` · screenshot `01-login.png`

```
┌────────────────────────────────┬──────────────────────────────────────┐
│  CourseQ                       │   Sign in                            │
│  short description             │   [Username ______________________]  │
│  • upload PDF/DOCX/TXT/MD      │   [Password ______________________]  │
│  • ask questions               │   [        Sign in        ]          │
│  • FAQ + cited passages        │   ─── Demonstration accounts ───     │
│  • history & analytics         │   student1  Student@123  Student Use │
│                                │   instructor1 …          Use          │
│                                │   instructor2 …          Use          │
│                                │   admin     Admin@123    Use          │
└────────────────────────────────┴──────────────────────────────────────┘
```
* Error banner above the form; session-expired info toast; "Use" fills credentials for demos.

## 2. Student — Ask / Search — `views/student/StudentSearchView.vue` · screenshot `05-student-search-result.png`

```
┌──────────────────────────────────────────────────────────────────────────────┐
│ [Ask your course materials]  subtitle                                        │
│ [ textarea question (500 max) ] [ All courses ▾ ] [ Search ]                 │
│ Tip: Ctrl+Enter · clickable example question chips                           │
└──────────────────────────────────────────────────────────────────────────────┘
Search terms used: [database] [normalization] · 54 ms
Standard FAQ answers
┌ PRIORITISED STANDARD ANSWER ────────────────────────────────────────────────┐
│ What is database normalization?                                            │
│ <standard answer text>                         FAQ match score 100%        │
└────────────────────────────────────────────────────────────────────────────┘
Relevant passages (5)
┌ (1) CS301 Lecture Notes - Database Systems [CS301]        [Relevance 90] ──┐
│     Page 1 · Chunk 2                                                       │
│     …text with <mark>Database</mark> <mark>normalization</mark>…            │
│     [normalization] [database]                      [Open source document] │
└────────────────────────────────────────────────────────────────────────────┘
…
```
States:
* Loading: skeleton card.
* No results: empty state with actionable tips (fewer keywords, spelling, remove course filter, ask instructor).
* Error: red alert with backend message.
* Relevance tooltip shows the four score components (full-text, coverage, phrase, section).

## 3. Student — My History — `views/student/HistoryView.vue` · screenshot `06-student-history-detail.png`

```
My query history                                        [Ask a new question]
┌ Question │ Course filter │ Results │ Asked at │ Actions ──────────────────┐
│ database normalization?  │ All courses │ 5 passages [1 FAQ] │ Dec 18… │ View │ Run again │ Delete │
└─────────────────────────────────────────────────────────────────────────┘
                                              ‹ 1 2 › pagination

Drawer (View):
┌ Query history entry ─────────────────────────────────────── X ─┐
│ "What is database normalization?"   Asked …, filter, 54 ms      │
│ FAQ answer shown at the time  [card; warning if FAQ deleted]    │
│ Passages shown at the time (5) [cards; warning if doc removed]  │
└─────────────────────────────────────────────────────────────────┘
```

## 4. Student — Course Materials — `views/student/CoursesView.vue`

```
Course materials                                             [Refresh]
┌ CS301 Database Systems ────────────┐ ┌ SE302 Software Engineering ──────┐
│ Computer Science · Dr. Daniel …    │ │ Software Engineering · Dr. …     │
│ description                        │ │ description                      │
│ [3 ready material(s)] [View materials] │ │ [2 ready…] [View materials]   │
└────────────────────────────────────┘ └──────────────────────────────────┘
Dialog: documents list (title, filename · size · chunks · uploaded) [Download]
```

## 5. Instructor — Dashboard — `views/instructor/InstructorDashboard.vue` · screenshot `02-instructor-dashboard.png`

```
Welcome, Dr. Daniel Okafor            [Manage FAQs] [Upload / manage documents]
┌ My documents (2: 2 ready · 0 failed) ┐ ┌ Searchable chunks ┐ ┌ My courses ┐
┌ Recent documents table ──────────────┐ ┌ My courses list ─────────────────┐
│ Title │ Course │ Status │ Chunks │ Uploaded │ CS301 … ready documents     │
└──────────────────────────────────────┘ └──────────────────────────────────┘
```

## 6. Instructor/Admin — Document Management — `components/DocumentManagement.vue` · screenshot `03-instructor-documents.png`

```
Document repository / My documents                       [Upload document]
[All courses ▾] [All statuses ▾] [Search title or file name] [Refresh]
┌ Document (title, filename·size, desc) │ Course │ Status (+error if FAILED) │ Chunks │ [Uploaded by] │ Uploaded │ Actions ┐
│ CS301 Lecture Notes …                  │ CS301  │ [Ready]                   │ 7      │               │ Dec 18   │ Chunks Edit Reprocess Download Delete │
└──────────────────────────────────────────────────────────────────────────────────────────────────────────────────────────┘
Statuses UPLOADED/PROCESSING poll every 2 s until READY/FAILED.

Upload dialog:
  Course (required) [select ▾]
  Document file     [drag & drop / click · PDF DOCX TXT MD · ≤20 MB · no OCR]
  Title (optional)  [________]
  Description       [________]
  [Cancel] [Upload and process]
Chunks drawer: Chunk #1 · Section: … · Pages 2–3 · 210 words · characters 0–1205 + full text
Edit dialog: title, description, course (move; blocked with 409 if an FAQ is linked)
```

## 7. Instructor/Admin — FAQ Management — `components/FaqManagement.vue` · screenshot `04-instructor-faqs.png`

```
FAQ management                                               [New FAQ]
[All courses ▾] [Search question or answer] [Refresh]
┌ Question & answer (answer preview, keywords) │ Course │ Linked material │ Priority │ Status │ Updated │ Actions ┐
Dialog: Question, Standard answer, Keywords, Course (admin: clearable = General),
        Linked material (optional, depends on course), Priority 0–1000, Active switch
```

## 8. Administrator — Dashboard — `views/admin/AdminDashboard.vue` · screenshot `07-admin-dashboard.png`

```
Administration dashboard                              [Refresh statistics]
┌ Users ┐ ┌ Categories & courses ┐ ┌ Documents ┐ ┌ Knowledge chunks ┐ ┌ FAQs ┐ ┌ Student queries ┐
┌ Most frequent student questions (anonymous) ┐ ┌ Unanswered questions (knowledge gaps) ┐
┌ Recently uploaded documents ───────────────────────────────────────────────────────────┐
```

## 9. Administrator — Users / Categories / Courses · screenshot `08-admin-users.png`

```
Users:    filters [role ▾] [search]  table: ID Username Full name Email Role Status Created Actions(Edit, Reset password, Delete)
          dialogs: create user (username, full name, email, password, role),
                   edit (email, full name, role, active), reset password
Categories: table (ID, Name, Description, Courses, Created, Actions) + create/edit dialog
Courses:   table (Code, Name, Category, Instructor, Documents ready/total, Description, Actions) + dialog with category & instructor selects
```

## 10. Profile — `views/ProfileView.vue`

```
My profile
┌ Account details (descriptions) ┐ ┌ Change password ────────────────────┐
│ Full name, username, email,    │ │ Current password [____]             │
│ role tag, user id              │ │ New password [____] (policy hint)   │
│                                │ │ Confirm [____]  [Update password]   │
└────────────────────────────────┘ └─────────────────────────────────────┘
```

## 11. Navigation Map by Role

| Role | Sidebar items |
|------|---------------|
| Student | Ask / Search · Course Materials · My History (+ header: My Profile, Sign out) |
| Instructor | Dashboard · My Documents · FAQ Management · Knowledge Search |
| Admin | Dashboard · Users · Categories · Courses · Document Repository · FAQ Management |
