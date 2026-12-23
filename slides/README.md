# CourseQ — Presentation Slides

**Primary file:** `courseqa-defence-slides.pptx` — the **final 23-slide PowerPoint deck** (16:9 widescreen, 23 December 2026) used for the individual defence. Every slide has **speaker notes** with a short talk track. All text, diagrams and cards are native, editable PowerPoint shapes; the real product screenshots are embedded images.

An earlier 19-slide interactive HTML deck (`courseqa-defence-slides.html`) is kept in this folder as a browser preview. It is not the submitted deck; the PowerPoint version above is the final one.

## How to open and present

1. Double-click `courseqa-defence-slides.pptx` (or run `open` on the file below), or open it in Microsoft PowerPoint:

   ```bash
   open "/Users/mac/Documents/School Files/3rd Year/1st Sems/2 weeks project/course-qa/slides/courseqa-defence-slides.pptx"
   ```

2. Press **F5** (or **⌘ + Shift + Return**) to start the slideshow. Use **→ / Space** for the next slide and **←** to go back.
3. Open **View → Notes Page** (or Presenter View) to read the speaker notes for each slide while rehearsing or presenting.
4. In PowerPoint: **File → Export → PDF** (or **⌘ + P** → Save as PDF) makes a backup/print copy.

## What the 23 slides cover

| Part | Slides | Content |
|------|--------|---------|
| Opening | 1 | Title — CourseQ: from course documents to cited answers |
| **The product** | 2–7 | The problem and insight · scope and requirements · three roles and permissions · the complete workflow in one loop · the journey in five real screens · **annotated real search result explained element by element** |
| **Part 02 — Inside the system** | 8–14 | Technology stack and why · layered architecture with async pipeline and error shape · ERD-style database design (9 tables, 16 foreign keys) · document pipeline (validate → extract → chunk → ready) · explainable retrieval and FAQ rules · worked example of one question through every layer |
| **Part 03 — Changes & safeguards** | 15–18 | CR-5A Answer Feedback & instructor Convert-to-FAQ · CR-5B strict course-scoped filtering · security in depth |
| **Part 04 — Verification & craft** | 19–22 | Testing and verification evidence (134 / 15 / 28 / 35) · design decisions · code map (where the logic lives) |
| Closing | 23 | Summary, repository link and Q&A |

Chapter dividers (slides 8, 15 and 19) include progress bars and the topics covered in that part.

## Editing the PowerPoint

- The deck is designed with the **Avenir Next** family (available on macOS) and **Menlo** for code snippets. If you present on a Windows machine, PowerPoint will substitute similar fonts; for a fully consistent look export a PDF on this Mac first.
- All headings, cards, arrows and diagrams are editable shapes and text boxes — edit the `.pptx` directly in Microsoft PowerPoint.
- Colours: deep navy `#0C1D36`, teal `#0E7490`, blue `#2563EB`, purple `#7D3C98`-family accents, amber `#B45309`, light background `#F5F8FC`.
- Screenshots come from `docs/screenshots/` and were captured by the real-Chrome E2E run (`npm run test:e2e`). Pre-framed copies are embedded in the deck; replacing them is not required unless screenshots are retaken.

## Keeping numbers accurate

Numbers shown in the deck match the documents as of **24 December 2026**: **134** backend tests (77 unit + 57 integration), **15** frontend Vitest tests, **28/28** Chrome E2E checks (0 console errors, 14 screenshots), **35** manual API checks (MAN-01…26 + MAN-27…35), **9 tables / 16 foreign keys**, **54 commits across 18–24 Dec** (17 + 7 + 12 + 11 + 4 + 3 — the last three are the peer-testing fix `bfeb82e`, the peer-testing evidence commit and the editable draw.io ERD commit). Sources: `docs/03-testing/test-plan-and-results.md`, `docs/00-project-management/daily-log.md`, `docs/06-report/final-project-report.md`. If peer-testing fixes add commits or tests, update slides 16 and 20 and the same documents.

The 35 manual checks include the edge cases on slide 6/7: unauthorised access (403), duplicate FAQ question (409), invalid/scanned uploads, unknown course filter (400), and HTML/SQL characters in a query.

## Earlier HTML preview (kept for reference)

`courseqa-defence-slides.html` is a self-contained 19-slide HTML+CSS+JavaScript deck from 22 December. Open it in Chrome/Safari/Edge; arrow keys navigate; `#slide=9` deep-links; printing to PDF puts one slide per landscape page. Its content is the earlier version with status slides; use the PowerPoint above for the final presentation.
