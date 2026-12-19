# Git Issue Report Template (Peer Testing)

Copy this template into the Git Issue description when testing a classmate's system (GitHub:
repository → **Issues → New issue**). Attach a real screenshot (drag the PNG into the issue box).
Replace every `<…>` placeholder. Delete this instruction line before submitting.

---

**Title format:** `[Area] Short specific summary`
*(examples of the format only — not real issues: `[Search] PDF citation shows Page 0 for all results`,
`[Upload] DOCX with tables is marked READY but has 0 chunks`)*

```markdown
## Summary
<One or two sentences describing what is wrong.>

## Environment
- System / repository: <partner repo URL>
- Date & time: <YYYY-MM-DD HH:MM>
- Browser / OS: <e.g. Chrome 143 / macOS 27 / Apple M1>
- Role & account used: <e.g. STUDENT, student1>
- Tested on: <local run per README / deployed URL>

## Preconditions
<Data/state needed before the steps, e.g. "One READY document exists in course CS301 with 3 pages.">

## Steps to reproduce
1. <Go to …>
2. <Click …>
3. <Enter …>

## Expected result
<What the requirement / UI text / README says should happen.>

## Actual result
<What really happened. Paste exact error text or wrong values.>

## Evidence
- Screenshot: <attached file name, e.g. peer-search-page0.png>
- Console/network error (if any): <exact message>
- Reproducibility: <2/2 attempts>

## Severity
<Blocker | Major | Minor | Cosmetic>

## Additional notes (optional)
<Suspected cause, related requirement, workaround, similar areas to check.>
```
