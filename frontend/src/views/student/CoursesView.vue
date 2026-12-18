<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { courseApi, documentApi, downloadDocument } from '../../api'
import { errorMessage, formatDateTime, formatFileSize } from '../../utils/format'

const courses = ref([])
const loading = ref(false)
const dialogVisible = ref(false)
const activeCourse = ref(null)
const documents = ref([])
const docsLoading = ref(false)

async function load() {
  loading.value = true
  try {
    courses.value = await courseApi.list()
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load courses'))
  } finally {
    loading.value = false
  }
}

onMounted(load)

async function openCourse(course) {
  activeCourse.value = course
  dialogVisible.value = true
  documents.value = []
  docsLoading.value = true
  try {
    documents.value = await documentApi.readyByCourse(course.id)
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load the course materials'))
  } finally {
    docsLoading.value = false
  }
}

async function download(doc) {
  try {
    await downloadDocument(doc.id, doc.originalFilename)
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Download failed'))
  }
}
</script>

<template>
  <div>
    <div class="cq-page-header">
      <div>
        <h1 class="cq-page-title">Course materials</h1>
        <p class="cq-page-subtitle">Browse the processed course documents that are available for searching and download.</p>
      </div>
      <el-button @click="load">Refresh</el-button>
    </div>

    <div v-loading="loading">
      <el-empty v-if="!loading && !courses.length" description="No courses have been created yet." />
      <el-row :gutter="16">
        <el-col v-for="course in courses" :key="course.id" :xs="24" :sm="12" :lg="8" style="margin-bottom: 16px">
          <div class="cq-card" style="height: 100%; display: flex; flex-direction: column">
            <div style="display: flex; align-items: center; gap: 8px; flex-wrap: wrap">
              <el-tag type="primary" effect="dark">{{ course.code }}</el-tag>
              <strong style="font-size: 16px">{{ course.name }}</strong>
            </div>
            <div class="cq-muted" style="margin: 8px 0">
              {{ course.categoryName }} · {{ course.instructorName }}
            </div>
            <p style="margin: 0 0 12px; color: #3c4a66; font-size: 14px; line-height: 1.55; flex: 1">
              {{ course.description || 'No description provided.' }}
            </p>
            <div style="display: flex; justify-content: space-between; align-items: center">
              <el-tag type="success" effect="light">{{ course.readyDocumentCount }} ready material(s)</el-tag>
              <el-button type="primary" plain @click="openCourse(course)">View materials</el-button>
            </div>
          </div>
        </el-col>
      </el-row>
    </div>

    <el-dialog v-model="dialogVisible" :title="activeCourse ? `${activeCourse.code} — ${activeCourse.name}` : 'Course materials'" width="720px">
      <div v-loading="docsLoading">
        <el-empty v-if="!docsLoading && !documents.length" description="No processed materials are available for this course yet." />
        <div v-for="doc in documents" :key="doc.id" class="chunk-card" style="display: flex; justify-content: space-between; gap: 12px; align-items: center">
          <div>
            <strong>{{ doc.title }}</strong>
            <div class="cq-muted" style="margin-top: 4px">
              {{ doc.originalFilename }} · {{ formatFileSize(doc.fileSize) }} · {{ doc.chunkCount }} searchable chunk(s) · uploaded {{ formatDateTime(doc.createdAt) }}
            </div>
            <div v-if="doc.description" class="cq-muted">{{ doc.description }}</div>
          </div>
          <el-button type="primary" plain size="small" @click="download(doc)">Download</el-button>
        </div>
      </div>
    </el-dialog>
  </div>
</template>
