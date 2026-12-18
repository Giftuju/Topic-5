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
 *   student history -> detail snapshot -> no-result handling
 *   admin login -> dashboard statistics -> user management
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
  await shot(page, '05-student-search-result.png')

  // Keyword search via an example chip -> Markdown document with section citation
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

  // Query history + detail drawer with saved snapshot
  await page.locator('.el-menu-item', { hasText: 'My History' }).click()
  await page.waitForURL('**/history')
  await page.locator('.el-table__row').first().waitFor()
  check('query history lists previous searches', (await page.locator('.el-table').innerText()).includes('What is database normalization?'))
  await page.locator('.el-table__row', { hasText: 'What is database normalization?' }).first().getByRole('button', { name: 'View' }).click()
  await page.locator('.el-drawer .passage-card').first().waitFor({ timeout: 10000 })
  check('history detail shows the saved FAQ answer and passages', (await page.locator('.el-drawer').innerText()).includes('What is database normalization?'))
  await shot(page, '06-student-history-detail.png')
  await page.locator('.el-drawer__close-btn').click()
  await logout(page)

  // 5. Administrator: dashboard statistics and user management
  await login(page, 'admin')
  await page.waitForURL('**/admin')
  await page.locator('.stat-card').first().waitFor()
  await page.waitForFunction(() => document.body.innerText.includes('Most frequent student questions'))
  const adminText = await page.locator('.cq-main').innerText()
  check('admin dashboard shows statistics, popular queries and recent documents', adminText.includes('Most frequent student questions') && adminText.includes('Unanswered questions') && adminText.includes('Recently uploaded documents'))
  await shot(page, '07-admin-dashboard.png')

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
