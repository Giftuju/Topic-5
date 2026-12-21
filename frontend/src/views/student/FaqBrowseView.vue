<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { courseApi, faqApi } from '../../api'
import { errorMessage } from '../../utils/format'
import FaqAnswerCard from '../../components/FaqAnswerCard.vue'

const router = useRouter()

const courses = ref([])
const courseId = ref(null)
const faqs = ref([])
const loading = ref(false)
const searchText = ref('')

async function loadFaqs() {
  loading.value = true
  try {
    const params = {}
    if (courseId.value) params.courseId = courseId.value
    faqs.value = await faqApi.listActive(params)
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load the FAQs'))
    faqs.value = []
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  try {
    courses.value = await courseApi.list()
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load the course list'))
  }
  await loadFaqs()
})

const visibleFaqs = computed(() => {
  const needle = searchText.value.trim().toLowerCase()
  if (!needle) return faqs.value
  return faqs.value.filter(
    (faq) =>
      faq.question.toLowerCase().includes(needle) ||
      faq.answer.toLowerCase().includes(needle) ||
      (faq.keywords || '').toLowerCase().includes(needle)
  )
})

function onCourseChange() {
  loadFaqs()
}
</script>

<template>
  <div>
    <div class="cq-page-header">
      <div>
        <h1 class="cq-page-title">Course FAQs</h1>
        <p class="cq-page-subtitle">
          Standard questions and answers published by your instructors. Choose a course to see only that course's FAQs;
          general FAQs that are not tied to a course are shown when no course is selected.
        </p>
      </div>
      <el-button type="primary" @click="router.push('/search')">Ask a question</el-button>
    </div>

    <div class="cq-card" style="margin-bottom: 16px">
      <div style="display: flex; gap: 10px; align-items: center; flex-wrap: wrap">
        <el-select
          v-model="courseId"
          clearable
          placeholder="All courses"
          style="width: 260px"
          data-testid="faq-course-filter"
          @change="onCourseChange"
        >
          <el-option v-for="course in courses" :key="course.id" :label="`${course.code} — ${course.name}`" :value="course.id" />
        </el-select>
        <el-input v-model="searchText" clearable placeholder="Filter by keyword" style="width: 260px" />
        <el-button :loading="loading" @click="loadFaqs">Refresh</el-button>
        <span class="cq-muted">{{ visibleFaqs.length }} FAQ(s)</span>
      </div>
    </div>

    <div v-loading="loading">
      <template v-if="visibleFaqs.length">
        <FaqAnswerCard v-for="faq in visibleFaqs" :key="faq.id" :faq="faq" :primary="false" />
      </template>
      <div v-else-if="!loading" class="cq-card">
        <el-empty description="No FAQs are available for this selection yet." />
      </div>
    </div>
  </div>
</template>
