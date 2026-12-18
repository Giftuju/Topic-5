<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { courseApi, documentApi } from '../../api'
import { useAuthStore } from '../../stores/auth'
import { errorMessage, formatDateTime } from '../../utils/format'
import StatusTag from '../../components/StatusTag.vue'

const router = useRouter()
const auth = useAuthStore()

const documents = ref([])
const courses = ref([])
const loading = ref(false)

const stats = computed(() => {
  const total = documents.value.length
  const ready = documents.value.filter((d) => d.status === 'READY').length
  const failed = documents.value.filter((d) => d.status === 'FAILED').length
  const chunks = documents.value.reduce((sum, d) => sum + d.chunkCount, 0)
  return { total, ready, failed, chunks }
})

const recentDocuments = computed(() => documents.value.slice(0, 6))

onMounted(async () => {
  loading.value = true
  try {
    const [docs, myCourses] = await Promise.all([documentApi.list(), courseApi.mine()])
    documents.value = docs
    courses.value = myCourses
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load the dashboard'))
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <div>
    <div class="cq-page-header">
      <div>
        <h1 class="cq-page-title">Welcome, {{ auth.user?.fullName }}</h1>
        <p class="cq-page-subtitle">Overview of the course materials and FAQs you maintain.</p>
      </div>
      <div>
        <el-button @click="router.push('/instructor/faqs')">Manage FAQs</el-button>
        <el-button type="primary" @click="router.push('/instructor/documents')">Upload / manage documents</el-button>
      </div>
    </div>

    <div class="stat-grid" v-loading="loading">
      <div class="stat-card">
        <div class="stat-card__label">My documents</div>
        <div class="stat-card__value">{{ stats.total }}</div>
        <div class="stat-card__hint">{{ stats.ready }} ready · {{ stats.failed }} failed</div>
      </div>
      <div class="stat-card">
        <div class="stat-card__label">Searchable chunks</div>
        <div class="stat-card__value">{{ stats.chunks }}</div>
        <div class="stat-card__hint">Built from your processed documents</div>
      </div>
      <div class="stat-card">
        <div class="stat-card__label">My courses</div>
        <div class="stat-card__value">{{ courses.length }}</div>
        <div class="stat-card__hint">Courses assigned to you</div>
      </div>
    </div>

    <el-row :gutter="16">
      <el-col :xs="24" :lg="15" style="margin-bottom: 16px">
        <div class="cq-card">
          <div class="section-heading" style="margin-top: 0">Recent documents</div>
          <el-table :data="recentDocuments" empty-text="You have not uploaded any documents yet.">
            <el-table-column prop="title" label="Title" min-width="180" />
            <el-table-column prop="courseCode" label="Course" width="90" />
            <el-table-column label="Status" width="110">
              <template #default="{ row }"><StatusTag :status="row.status" /></template>
            </el-table-column>
            <el-table-column prop="chunkCount" label="Chunks" width="80" />
            <el-table-column label="Uploaded" width="150">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
        </div>
      </el-col>
      <el-col :xs="24" :lg="9" style="margin-bottom: 16px">
        <div class="cq-card">
          <div class="section-heading" style="margin-top: 0">My courses</div>
          <el-empty v-if="!courses.length" description="No courses are assigned to you yet." :image-size="70" />
          <div v-for="course in courses" :key="course.id" class="chunk-card">
            <div style="display: flex; align-items: center; gap: 8px">
              <el-tag effect="dark">{{ course.code }}</el-tag>
              <strong>{{ course.name }}</strong>
            </div>
            <div class="cq-muted" style="margin-top: 6px">
              {{ course.categoryName }} · {{ course.readyDocumentCount }} ready document(s)
            </div>
          </div>
        </div>
      </el-col>
    </el-row>
  </div>
</template>
