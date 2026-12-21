/**
 * End-to-end browser smoke test (Playwright core driving the locally installed Google Chrome).
 *
 * Prerequisites:
 *   1. MySQL running, database initialized with:  mysql -u root < database/init.sql
 *   2. Backend running on http://localhost:8080  (cd backend && mvn spring-boot:run)
 *   3. Frontend dev server running on http://localhost:5173  (cd frontend && npm run dev)
 *
 * Run:  cd frontend && npm run test:e2e
 *
 * The test walks through the complete core workflow with the real UI:
 *   instructor login -> upload PDF + DOCX -> processing to READY
 *   instructor2 login -> upload TXT + MD
 *   student login -> ask question -> FAQ + cited passages with highlights
 *   student rates the answer (CR-5A answer feedback, with optional comment)
 *   course-filtered keyword search + no-result handling
 *   student history -> feedback tags -> detail snapshot with feedback
 *   history filtered by course (CR-5B) -> student Course FAQs page with strict course scoping (CR-5B)
 *   instructor2: Low-Satisfaction Questions -> Convert to FAQ prefilled form -> save official FAQ (CR-5A)
 *   instructor1: ownership check (does not see instructor2's question)
 *   student1: the converted official FAQ answers the question in course-scoped search
 *   admin login -> dashboard statistics + recent feedback -> Low-Satisfaction page -> user management
 * Screenshots are saved to docs/screenshots for the project report.
 */
import { chromium } from 'playwright-core'
import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const ROOT = path.resolve(__dirname, '../../..')
const SAMPLES = path.join(ROOT, 'samples', 'valid')
const SHOTS = path.join(ROOT, 'docs', 'screenshots')
const BASE_URL = process.env.E2E_BASE_URL || 'http://localhost:5173'
const CHROME =
  process.env.CHROME_PATH || '/Applications/Google Chrome.app/Contents/MacOS/Google Chrome'

fs.mkdirSync(SHOTS, { recursive: true })

const results = []
function check(name, condition, detail = '') {
  results.push({ name, ok: Boolean(condition) })
  console.log(`${condition ? 'PASS' : 'FAIL'}  ${name}${detail ? ' — ' + detail : ''}`)
  if (!condition) throw new Error('E2E check failed: ' + name)
}

async function shot(page, name) {
  await page.screenshot({ path: path.join(SHOTS, name) })
}

/** Waits until Element Plus toast messages have faded so screenshots stay clean. */
async function clearToasts(page) {
  await page
    .waitForFunction(() => document.querySelectorAll('.el-message').length === 0, null, { timeout: 8000 })
    .catch(() => {})
}

async function login(page, username) {
  await page.goto(`${BASE_URL}/login`, { waitUntil: 'networkidle' })
  await page.locator('.demo-table tbody tr', { hasText: username }).getByRole('button', { name: 'Use' }).click()
  await page.getByRole('button', { name: 'Sign in' }).click()
}

async function logout(page) {
  await page.locator('.cq-header__user').click()
  await page.locator('.el-dropdown-menu__item', { hasText: 'Sign out' }).click()
  await page.waitForURL('**/login')
}

async function uploadDoc(page, { course, file, title }) {
  await page.getByRole('button', { name: 'Upload document' }).click()
  const dialog = page.locator('.el-dialog', { hasText: 'Upload course document' })
  await dialog.waitFor({ state: 'visible' })
  await dialog.locator('.el-select').first().click()
  await page.locator('.el-select-dropdown__item:visible', { hasText: course }).first().click()
  await dialog.locator('input[type=file]').setInputFiles(path.join(SAMPLES, file))
  await dialog.getByText('Selected:').waitFor()
  await dialog.locator('input[placeholder*="Defaults to the file name"]').fill(title)
  await dialog.getByRole('button', { name: 'Upload and process' }).click()
  await dialog.waitFor({ state: 'hidden', timeout: 15000 })
  const row = page.locator('.el-table__row', { hasText: title }).first()
  await row.locator('.el-tag', { hasText: 'Ready' }).waitFor({ timeout: 30000 })
}

const browser = await chromium.launch({ executablePath: CHROME, headless: true })
const context = await browser.newContext({ viewport: { width: 1440, height: 900 } })
const page = await context.newPage()

const browserErrors = []
page.on('pageerror', (error) => browserErrors.push('pageerror: ' + error.message))
page.on('console', (message) => {
  if (message.type() === 'error') browserErrors.push('console: ' + message.text() + ' @ ' + (message.location()?.url || 'unknown'))
})
page.on('response', (response) => {
  if (response.status() >= 500) browserErrors.push(`HTTP ${response.status()} ${response.url()}`)
})

try {
  // 1. Login page
  await page.goto(`${BASE_URL}/login`, { waitUntil: 'networkidle' })
  await shot(page, '01-login.png')
  check('login page shows the sign-in form and demo accounts', (await page.locator('.login-card').innerText()).includes('Sign in'))

  // 2. Instructor 1: upload PDF (CS301) and DOCX (SE302)
  await login(page, 'instructor1')
  await page.waitForURL('**/instructor')
  await page.locator('.stat-card').first().waitFor()
  await shot(page, '02-instructor-dashboard.png')

  await page.locator('.el-menu-item', { hasText: 'My Documents' }).click()
  await page.waitForURL('**/instructor/documents')
  await uploadDoc(page, { course: 'CS301', file: 'CS301_Lecture_Notes_Database_Systems.pdf', title: 'CS301 Lecture Notes - Database Systems' })
  await uploadDoc(page, { course: 'SE302', file: 'SE302_Software_Testing_and_Agile.docx', title: 'SE302 Testing and Agile Notes' })
  check('uploaded PDF and DOCX documents reach the READY state', (await page.locator('.el-table__row').count()) === 2)
  await shot(page, '03-instructor-documents.png')

  await page.locator('.el-menu-item', { hasText: 'FAQ Management' }).click()
  await page.waitForURL('**/instructor/faqs')
  await page.locator('.el-table__row').first().waitFor()
  check('instructor FAQ management lists the seeded FAQs', (await page.locator('.el-table').innerText()).includes('What is database normalization?'))
  await shot(page, '04-instructor-faqs.png')
  await logout(page)

  // 3. Instructor 2: upload TXT (CS305) and Markdown (DS310)
  await login(page, 'instructor2')
  await page.waitForURL('**/instructor')
  await page.locator('.el-menu-item', { hasText: 'My Documents' }).click()
  await page.waitForURL('**/instructor/documents')
  await uploadDoc(page, { course: 'CS305', file: 'CS305_Process_Scheduling_Notes.txt', title: 'CS305 Process Scheduling Notes' })
  await uploadDoc(page, { course: 'DS310', file: 'DS310_Hashing_and_Hash_Tables.md', title: 'DS310 Hashing and Hash Tables' })
  check('uploaded TXT and MD documents reach the READY state', (await page.locator('.el-table__row').count()) === 2)
  await logout(page)

  // 4. Student: question -> FAQ + cited passages with highlights
  await login(page, 'student1')
  await page.waitForURL('**/search')
  await page.locator('.search-box textarea').fill('What is database normalization?')
  await page.getByRole('button', { name: 'Search', exact: true }).click()
  await page.locator('.faq-card').first().waitFor({ timeout: 15000 })
  await page.locator('.passage-card').first().waitFor()

  const faqText = await page.locator('.faq-card').first().innerText()
  check(
    'student sees the prioritised standard FAQ answer',
    faqText.includes('What is database normalization?') && faqText.toLowerCase().includes('prioritised standard answer')
  )
  const firstPassage = await page.locator('.passage-card').first().innerText()
  check('top passage cites the CS301 document and PDF page 1', firstPassage.includes('CS301 Lecture Notes') && firstPassage.includes('Page 1'))
  const markCount = await page.locator('.passage-card').first().locator('mark.hl').count()
  check('matched keywords are highlighted in the passage', markCount > 0, `${markCount} highlighted words`)

  // CR-5A: rate the answer as helpful with an optional comment
  const feedbackCard = page.locator('[data-testid="feedback-card"]')
  await feedbackCard.locator('textarea').fill('Clear explanation with an example')
  await feedbackCard.getByRole('button', { name: 'Helpful', exact: true }).click()
  await feedbackCard.getByText('Thanks — you rated this answer').waitFor({ timeout: 10000 })
  const feedbackText = await feedbackCard.innerText()
  check(
    'student can rate an answer as helpful with an optional comment',
    feedbackText.includes('Helpful') && feedbackText.includes('Clear explanation with an example')
  )
  await shot(page, '05-student-search-result.png')

  // Keyword search via an example chip, scoped to one course -> Markdown document with section citation
  await page.locator('.search-box .el-select').click()
  await page.locator('.el-select-dropdown__item:visible', { hasText: 'DS310' }).first().click()
  await page.locator('.example-chip', { hasText: 'Separate chaining' }).click()
  await page.waitForFunction(
    () => {
      const card = document.querySelector('.passage-card')
      return card && card.innerText.includes('DS310 Hashing') && card.innerText.includes('Collision Resolution')
    },
    null,
    { timeout: 15000 }
  )
  const mdPassage = await page.locator('.passage-card').first().innerText()
  check('keyword search returns the DS310 markdown passage with a section citation', mdPassage.includes('DS310 Hashing') && mdPassage.includes('Collision Resolution'))

  // No-result handling
  await page.locator('.search-box textarea').fill('What is the capital of France?')
  await page.getByRole('button', { name: 'Search', exact: true }).click()
  await page.getByText('No matching FAQ answers or passages were found.').waitFor({ timeout: 15000 })
  check('a query without matches shows an informative empty state', true)

  // CR-5A: rate the unanswered query as not helpful with a comment
  const notHelpfulCard = page.locator('[data-testid="feedback-card"]')
  await notHelpfulCard.locator('textarea').fill('No matching material yet')
  await notHelpfulCard.getByRole('button', { name: 'Not helpful', exact: true }).click()
  await notHelpfulCard.getByText('Thanks — you rated this answer').waitFor({ timeout: 10000 })
  check('student can mark an answer as not helpful', (await notHelpfulCard.innerText()).includes('Not helpful'))

  // Query history + feedback tags + detail drawer with saved snapshot and feedback
  await page.locator('.el-menu-item', { hasText: 'My History' }).click()
  await page.waitForURL('**/history')
  await page.locator('.el-table__row').first().waitFor()
  const historyTable = await page.locator('.el-table').innerText()
  check(
    'query history lists previous searches',
    historyTable.includes('What is database normalization?') && historyTable.includes('What is the capital of France?')
  )
  const normalRow = page.locator('.el-table__row', { hasText: 'What is database normalization?' }).first()
  check(
    'history rows show the saved feedback tags',
    (await normalRow.innerText()).includes('Helpful') &&
      (await page.locator('.el-table__row', { hasText: 'What is the capital of France?' }).first().innerText()).includes('Not helpful')
  )
  await normalRow.getByRole('button', { name: 'View' }).click()
  await page.locator('.el-drawer .passage-card').first().waitFor({ timeout: 10000 })
  const drawerText = await page.locator('.el-drawer').innerText()
  check(
    'history detail shows the saved FAQ answer, passages and feedback',
    drawerText.includes('What is database normalization?') &&
      drawerText.includes('Your feedback:') &&
      drawerText.includes('Clear explanation with an example')
  )
  await clearToasts(page)
  await shot(page, '06-student-history-detail.png')
  await page.locator('.el-drawer__close-btn').click()
  await page.locator('.el-drawer').waitFor({ state: 'hidden' })

  // CR-5B: filter the history by course
  await page.locator('[data-testid="history-course-filter"]').click()
  await page.locator('.el-select-dropdown__item:visible', { hasText: 'DS310' }).first().click()
  await page.waitForFunction(
    () => {
      const table = document.querySelector('.el-table')
      return table && table.innerText.includes('What is the capital of France?') && !table.innerText.includes('What is database normalization?')
    },
    null,
    { timeout: 10000 }
  )
  const filteredText = await page.locator('.el-table').innerText()
  check(
    'history can be filtered by course (CR-5B)',
    filteredText.includes('What is the capital of France?') && !filteredText.includes('What is database normalization?')
  )

  // CR-5B: student Course FAQs page — strict course scoping (only that course's FAQs)
  await page.locator('.el-menu-item', { hasText: 'Course FAQs' }).click()
  await page.waitForURL('**/faqs')
  await page.locator('.faq-card').first().waitFor()
  const allFaqText = await page.locator('.cq-main').innerText()
  check(
    'student Course FAQs page lists all active FAQs including the general FAQ when no course is selected',
    (await page.locator('.faq-card').count()) === 5 && allFaqText.includes('How do I search the course materials?')
  )
  await page.locator('[data-testid="faq-course-filter"]').click()
  await page.locator('.el-select-dropdown__item:visible', { hasText: 'CS301' }).first().click()
  await page.waitForFunction(() => document.querySelectorAll('.faq-card').length === 2, null, { timeout: 10000 })
  const faqBrowseText = await page.locator('.cq-main').innerText()
  check(
    'Course FAQs scoped to CS301 return only CS301 FAQs — general and other-course FAQs are excluded (CR-5B)',
    faqBrowseText.includes('What is database normalization?') &&
      faqBrowseText.includes('primary key and a foreign key') &&
      !faqBrowseText.includes('verification and validation') &&
      !faqBrowseText.includes('How do I search the course materials?')
  )
  await page.locator('.el-select-dropdown:visible').waitFor({ state: 'hidden', timeout: 3000 }).catch(() => {})
  await clearToasts(page)
  await shot(page, '09-student-course-faqs.png')
  await logout(page)

  // 4b. CR-5A (instructor side): Low-Satisfaction Questions -> Convert to official FAQ.
  // instructor2 owns DS310, the course the unanswered question was asked with.
  await login(page, 'instructor2')
  await page.waitForURL('**/instructor')
  await page.locator('.el-menu-item', { hasText: 'Low Satisfaction' }).click()
  await page.waitForURL('**/low-satisfaction')
  const lowSatTable = page.locator('[data-testid="low-satisfaction-table"]')
  const lowSatRow = lowSatTable.locator('.el-table__row', { hasText: 'What is the capital of France?' }).first()
  await lowSatRow.waitFor({ timeout: 10000 })
  const lowSatRowText = await lowSatRow.innerText()
  check(
    'instructor sees the Not-helpful question for their own course with statistics and student comment (CR-5A)',
    lowSatRowText.includes('1 not helpful') &&
      lowSatRowText.includes('No matching material yet') &&
      lowSatRowText.includes('DS310') &&
      lowSatRowText.includes('Not converted yet')
  )
  await clearToasts(page)
  await page.waitForTimeout(300)
  await shot(page, '11-instructor-low-satisfaction.png')

  // One click on "Convert to FAQ" opens the FAQ form prefilled from the student question.
  await lowSatRow.getByRole('button', { name: 'Convert to FAQ' }).click()
  const convertDialog = page.locator('.el-dialog', { hasText: 'Convert to official FAQ' })
  await convertDialog.waitFor({ state: 'visible' })
  await page.waitForTimeout(450) // let the dialog opening animation finish before reading/screenshotting
  // Element Plus forwards data-testid to the inner <input>/<textarea>, so match both placements.
  const questionInput = convertDialog.locator('input[data-testid="convert-question"], [data-testid="convert-question"] input').first()
  const keywordsInput = convertDialog.locator('input[data-testid="convert-keywords"], [data-testid="convert-keywords"] input').first()
  const answerInput = convertDialog.locator('textarea[data-testid="convert-answer"], [data-testid="convert-answer"] textarea').first()
  const courseField = convertDialog.locator('.el-form-item', { has: page.locator('.el-form-item__label', { hasText: /^Course$/ }) })
  const prefilledQuestion = await questionInput.inputValue()
  const prefilledKeywords = await keywordsInput.inputValue()
  const prefilledCourse = await courseField.locator('.el-select').innerText()
  check(
    'Convert to FAQ opens a form prefilled with the question, keywords and course (CR-5A)',
    prefilledQuestion === 'What is the capital of France?' &&
      prefilledKeywords === 'capital, france' &&
      prefilledCourse.includes('DS310')
  )
  await shot(page, '12-convert-faq-dialog.png')

  // Validation: an FAQ cannot be saved without a reviewed official answer.
  await convertDialog.getByRole('button', { name: 'Save official FAQ' }).click()
  await convertDialog.getByText('Both the question and the official answer are required.').waitFor({ timeout: 5000 })
  check('the prefilled FAQ form requires a reviewed official answer', true)

  // Review and persistence: the instructor writes the answer and saves the official FAQ.
  await answerInput.fill(
    'The CS305 / DS310 course materials do not cover the capital of France. Select a course on the Ask / Search page to see only the topics that course covers.'
  )
  await convertDialog.getByRole('button', { name: 'Save official FAQ' }).click()
  await convertDialog.waitFor({ state: 'hidden', timeout: 10000 })
  await page.waitForFunction(
    () => {
      const row = document.querySelector('[data-testid="low-satisfaction-table"] .el-table__row')
      return row && row.innerText.includes('What is the capital of France?') && row.innerText.includes('FAQ #')
    },
    null,
    { timeout: 10000 }
  )
  const convertedRowText = await lowSatTable.locator('.el-table__row', { hasText: 'What is the capital of France?' }).first().innerText()
  check(
    'the converted question is saved as an official FAQ and marked as converted (CR-5A)',
    convertedRowText.includes('FAQ #') && convertedRowText.includes('Open FAQ Management')
  )
  await clearToasts(page)
  await shot(page, '13-low-satisfaction-converted.png')
  await logout(page)

  // Ownership: instructor1 (CS301/SE302) does not see instructor2's DS310 question.
  await login(page, 'instructor1')
  await page.waitForURL('**/instructor')
  await page.locator('.el-menu-item', { hasText: 'Low Satisfaction' }).click()
  await page.waitForURL('**/low-satisfaction')
  await page.getByText('No low-satisfaction questions yet').waitFor({ timeout: 10000 })
  check(
    "Low-Satisfaction list is restricted to the instructor's own courses (CR-5A)",
    !(await page.locator('.cq-main').innerText()).includes('What is the capital of France?')
  )
  await logout(page)

  // The new official FAQ answers the same question for students who filter to DS310.
  await login(page, 'student1')
  await page.waitForURL('**/search')
  await page.locator('.search-box .el-select').click()
  await page.locator('.el-select-dropdown__item:visible', { hasText: 'DS310' }).first().click()
  await page.locator('.search-box textarea').fill('What is the capital of France?')
  await page.getByRole('button', { name: 'Search', exact: true }).click()
  await page.locator('.faq-card').first().waitFor({ timeout: 15000 })
  const convertedFaqText = await page.locator('.faq-card').first().innerText()
  check(
    'the converted official FAQ is returned to students in course-scoped search (CR-5A)',
    convertedFaqText.includes('What is the capital of France?') &&
      convertedFaqText.includes('do not cover the capital of France')
  )
  await clearToasts(page)
  await shot(page, '14-student-converted-faq.png')
  await logout(page)

  // 5. Administrator: dashboard statistics and user management
  await login(page, 'admin')
  await page.waitForURL('**/admin')
  await page.locator('.stat-card').first().waitFor()
  await page.waitForFunction(() => document.body.innerText.includes('Recent answer feedback'))
  const adminText = await page.locator('.cq-main').innerText()
  check(
    'admin dashboard shows statistics, popular queries, recent documents and recent feedback',
    adminText.includes('Most frequent student questions') &&
      adminText.includes('Unanswered questions') &&
      adminText.includes('Recently uploaded documents') &&
      adminText.includes('Recent answer feedback')
  )
  check(
    'admin dashboard reflects the feedback submitted by students (CR-5A)',
    adminText.includes('1 helpful') &&
      adminText.includes('1 not helpful') &&
      adminText.includes('Clear explanation with an example') &&
      adminText.includes('No matching material yet')
  )
  await shot(page, '07-admin-dashboard.png')
  await page.locator('[data-testid="recent-feedback"]').scrollIntoViewIfNeeded()
  await page.waitForTimeout(250)
  await shot(page, '10-admin-feedback.png')

  // CR-5A: administrators can also open the Low-Satisfaction Questions page (all courses).
  await page.locator('.el-menu-item', { hasText: 'Low Satisfaction' }).click()
  await page.waitForURL('**/low-satisfaction')
  await page.locator('[data-testid="low-satisfaction-table"] .el-table__row').first().waitFor({ timeout: 10000 })
  const adminLowSat = await page.locator('[data-testid="low-satisfaction-table"]').innerText()
  check(
    'administrators can open Low-Satisfaction Questions and see the converted FAQ (CR-5A)',
    adminLowSat.includes('What is the capital of France?') && adminLowSat.includes('FAQ #') && adminLowSat.includes('DS310')
  )

  await page.locator('.el-menu-item', { hasText: 'Users' }).click()
  await page.waitForURL('**/admin/users')
  await page.locator('.el-table__row').first().waitFor()
  check('user management lists the seeded accounts', (await page.locator('.el-table').innerText()).includes('instructor1'))
  await shot(page, '08-admin-users.png')
  await logout(page)

  const relevantErrors = browserErrors.filter((error) => !error.includes('favicon'))
  check('no browser console errors, page errors or HTTP 5xx responses occurred', relevantErrors.length === 0, relevantErrors.slice(0, 3).join(' | '))

  console.log(`\nE2E smoke test finished successfully: ${results.length} checks passed.`)
} catch (error) {
  console.error('\nE2E run aborted:', error.message)
  await shot(page, '99-e2e-failure.png').catch(() => {})
  process.exitCode = 1
} finally {
  await browser.close()
}
