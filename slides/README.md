# CourseQ — Presentation Slides

**File:** `courseqa-defence-slides.html` — a self-contained **19-slide** presentation (HTML + CSS + a
few lines of JavaScript), updated on 21 December 2026 to include the mid-term change requests
**CR-5A — Answer Feedback** and **CR-5B — Course-Scoped Filtering**, updated on 22 December
2026 with the verified official CR state, the evening audit-fix summary and the revised personal
schedule, and updated on 23 December 2026 with the final-verification status (slides 15, 17, 18).
No internet, no extra software
and no build step are needed.

## How to open and present

1. Double-click `courseqa-defence-slides.html` (it opens in Chrome/Safari/Edge), or run:

   ```bash
   open "/Users/mac/Documents/School Files/3rd Year/1st Sems/2 weeks project/course-qa/slides/courseqa-defence-slides.html"
   ```

2. Press **F11** (or ⌘ + Ctrl + F) for full screen.
3. Navigate with **→ / Space / Page Down** (next) and **← / Page Up** (previous); **Home / End** jump
   to the first/last slide. The **Prev / Next** buttons and the progress bar are at the bottom-right.
4. Deep link to a slide: add `#slide=9` to the address (e.g. `…slides.html#slide=9`).

## Export to PDF (for submission or printing)

In Chrome: **⌘ + P** → Destination **Save as PDF** → Layout **Landscape** → Margins **None** →
tick **Background graphics** → Save. The print stylesheet puts one slide per landscape page and
hides the navigation buttons.

## Suggested timing (for the 5–8 minute defence)

| Slides | Time | Purpose |
|--------|------|---------|
| 1–2 | 0:40 | Title, problem and solution |
| 3–4 | 0:50 | Roles and scope against Topic 5 requirements |
| 5–6 | 0:50 | Stack and architecture |
| 7–8 | 0:50 | Database design (9 tables) and document pipeline |
| 9–10 | 0:50 | Search formulas and history / privacy |
| 11–12 | 1:00 | **Official mid-term changes: CR-5A Answer Feedback (incl. instructor Low-Satisfaction → Convert to FAQ), CR-5B strict Course-Scoped Filtering** (with screenshots 09/11/12/14) |
| 13 | 0:35 | Security engineering |
| 14–15 | 0:45 | Screenshot and test evidence (134 / 15 / 28 / 26) |
| 16–17 | 0:50 | Real problems fixed, honest status |
| 18–19 | 0:25 | Next steps → hand over to live demo / Q&A |

(≈ 7 minutes in total — within the 5–8 minute defence window. If time is short, slides 11–12 can be
summarised in one sentence and demonstrated live instead.)

For the **3–5 minute live demo** after the slides, follow
`docs/07-defence/11-progress-demo-script.md`.

## Editing the slides

The deck is plain HTML: each slide is a `<section class="slide">…</section>` block in
`courseqa-defence-slides.html` (the first one also has class `title-slide`). Edit the text directly,
keep the classes, save, refresh the browser. The screenshots on slides 12, 14 and 15 are loaded
from `../docs/screenshots/` (relative path), so keep the `slides/` folder inside the repository.
(Slide 11 is text-only; slide 12 shows `09-student-course-faqs.png` and `10-admin-feedback.png`.)

**Keep numbers accurate:** test counts shown (**134 backend, 15 frontend, 28 E2E, 35 manual**, 9 tables,
16 foreign keys, 50 commits) match `docs/03-testing/test-plan-and-results.md` as of 23 December 2026 —
update both if tests change. The schedule shown on slides 17–18 reflects the final personal plan
(Wed 23 Dec final development day completed, Thu 24 Dec peer testing, Fri 25 Dec defence; official
day-number milestones kept, conflict with the earlier Wed 23 Dec personal deadline flagged in
`docs/00-project-management/development-plan.md` §3a).
