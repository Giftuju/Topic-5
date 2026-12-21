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
│   course dropdown grouped by DOCUMENT CATEGORY (Computer Science, …)          │
│   Hint: choosing a course limits the search to that course's FAQs and         │
│   passages — general FAQs are not recalled (CR-5B strict)                     │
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
This search was saved to your personal query history (entry #1).
┌ Was this answer helpful?  (CR-5A) ─────────────────────────────────────────┐
│ [ optional comment textarea, 500 max ]                                      │
│ [ Helpful ]  [ Not helpful ]                                                │
│ after saving: "Thanks — you rated this answer [Helpful]" + comment +        │
│               [Change feedback]                                             │
└────────────────────────────────────────────────────────────────────────────┘
```
States:
* Loading: skeleton card.
* No results: empty state with actionable tips (fewer keywords, spelling, remove course filter, ask instructor) — the feedback card is still shown because the unanswered query is saved to history.
* Error: red alert with backend message.
* Relevance tooltip shows the four score components (full-text, coverage, phrase, section).
* Sending a rating: buttons show a loading spinner; failure shows an error toast and the form stays.

## 3. Student — My History — `views/student/HistoryView.vue` · screenshot `06-student-history-detail.png`

```
My query history                                        [Ask a new question]
Filter by course: [ All courses ▾ ]          (CR-5B — reloads from the server)
┌ Question │ Course filter │ Results │ Feedback │ Asked at │ Actions ─────────────────────────┐
│ database normalization?  │ All courses │ 5 passages [1 FAQ] │ [Helpful] │ Dec 21… │ View │ Run again │ Delete │
│ capital of France?       │ DS310 …     │ 0 passages         │ [Not helpful] │ …  │ View │ Run again │ Delete │
└────────────────────────────────────────────────────────────────────────────────────────────┘
                                              ‹ 1 2 › pagination

Drawer (View):
┌ Query history entry ────────────────────────────────────────────────────── X ─┐
│ "What is database normalization?"   Asked …, filter, 54 ms                      │
│ Your feedback: [Helpful] Dec 21, 2026 10:13 AM   "Clear explanation…"          │
│ [Change feedback]                                                               │
│   …or, if not rated yet: "Was this answer helpful?" [comment] [Helpful] [Not helpful] │
│ FAQ answer shown at the time  [card; warning if FAQ deleted]                    │
│ Passages shown at the time (5) [cards; warning if doc removed]                  │
└─────────────────────────────────────────────────────────────────────────────────┘
```
States: empty text changes when a course filter is active ("You have not asked any questions for this course."); the Feedback column shows "—" when no rating exists.

## 3a. Student — Course FAQs — `views/student/FaqBrowseView.vue` · screenshot `09-student-course-faqs.png` (CR-5B)

```
Course FAQs                                                        [Ask a question]
Standard questions and answers published by your instructors. Choose a course to see only that
course's FAQs; general FAQs are shown when no course is selected  (CR-5B strict).
┌ [ All courses ▾ ]  [ Filter by keyword ]  [ Refresh ]   (2 FAQ(s) for CS301) ──┐
┌ STANDARD ANSWER ───────────────────────────────────────────────────────────────┐
│ What is database normalization?                                                │
│ <answer text>                                            [Database Systems]     │
└────────────────────────────────────────────────────────────────────────────────┘
… one card per visible FAQ
```
States: loading overlay on the list; empty card ("No FAQs are available for this selection yet.") when the selection/keyword matches nothing. With a course selected the list contains **only that course's FAQs** (general and other-course FAQs are excluded).

## 3b. Instructor/Admin — Low-Satisfaction Questions — `views/instructor/LowSatisfactionView.vue` · screenshots `11`, `12`, `13` (CR-5A, official flow)

```
Low-Satisfaction Questions                                            [Refresh]
Questions that students rated Not helpful (CR-5A answer feedback). You see only questions asked
with one of your own courses selected. Convert a question into an official FAQ …
┌ Low-satisfaction questions: 1 ┐  ┌ Not helpful ratings: 1 ───────────────────┐
│ questions with ≥ 1 Not helpful │  │ 0 helpful rating(s) on the same questions │
└────────────────────────────────┘  └───────────────────────────────────────────┘
┌ [ All my courses ▾ ]  1 question(s) ─────────────────────────────────────────────────────────┐
│ Question                        │ Course        │ Ratings        │ Last feedback │ Official FAQ     │ Actions            │
│ What is the capital of France?  │ DS310 — Intro │ [1 not helpful]│ Dec 22 …      │ Not converted yet│ [Convert to FAQ]   │
│ Student comment: "No matching…" │               │                │               │                  │ (or [Open FAQ Mgmt]│
│                                 │               │                │               │ FAQ #100         │  when FAQ exists)  │
└──────────────────────────────────────────────────────────────────────────────────────────────┘

Dialog "Convert to official FAQ" (opened with ONE click, prefilled):
┌ Rated "Not helpful" 1 time(s). The form is prefilled from the student question — review it and write the official answer. ┐
│ Question (prefilled, editable — required)      [ What is the capital of France?            ] │
│ Official answer (required — write the reviewed standard answer)  [                        ] │
│ Keywords (prefilled from the search terms)     [ capital, france                            ] │
│ Course [ DS310 — Introduction to Data Science ▾ ]   Linked material [ No specific material ▾] │
│ Priority [ 10 ]   Active [ on ]                                                            │
│                                                              [ Cancel ]  [ Save official FAQ ] │
└─────────────────────────────────────────────────────────────────────────────────────────────┘
```
States: empty text "No low-satisfaction questions yet — every rated answer was marked helpful." (or "for this course" when filtered); dialog shows an inline error for a missing answer or a 409 duplicate message. Administrators additionally see questions asked with "All courses" (labelled "No course filter (admin only)") and can convert them into a general FAQ.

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
┌ Users ┐ ┌ Categories & courses ┐ ┌ Documents ┐ ┌ Knowledge chunks ┐ ┌ FAQs ┐ ┌ Student queries ┐ ┌ Answer feedback ┐
┌ Most frequent student questions (anonymous) ┐ ┌ Unanswered questions (knowledge gaps) ┐
┌ Recently uploaded documents ───────────────────────────────────────────────────────────┐
┌ Recent answer feedback (CR-5A) · screenshot `10-admin-feedback.png` ───────────────────┐
│ Question asked │ Rating ([Helpful]/[Not helpful]) │ Comment │ When   (no student names)│
└─────────────────────────────────────────────────────────────────────────────────────────┘
```
The **Answer feedback** card shows the total number of ratings and "N helpful · M not helpful".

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
| Student | Ask / Search · **Course FAQs** · Course Materials · My History (+ header: My Profile, Sign out) |
| Instructor | Dashboard · My Documents · FAQ Management · **Low Satisfaction** (Low-Satisfaction Questions, CR-5A) · Knowledge Search |
| Admin | Dashboard · Users · Categories · Courses · Document Repository · FAQ Management · **Low Satisfaction** |
