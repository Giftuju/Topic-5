<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { courseApi, documentApi, faqApi } from '../api'
import { useAuthStore } from '../stores/auth'
import { errorMessage, formatDateTime } from '../utils/format'

const auth = useAuthStore()
const isAdmin = computed(() => auth.role === 'ADMIN')

const faqs = ref([])
const courses = ref([])
const loading = ref(false)
const filters = reactive({ courseId: null, keyword: '' })

let keywordTimer = null

async function loadCourses() {
  try {
    courses.value = isAdmin.value ? await courseApi.list() : await courseApi.mine()
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load the course list'))
  }
}

async function loadFaqs() {
  loading.value = true
  try {
    const params = {}
    if (filters.courseId) params.courseId = filters.courseId
    if (filters.keyword.trim()) params.q = filters.keyword.trim()
    faqs.value = await faqApi.listManage(params)
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load FAQs'))
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await loadCourses()
  await loadFaqs()
})

watch(() => filters.courseId, loadFaqs)
watch(
  () => filters.keyword,
  () => {
    clearTimeout(keywordTimer)
    keywordTimer = setTimeout(loadFaqs, 350)
  }
)

// ---------- Create / edit dialog ----------
const dialogVisible = ref(false)
const saving = ref(false)
const dialogError = ref('')
const editingId = ref(null)
const documentOptions = ref([])
const form = reactive({
  question: '',
  answer: '',
  keywords: '',
  priority: 0,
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

function openCreate() {
  editingId.value = null
  form.question = ''
  form.answer = ''
  form.keywords = ''
  form.priority = 0
  form.active = true
  form.courseId = courses.value.length === 1 ? courses.value[0].id : null
  form.documentId = null
  dialogError.value = ''
  loadDocumentOptions(form.courseId)
  dialogVisible.value = true
}

function openEdit(faq) {
  editingId.value = faq.id
  form.question = faq.question
  form.answer = faq.answer
  form.keywords = faq.keywords || ''
  form.priority = faq.priority
  form.active = faq.active
  form.courseId = faq.courseId || null
  form.documentId = faq.documentId || null
  dialogError.value = ''
  loadDocumentOptions(form.courseId)
  dialogVisible.value = true
}

async function submit() {
  dialogError.value = ''
  if (!form.question.trim() || !form.answer.trim()) {
    dialogError.value = 'Both the question and the answer are required.'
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
    if (editingId.value) {
      await faqApi.update(editingId.value, payload)
      ElMessage.success('FAQ updated')
    } else {
      await faqApi.create(payload)
      ElMessage.success('FAQ created')
    }
    dialogVisible.value = false
    await loadFaqs()
  } catch (err) {
    dialogError.value = errorMessage(err, 'Could not save the FAQ')
  } finally {
    saving.value = false
  }
}

async function remove(faq) {
  try {
    await ElMessageBox.confirm(`Delete the FAQ "${faq.question}"?`, 'Delete FAQ', {
      type: 'warning',
      confirmButtonText: 'Delete',
      cancelButtonText: 'Cancel'
    })
    await faqApi.remove(faq.id)
    ElMessage.success('FAQ deleted')
    await loadFaqs()
  } catch (err) {
    if (err !== 'cancel' && err !== 'close') ElMessage.error(errorMessage(err, 'Could not delete the FAQ'))
  }
}
</script>

<template>
  <div>
    <div class="cq-page-header">
      <div>
        <h1 class="cq-page-title">FAQ management</h1>
        <p class="cq-page-subtitle">
          Standard questions and answers shown before document passages when a student asks a matching question.
          {{ isAdmin ? 'As administrator you can maintain FAQs for every course and general FAQs.' : 'You can maintain FAQs for the courses assigned to you.' }}
        </p>
      </div>
      <el-button type="primary" @click="openCreate">New FAQ</el-button>
    </div>

    <div class="cq-card">
      <div class="cq-toolbar">
        <el-select v-model="filters.courseId" clearable placeholder="All courses" style="width: 240px">
          <el-option v-for="course in courses" :key="course.id" :label="`${course.code} — ${course.name}`" :value="course.id" />
        </el-select>
        <el-input v-model="filters.keyword" clearable placeholder="Search question or answer" style="width: 260px" />
        <el-button @click="loadFaqs">Refresh</el-button>
      </div>

      <el-table v-loading="loading" :data="faqs" style="width: 100%" empty-text="No FAQs found.">
        <el-table-column label="Question & answer" min-width="300">
          <template #default="{ row }">
            <strong>{{ row.question }}</strong>
            <div class="cq-muted" style="margin-top: 4px; white-space: pre-wrap">{{ row.answer.length > 180 ? row.answer.slice(0, 180) + '…' : row.answer }}</div>
            <div v-if="row.keywords" class="cq-muted" style="margin-top: 4px">Keywords: {{ row.keywords }}</div>
          </template>
        </el-table-column>
        <el-table-column label="Course" width="150">
          <template #default="{ row }">{{ row.courseName || 'General' }}</template>
        </el-table-column>
        <el-table-column label="Linked material" width="160">
          <template #default="{ row }">{{ row.documentTitle || '—' }}</template>
        </el-table-column>
        <el-table-column prop="priority" label="Priority" width="80" />
        <el-table-column label="Status" width="90">
          <template #default="{ row }">
            <el-tag :type="row.active ? 'success' : 'info'" size="small">{{ row.active ? 'Active' : 'Inactive' }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Updated" width="150">
          <template #default="{ row }">{{ formatDateTime(row.updatedAt) }}</template>
        </el-table-column>
        <el-table-column label="Actions" width="150" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openEdit(row)">Edit</el-button>
            <el-button size="small" type="danger" plain @click="remove(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="editingId ? 'Edit FAQ' : 'Create FAQ'" width="620px">
      <el-alert v-if="dialogError" :title="dialogError" type="error" :closable="false" show-icon style="margin-bottom: 12px" />
      <el-form label-position="top">
        <el-form-item label="Question (required)">
          <el-input v-model="form.question" maxlength="500" placeholder="e.g. What is database normalization?" />
        </el-form-item>
        <el-form-item label="Standard answer (required)">
          <el-input v-model="form.answer" type="textarea" :rows="4" maxlength="20000" />
        </el-form-item>
        <el-form-item label="Keywords (optional, comma-separated synonyms or abbreviations used for matching)">
          <el-input v-model="form.keywords" maxlength="500" placeholder="e.g. normalisation, 1NF, 2NF, 3NF, BCNF" />
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="Course">
              <el-select v-model="form.courseId" :clearable="isAdmin" :placeholder="isAdmin ? 'General (all courses)' : 'Select one of your courses'" style="width: 100%" @change="onCourseChange">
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
        <el-button type="primary" :loading="saving" @click="submit">{{ editingId ? 'Save changes' : 'Create FAQ' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>
