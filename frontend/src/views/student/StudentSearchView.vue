<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { courseApi, historyApi, searchApi } from '../../api'
import { errorMessage } from '../../utils/format'
import FaqAnswerCard from '../../components/FaqAnswerCard.vue'
import PassageCard from '../../components/PassageCard.vue'

const route = useRoute()

const query = ref('')
const courseId = ref(null)
const courses = ref([])
const loading = ref(false)
const searched = ref(false)
const result = ref(null)
const error = ref('')

// CR-5B: the course dropdown groups courses under their document category (e.g. Computer Science).
const groupedCourses = computed(() => {
  const groups = new Map()
  for (const course of courses.value) {
    const label = course.categoryName || 'Other courses'
    if (!groups.has(label)) groups.set(label, [])
    groups.get(label).push(course)
  }
  return Array.from(groups, ([label, options]) => ({ label, options }))
})

// CR-5A — answer feedback for the latest search result
const feedback = ref(null)
const feedbackComment = ref('')
const feedbackSaving = ref(false)

const examples = [
  'What is database normalization?',
  'Round robin time quantum',
  'Difference between verification and validation',
  'Separate chaining vs open addressing',
  'What is a deadlock?'
]

onMounted(async () => {
  try {
    courses.value = await courseApi.list()
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load the course list'))
  }
  if (typeof route.query.q === 'string' && route.query.q.trim()) {
    query.value = route.query.q
    await runSearch()
  }
})

async function runSearch() {
  error.value = ''
  const q = query.value.trim()
  if (!q) {
    error.value = 'Please type a question or some keywords.'
    return
  }
  loading.value = true
  feedback.value = null
  feedbackComment.value = ''
  try {
    result.value = await searchApi.search({ query: q, courseId: courseId.value || null })
    searched.value = true
  } catch (err) {
    error.value = errorMessage(err, 'Search failed. Please try again.')
    result.value = null
  } finally {
    loading.value = false
  }
}

function useExample(text) {
  query.value = text
  runSearch()
}

async function submitFeedback(helpful) {
  if (!result.value?.historyId) return
  feedbackSaving.value = true
  try {
    const comment = feedbackComment.value.trim()
    feedback.value = await historyApi.submitFeedback(result.value.historyId, { helpful, comment: comment || null })
    ElMessage.success('Thank you — your feedback was saved')
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not save your feedback'))
  } finally {
    feedbackSaving.value = false
  }
}

function editFeedback() {
  feedbackComment.value = feedback.value?.comment || ''
  feedback.value = null
}
</script>

<template>
  <div>
    <section class="search-hero">
      <h1>Ask your course materials</h1>
      <p>Type a natural-language question or a few keywords. Standard FAQ answers appear first, followed by the most relevant passages with their source documents.</p>
      <div class="search-box">
        <el-input
          v-model="query"
          class="search-box__input"
          type="textarea"
          :rows="2"
          maxlength="500"
          show-word-limit
          resize="none"
          placeholder="e.g. What is database normalization?"
          @keydown.ctrl.enter="runSearch"
          @keydown.meta.enter="runSearch"
        />
        <el-select v-model="courseId" clearable placeholder="All courses" style="width: 240px" data-testid="search-course-filter">
          <el-option-group v-for="group in groupedCourses" :key="group.label" :label="group.label">
            <el-option v-for="course in group.options" :key="course.id" :label="`${course.code} — ${course.name}`" :value="course.id" />
          </el-option-group>
        </el-select>
        <el-button type="primary" size="large" :loading="loading" @click="runSearch">Search</el-button>
      </div>
      <div style="margin-top: 8px; font-size: 12.5px; color: #d5e2f5">
        Choosing a course limits the search to that course only — its FAQs and its document passages (general FAQs are not recalled).
      </div>
      <div style="margin-top: 10px; font-size: 12.5px; color: #d5e2f5">
        Tip: press Ctrl/⌘ + Enter to search. Example questions:
        <el-tag
          v-for="example in examples"
          :key="example"
          class="example-chip"
          size="small"
          effect="plain"
          style="cursor: pointer; background: rgba(255, 255, 255, 0.14); color: #ffffff; border-color: rgba(255, 255, 255, 0.35)"
          @click="useExample(example)"
        >
          {{ example }}
        </el-tag>
      </div>
    </section>

    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" style="margin-bottom: 16px" />

    <div v-if="loading" class="cq-card">
      <el-skeleton :rows="5" animated />
    </div>

    <template v-else-if="searched && result">
      <div class="cq-muted" style="margin-bottom: 10px">
        Search terms used: <span v-for="term in result.terms" :key="term" class="term-chip">{{ term }}</span>
        <span style="margin-left: 8px">· {{ result.durationMs }} ms</span>
      </div>

      <template v-if="result.faqMatches.length">
        <div class="section-heading">Standard FAQ answers</div>
        <FaqAnswerCard
          v-for="(faq, index) in result.faqMatches"
          :key="faq.id"
          :faq="faq"
          :primary="index === 0"
        />
      </template>

      <template v-if="result.passages.length">
        <div class="section-heading">Relevant passages ({{ result.totalPassages }})</div>
        <PassageCard v-for="passage in result.passages" :key="`${passage.chunkId}-${passage.rank}`" :passage="passage" />
      </template>

      <div v-if="result.answerMode === 'NO_RESULTS'" class="cq-card">
        <el-empty description="No matching FAQ answers or passages were found.">
          <div class="cq-muted" style="max-width: 520px; margin: 0 auto; text-align: left">
            <p style="margin: 0 0 6px">Things you can try:</p>
            <ul style="margin: 0; padding-left: 18px; line-height: 1.8">
              <li>Use fewer or more general keywords (for example "normalization" instead of a whole sentence).</li>
              <li>Check the spelling of technical terms.</li>
              <li>Remove the course filter to search all courses.</li>
              <li>Ask your instructor to upload the relevant material or add an FAQ.</li>
            </ul>
          </div>
        </el-empty>
      </div>
      <div v-if="result.historyId" class="cq-muted" style="margin-top: 8px">
        This search was saved to your personal query history (entry #{{ result.historyId }}).
      </div>

      <div v-if="result.historyId" class="cq-card" style="margin-top: 14px" data-testid="feedback-card">
        <template v-if="feedback">
          <div style="font-weight: 600">
            Thanks — you rated this answer
            <el-tag :type="feedback.helpful ? 'success' : 'info'" size="small" effect="light">
              {{ feedback.helpful ? 'Helpful' : 'Not helpful' }}
            </el-tag>
          </div>
          <div v-if="feedback.comment" class="cq-muted" style="margin-top: 4px">Comment: {{ feedback.comment }}</div>
          <el-button size="small" text type="primary" style="margin-top: 6px; padding-left: 0" @click="editFeedback">Change feedback</el-button>
        </template>
        <template v-else>
          <div style="font-weight: 600; margin-bottom: 8px">Was this answer helpful?</div>
          <el-input
            v-model="feedbackComment"
            type="textarea"
            :rows="2"
            maxlength="500"
            show-word-limit
            placeholder="Optional comment — what was good or what was missing?"
            style="margin-bottom: 10px"
          />
          <el-button type="success" plain :loading="feedbackSaving" @click="submitFeedback(true)">Helpful</el-button>
          <el-button type="info" plain :loading="feedbackSaving" @click="submitFeedback(false)">Not helpful</el-button>
        </template>
      </div>
    </template>

    <div v-else-if="!loading && !error" class="cq-card">
      <el-empty description="Ask a question to search the uploaded course materials." />
    </div>
  </div>
</template>
