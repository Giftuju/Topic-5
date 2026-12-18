<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { courseApi, documentApi, downloadDocument } from '../api'
import { useAuthStore } from '../stores/auth'
import { errorMessage, formatDateTime, formatFileSize } from '../utils/format'
import StatusTag from './StatusTag.vue'

const auth = useAuthStore()
const isAdmin = computed(() => auth.role === 'ADMIN')

const courses = ref([])
const documents = ref([])
const loading = ref(false)
const filters = reactive({ courseId: null, status: '', keyword: '' })
const statusOptions = ['UPLOADED', 'PROCESSING', 'READY', 'FAILED']

let pollTimer = null
let keywordTimer = null

async function loadCourses() {
  try {
    courses.value = isAdmin.value ? await courseApi.list() : await courseApi.mine()
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load the course list'))
  }
}

async function loadDocuments(silent = false) {
  if (!silent) loading.value = true
  try {
    const params = {}
    if (filters.courseId) params.courseId = filters.courseId
    if (filters.status) params.status = filters.status
    if (filters.keyword.trim()) params.q = filters.keyword.trim()
    documents.value = await documentApi.list(params)
  } catch (err) {
    if (!silent) ElMessage.error(errorMessage(err, 'Could not load documents'))
  } finally {
    if (!silent) loading.value = false
  }
  ensurePolling()
}

/** While a document is UPLOADED or PROCESSING, refresh the list every 2 seconds. */
function ensurePolling() {
  const active = documents.value.some((d) => d.status === 'UPLOADED' || d.status === 'PROCESSING')
  if (active && !pollTimer) {
    pollTimer = setInterval(() => loadDocuments(true), 2000)
  }
  if (!active && pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
}

onMounted(async () => {
  await loadCourses()
  await loadDocuments()
})

onBeforeUnmount(() => {
  if (pollTimer) clearInterval(pollTimer)
  if (keywordTimer) clearTimeout(keywordTimer)
})

watch(() => [filters.courseId, filters.status], () => loadDocuments())
watch(
  () => filters.keyword,
  () => {
    clearTimeout(keywordTimer)
    keywordTimer = setTimeout(() => loadDocuments(), 350)
  }
)

// ---------- Upload ----------
const uploadVisible = ref(false)
const uploading = ref(false)
const uploadFile = ref(null)
const uploadForm = reactive({ courseId: null, title: '', description: '' })
const uploadError = ref('')

function openUpload() {
  uploadForm.courseId = courses.value.length === 1 ? courses.value[0].id : null
  uploadForm.title = ''
  uploadForm.description = ''
  uploadFile.value = null
  uploadError.value = ''
  uploadVisible.value = true
}

function onFileChange(file) {
  uploadFile.value = file.raw
}

async function submitUpload() {
  uploadError.value = ''
  if (!uploadForm.courseId) {
    uploadError.value = 'Please select the course this document belongs to.'
    return
  }
  if (!uploadFile.value) {
    uploadError.value = 'Please choose a PDF, DOCX, TXT or MD file to upload.'
    return
  }
  const formData = new FormData()
  formData.append('courseId', uploadForm.courseId)
  formData.append('file', uploadFile.value)
  if (uploadForm.title.trim()) formData.append('title', uploadForm.title.trim())
  if (uploadForm.description.trim()) formData.append('description', uploadForm.description.trim())
  uploading.value = true
  try {
    await documentApi.upload(formData)
    ElMessage.success('Document uploaded. Processing has started — the status will update automatically.')
    uploadVisible.value = false
    await loadDocuments()
  } catch (err) {
    uploadError.value = errorMessage(err, 'Upload failed')
  } finally {
    uploading.value = false
  }
}

// ---------- Edit ----------
const editVisible = ref(false)
const editSaving = ref(false)
const editError = ref('')
const editForm = reactive({ id: null, title: '', description: '', courseId: null })

function openEdit(doc) {
  editForm.id = doc.id
  editForm.title = doc.title
  editForm.description = doc.description || ''
  editForm.courseId = doc.courseId
  editError.value = ''
  editVisible.value = true
}

async function submitEdit() {
  editError.value = ''
  if (!editForm.title.trim()) {
    editError.value = 'Title is required.'
    return
  }
  editSaving.value = true
  try {
    await documentApi.update(editForm.id, {
      title: editForm.title.trim(),
      description: editForm.description.trim() || null,
      courseId: editForm.courseId
    })
    ElMessage.success('Document updated')
    editVisible.value = false
    await loadDocuments()
  } catch (err) {
    editError.value = errorMessage(err, 'Could not update the document')
  } finally {
    editSaving.value = false
  }
}

// ---------- Other actions ----------
async function removeDoc(doc) {
  try {
    await ElMessageBox.confirm(
      `Delete "${doc.title}" and all of its knowledge chunks? Your past query-history snapshots are kept.`,
      'Delete document',
      { type: 'warning', confirmButtonText: 'Delete', cancelButtonText: 'Cancel' }
    )
    await documentApi.remove(doc.id)
    ElMessage.success('Document deleted')
    await loadDocuments()
  } catch (err) {
    if (err !== 'cancel' && err !== 'close') ElMessage.error(errorMessage(err, 'Could not delete the document'))
  }
}

async function reprocess(doc) {
  try {
    await documentApi.reprocess(doc.id)
    ElMessage.info('Reprocessing started...')
    await loadDocuments()
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not reprocess the document'))
  }
}

async function download(doc) {
  try {
    await downloadDocument(doc.id, doc.originalFilename)
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Download failed'))
  }
}

// ---------- Chunks preview ----------
const chunksVisible = ref(false)
const chunksLoading = ref(false)
const chunksDoc = ref(null)
const chunks = ref([])
const chunksTotal = ref(0)

async function openChunks(doc) {
  chunksVisible.value = true
  chunksDoc.value = doc
  chunks.value = []
  chunksLoading.value = true
  try {
    const data = await documentApi.chunks(doc.id, { page: 0, size: 50 })
    chunks.value = data.content
    chunksTotal.value = data.totalElements
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load the chunks'))
  } finally {
    chunksLoading.value = false
  }
}

function pageLabel(chunk) {
  if (chunk.pageStart === null || chunk.pageStart === undefined) return ''
  return chunk.pageEnd && chunk.pageEnd !== chunk.pageStart ? `Pages ${chunk.pageStart}–${chunk.pageEnd}` : `Page ${chunk.pageStart}`
}
</script>

<template>
  <div>
    <div class="cq-page-header">
      <div>
        <h1 class="cq-page-title">{{ isAdmin ? 'Document repository' : 'My documents' }}</h1>
        <p class="cq-page-subtitle">
          {{ isAdmin ? 'Oversee every uploaded course document across all instructors.' : 'Upload course materials and follow their processing status.' }}
        </p>
      </div>
      <el-button type="primary" @click="openUpload">Upload document</el-button>
    </div>

    <div class="cq-card">
      <div class="cq-toolbar">
        <el-select v-model="filters.courseId" clearable placeholder="All courses" style="width: 230px">
          <el-option v-for="course in courses" :key="course.id" :label="`${course.code} — ${course.name}`" :value="course.id" />
        </el-select>
        <el-select v-model="filters.status" clearable placeholder="All statuses" style="width: 160px">
          <el-option v-for="status in statusOptions" :key="status" :label="status" :value="status" />
        </el-select>
        <el-input v-model="filters.keyword" clearable placeholder="Search title or file name" style="width: 240px" />
        <el-button @click="loadDocuments()">Refresh</el-button>
      </div>

      <el-table v-loading="loading" :data="documents" style="width: 100%" empty-text="No documents found.">
        <el-table-column label="Document" min-width="220">
          <template #default="{ row }">
            <strong>{{ row.title }}</strong>
            <div class="cq-muted">{{ row.originalFilename }} · {{ formatFileSize(row.fileSize) }}</div>
            <div v-if="row.description" class="cq-muted">{{ row.description }}</div>
          </template>
        </el-table-column>
        <el-table-column label="Course" width="100">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.courseCode }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Status" min-width="190">
          <template #default="{ row }">
            <StatusTag :status="row.status" />
            <div v-if="row.status === 'FAILED' && row.errorMessage" style="color: #c45656; font-size: 12px; margin-top: 4px">
              {{ row.errorMessage }}
            </div>
          </template>
        </el-table-column>
        <el-table-column label="Chunks" width="80">
          <template #default="{ row }">{{ row.chunkCount }}</template>
        </el-table-column>
        <el-table-column v-if="isAdmin" label="Uploaded by" width="150">
          <template #default="{ row }">{{ row.uploadedByName }}</template>
        </el-table-column>
        <el-table-column label="Uploaded" width="150">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="Actions" width="330" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openChunks(row)">Chunks</el-button>
            <el-button size="small" @click="openEdit(row)">Edit</el-button>
            <el-button size="small" :disabled="row.status === 'PROCESSING'" @click="reprocess(row)">Reprocess</el-button>
            <el-button size="small" @click="download(row)">Download</el-button>
            <el-button size="small" type="danger" plain @click="removeDoc(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <!-- Upload dialog -->
    <el-dialog v-model="uploadVisible" title="Upload course document" width="560px">
      <el-alert v-if="uploadError" :title="uploadError" type="error" :closable="false" show-icon style="margin-bottom: 12px" />
      <el-form label-position="top">
        <el-form-item label="Course (required)">
          <el-select v-model="uploadForm.courseId" placeholder="Select a course" style="width: 100%">
            <el-option v-for="course in courses" :key="course.id" :label="`${course.code} — ${course.name}`" :value="course.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="Document file (required)">
          <el-upload
            drag
            :auto-upload="false"
            :show-file-list="false"
            accept=".pdf,.docx,.txt,.md"
            :on-change="onFileChange"
            style="width: 100%"
          >
            <div style="padding: 8px 0">
              <div style="font-weight: 600">
                {{ uploadFile ? `Selected: ${uploadFile.name} (${formatFileSize(uploadFile.size)})` : 'Drop a file here or click to choose' }}
              </div>
              <div class="cq-muted">PDF (text-based), DOCX, TXT or MD · maximum 20 MB · scanned PDFs need OCR and are not supported</div>
            </div>
          </el-upload>
        </el-form-item>
        <el-form-item label="Title (optional)">
          <el-input v-model="uploadForm.title" maxlength="200" placeholder="Defaults to the file name without extension" />
        </el-form-item>
        <el-form-item label="Description (optional)">
          <el-input v-model="uploadForm.description" type="textarea" :rows="2" maxlength="1000" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="uploadVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="uploading" @click="submitUpload">Upload and process</el-button>
      </template>
    </el-dialog>

    <!-- Edit dialog -->
    <el-dialog v-model="editVisible" title="Edit document details" width="520px">
      <el-alert v-if="editError" :title="editError" type="error" :closable="false" show-icon style="margin-bottom: 12px" />
      <el-form label-position="top">
        <el-form-item label="Title">
          <el-input v-model="editForm.title" maxlength="200" />
        </el-form-item>
        <el-form-item label="Description">
          <el-input v-model="editForm.description" type="textarea" :rows="2" maxlength="1000" />
        </el-form-item>
        <el-form-item label="Course (move the document to another course)">
          <el-select v-model="editForm.courseId" style="width: 100%">
            <el-option v-for="course in courses" :key="course.id" :label="`${course.code} — ${course.name}`" :value="course.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">Cancel</el-button>
        <el-button type="primary" :loading="editSaving" @click="submitEdit">Save changes</el-button>
      </template>
    </el-dialog>

    <!-- Chunks drawer -->
    <el-drawer v-model="chunksVisible" :title="chunksDoc ? `Knowledge chunks — ${chunksDoc.title}` : 'Knowledge chunks'" size="640px">
      <div v-if="chunksLoading"><el-skeleton :rows="6" animated /></div>
      <template v-else>
        <el-alert
          v-if="chunksDoc?.status === 'FAILED'"
          type="error"
          :closable="false"
          show-icon
          :title="chunksDoc.errorMessage || 'Processing failed'"
          style="margin-bottom: 12px"
        />
        <div class="cq-muted" style="margin-bottom: 12px">
          {{ chunksTotal }} chunk(s) stored · {{ chunksDoc?.extractedCharCount }} extracted character(s) · processed {{ formatDateTime(chunksDoc?.processedAt) }}
        </div>
        <el-empty v-if="!chunks.length" description="No chunks are stored for this document." />
        <div v-for="chunk in chunks" :key="chunk.id" class="chunk-card">
          <div class="chunk-card__meta">
            <strong>Chunk #{{ chunk.chunkIndex + 1 }}</strong>
            <span v-if="chunk.sectionTitle"> · Section: {{ chunk.sectionTitle }}</span>
            <span v-if="pageLabel(chunk)"> · {{ pageLabel(chunk) }}</span>
            <span> · {{ chunk.wordCount }} words · characters {{ chunk.charStart }}–{{ chunk.charEnd }}</span>
          </div>
          <div class="chunk-card__text">{{ chunk.content }}</div>
        </div>
      </template>
    </el-drawer>
  </div>
</template>
