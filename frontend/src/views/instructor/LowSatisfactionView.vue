<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { courseApi, documentApi, faqApi, lowSatisfactionApi } from '../../api'
import { useAuthStore } from '../../stores/auth'
import { errorMessage, formatDateTime } from '../../utils/format'
import { faqPrefillFromQuestion } from '../../utils/faqPrefill'

const auth = useAuthStore()
const router = useRouter()
const isAdmin = computed(() => auth.role === 'ADMIN')

const report = ref({ totalQuestions: 0, totalNotHelpful: 0, totalHelpful: 0, items: [] })
const courses = ref([])
const loading = ref(false)
const courseFilter = ref(null)

async function loadCourses() {
  try {
    courses.value = isAdmin.value ? await courseApi.list() : await courseApi.mine()
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load the course list'))
  }
}

async function loadReport() {
  loading.value = true
  try {
    const params = {}
    if (courseFilter.value) params.courseId = courseFilter.value
    report.value = await lowSatisfactionApi.list(params)
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load low-satisfaction questions'))
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await loadCourses()
  await loadReport()
})

function onFilterChange() {
  loadReport()
}

function courseLabel(item) {
  if (item.courseCode) return `${item.courseCode} — ${item.courseName}`
  return item.courseName || 'No course filter (admin only)'
}

function openFaqManagement() {
  router.push(isAdmin.value ? '/admin/faqs' : '/instructor/faqs')
}

// ---------- Convert to FAQ dialog (prefilled form) ----------
const dialogVisible = ref(false)
const saving = ref(false)
const dialogError = ref('')
const sourceQuestion = ref(null)
const documentOptions = ref([])
const form = reactive({
  question: '',
  answer: '',
  keywords: '',
  priority: 10,
  active: true,
  courseId: null,
  documentId: null
})

async function loadDocumentOptions(courseId) {
  documentOptions.value = []
  if (!courseId) return
  try {
    documentOptions.value = await documentApi.list({ courseId })
  } catch {
    documentOptions.value = []
  }
}

function onCourseChange() {
  form.documentId = null
  loadDocumentOptions(form.courseId)
}

function openConvert(item) {
  sourceQuestion.value = item
  Object.assign(form, faqPrefillFromQuestion(item))
  dialogError.value = ''
  loadDocumentOptions(form.courseId)
  dialogVisible.value = true
}

async function submitFaq() {
  dialogError.value = ''
  if (!form.question.trim() || !form.answer.trim()) {
    dialogError.value = 'Both the question and the official answer are required.'
    return
  }
  if (!isAdmin.value && !form.courseId) {
    dialogError.value = 'Please select one of your courses for this FAQ.'
    return
  }
  const payload = {
    question: form.question.trim(),
    answer: form.answer.trim(),
    keywords: form.keywords.trim() || null,
    priority: Number(form.priority) || 0,
    active: form.active,
    courseId: form.courseId || null,
    documentId: form.documentId || null
  }
  saving.value = true
  try {
    await faqApi.create(payload)
    ElMessage.success('Official FAQ created from the student question')
    dialogVisible.value = false
    await loadReport()
  } catch (err) {
    dialogError.value = errorMessage(err, 'Could not save the FAQ')
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <div>
    <div class="cq-page-header">
      <div>
        <h1 class="cq-page-title">Low-Satisfaction Questions</h1>
        <p class="cq-page-subtitle">
          Questions that students rated <strong>Not helpful</strong> (CR-5A answer feedback).
          {{ isAdmin ? 'As administrator you see every course and questions asked without a course filter.' : 'You see only questions asked with one of your own courses selected.' }}
          Convert a question into an official FAQ so that the next student who asks it receives a standard answer.
        </p>
      </div>
      <el-button :loading="loading" @click="loadReport">Refresh</el-button>
    </div>

    <div class="stat-grid">
      <div class="stat-card">
        <div class="stat-card__label">Low-satisfaction questions</div>
        <div class="stat-card__value">{{ report.totalQuestions }}</div>
        <div class="stat-card__hint">questions with at least one “Not helpful” rating{{ courseFilter ? ' in this course' : '' }}</div>
      </div>
      <div class="stat-card">
        <div class="stat-card__label">Not helpful ratings</div>
        <div class="stat-card__value">{{ report.totalNotHelpful }}</div>
        <div class="stat-card__hint">{{ report.totalHelpful }} helpful rating(s) on the same questions</div>
      </div>
    </div>

    <div class="cq-card">
      <div class="cq-toolbar">
        <el-select
          v-model="courseFilter"
          clearable
          :placeholder="isAdmin ? 'All courses' : 'All my courses'"
          style="width: 260px"
          data-testid="low-satisfaction-course-filter"
          @change="onFilterChange"
        >
          <el-option v-for="course in courses" :key="course.id" :label="`${course.code} — ${course.name}`" :value="course.id" />
        </el-select>
        <span class="cq-muted">{{ report.items.length }} question(s)</span>
      </div>

      <el-table
        v-loading="loading"
        :data="report.items"
        style="width: 100%"
        data-testid="low-satisfaction-table"
        :empty-text="courseFilter ? 'No low-satisfaction questions for this course.' : 'No low-satisfaction questions yet — every rated answer was marked helpful.'"
      >
        <el-table-column label="Question" min-width="260">
          <template #default="{ row }">
            <strong>{{ row.queryText }}</strong>
            <div v-if="row.latestComment" class="cq-muted" style="margin-top: 4px">Student comment: “{{ row.latestComment }}”</div>
          </template>
        </el-table-column>
        <el-table-column label="Course" width="190">
          <template #default="{ row }">{{ courseLabel(row) }}</template>
        </el-table-column>
        <el-table-column label="Ratings" width="150">
          <template #default="{ row }">
            <el-tag type="danger" size="small" effect="light">{{ row.notHelpfulCount }} not helpful</el-tag>
            <el-tag v-if="row.helpfulCount" type="success" size="small" effect="light" style="margin-top: 4px">{{ row.helpfulCount }} helpful</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Last feedback" width="165">
          <template #default="{ row }">{{ formatDateTime(row.lastFeedbackAt) }}</template>
        </el-table-column>
        <el-table-column label="Official FAQ" width="150">
          <template #default="{ row }">
            <el-tag v-if="row.faqExists" type="success" size="small" effect="plain">
              FAQ #{{ row.faqId }}{{ row.faqActive ? '' : ' (inactive)' }}
            </el-tag>
            <span v-else class="cq-muted">Not converted yet</span>
          </template>
        </el-table-column>
        <el-table-column label="Actions" width="200" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.faqExists" size="small" @click="openFaqManagement">Open FAQ Management</el-button>
            <el-button v-else size="small" type="primary" data-testid="convert-to-faq" @click="openConvert(row)">Convert to FAQ</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" title="Convert to official FAQ" width="640px">
      <el-alert
        v-if="sourceQuestion"
        type="info"
        :closable="false"
        show-icon
        style="margin-bottom: 12px"
        :title="`Rated “Not helpful” ${sourceQuestion.notHelpfulCount} time(s). The form is prefilled from the student question — review it and write the official answer.`"
      />
      <el-alert v-if="dialogError" :title="dialogError" type="error" :closable="false" show-icon style="margin-bottom: 12px" />
      <el-form label-position="top">
        <el-form-item label="Question (prefilled, editable — required)">
          <el-input v-model="form.question" maxlength="500" data-testid="convert-question" />
        </el-form-item>
        <el-form-item label="Official answer (required — write the reviewed standard answer)">
          <el-input
            v-model="form.answer"
            type="textarea"
            :rows="4"
            maxlength="20000"
            data-testid="convert-answer"
            placeholder="Write the official standard answer students should see first…"
          />
        </el-form-item>
        <el-form-item label="Keywords (prefilled from the search terms; optional, comma-separated synonyms or abbreviations)">
          <el-input v-model="form.keywords" maxlength="500" data-testid="convert-keywords" />
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="Course">
              <el-select
                v-model="form.courseId"
                :clearable="isAdmin"
                :placeholder="isAdmin ? 'General (all courses)' : 'Select one of your courses'"
                style="width: 100%"
                data-testid="convert-course"
                @change="onCourseChange"
              >
                <el-option v-for="course in courses" :key="course.id" :label="`${course.code} — ${course.name}`" :value="course.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Linked material (optional)">
              <el-select v-model="form.documentId" clearable :disabled="!form.courseId" placeholder="No specific material" style="width: 100%">
                <el-option v-for="doc in documentOptions" :key="doc.id" :label="doc.title" :value="doc.id" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="Priority (higher is shown first among equal matches)">
              <el-input-number v-model="form.priority" :min="0" :max="1000" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Active (available to students)">
              <el-switch v-model="form.active" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="saving" data-testid="save-official-faq" @click="submitFaq">Save official FAQ</el-button>
      </template>
    </el-dialog>
  </div>
</template>
