# CourseQ — Presentation Slides

**File:** `courseqa-defence-slides.html` — a self-contained 17-slide presentation (HTML + CSS + a
few lines of JavaScript). No internet, no extra software and no build step are needed.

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
| 7–8 | 0:50 | Database design and document pipeline |
| 9–11 | 1:00 | Search formulas, FAQ rules, history, security |
| 12–13 | 0:40 | Screenshot and test evidence |
| 14–15 | 0:50 | Real problems fixed, honest status |
| 16–17 | 0:30 | Next steps → hand over to live demo / Q&A |

For the **3–5 minute live demo** after the slides, follow
`docs/07-defence/11-progress-demo-script.md`.

## Editing the slides

The deck is plain HTML: each slide is a `<section class="slide">…</section>` block in
`courseqa-defence-slides.html` (the first one also has class `title-slide`). Edit the text directly,
keep the classes, save, refresh the browser. The screenshots on slides 12–13 are loaded from
`../docs/screenshots/` (relative path), so keep the `slides/` folder inside the repository.

**Keep numbers accurate:** test counts shown (118 backend, 12 frontend, 14 E2E, 26 manual) match
`docs/03-testing/test-plan-and-results.md` as of 21 December 2026 — update both if tests change.
