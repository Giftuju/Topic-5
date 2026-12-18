<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { historyApi } from '../../api'
import { errorMessage, formatDateTime } from '../../utils/format'
import FaqAnswerCard from '../../components/FaqAnswerCard.vue'
import PassageCard from '../../components/PassageCard.vue'

const router = useRouter()

const rows = ref([])
const total = ref(0)
const page = ref(1)
const size = 10
const loading = ref(false)

const drawerVisible = ref(false)
const detailLoading = ref(false)
const detail = ref(null)

async function load() {
  loading.value = true
  try {
    const data = await historyApi.list({ page: page.value - 1, size })
    rows.value = data.content
    total.value = data.totalElements
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load your query history'))
  } finally {
    loading.value = false
  }
}

onMounted(load)

async function openDetail(row) {
  drawerVisible.value = true
  detail.value = null
  detailLoading.value = true
  try {
    detail.value = await historyApi.get(row.id)
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load this history entry'))
    drawerVisible.value = false
  } finally {
    detailLoading.value = false
  }
}

function normalizePassage(passage) {
  return { ...passage, content: passage.passageText, rank: passage.rank }
}

async function remove(row) {
  try {
    await ElMessageBox.confirm(
      `Delete the history entry "${row.queryText}"? The stored result snapshot will also be removed.`,
      'Delete history entry',
      { type: 'warning', confirmButtonText: 'Delete', cancelButtonText: 'Cancel' }
    )
    await historyApi.remove(row.id)
    ElMessage.success('History entry deleted')
    if (rows.value.length === 1 && page.value > 1) page.value -= 1
    await load()
  } catch (err) {
    if (err !== 'cancel' && err !== 'close') ElMessage.error(errorMessage(err, 'Could not delete the entry'))
  }
}

function rerun(row) {
  router.push({ path: '/search', query: { q: row.queryText } })
}

function onPageChange(newPage) {
  page.value = newPage
  load()
}
</script>

<template>
  <div>
    <div class="cq-page-header">
      <div>
        <h1 class="cq-page-title">My query history</h1>
        <p class="cq-page-subtitle">Every question you have asked, with the answers and passages that were shown at the time. Only you can see this history.</p>
      </div>
      <el-button type="primary" @click="router.push('/search')">Ask a new question</el-button>
    </div>

    <div class="cq-card">
      <el-table v-loading="loading" :data="rows" style="width: 100%" empty-text="You have not asked any questions yet.">
        <el-table-column label="Question" min-width="240">
          <template #default="{ row }">
            <strong>{{ row.queryText }}</strong>
            <div v-if="row.topFaqQuestion" class="cq-muted">FAQ: {{ row.topFaqQuestion }}</div>
          </template>
        </el-table-column>
        <el-table-column label="Course filter" width="170">
          <template #default="{ row }">{{ row.courseName || 'All courses' }}</template>
        </el-table-column>
        <el-table-column label="Results" width="130">
          <template #default="{ row }">
            <el-tag size="small" effect="plain">{{ row.resultCount }} passage(s)</el-tag>
            <el-tag v-if="row.faqMatchCount" size="small" type="success" effect="plain" style="margin-top: 4px">{{ row.faqMatchCount }} FAQ</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Asked at" width="170">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="Actions" width="250" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="openDetail(row)">View</el-button>
            <el-button size="small" type="primary" plain @click="rerun(row)">Run again</el-button>
            <el-button size="small" type="danger" plain @click="remove(row)">Delete</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="total > size" style="display: flex; justify-content: flex-end; margin-top: 14px">
        <el-pagination
          layout="prev, pager, next"
          :total="total"
          :page-size="size"
          :current-page="page"
          @current-change="onPageChange"
        />
      </div>
    </div>

    <el-drawer v-model="drawerVisible" title="Query history entry" size="640px">
      <div v-if="detailLoading"><el-skeleton :rows="6" animated /></div>
      <template v-else-if="detail">
        <div class="cq-card cq-card--soft" style="margin-bottom: 14px">
          <div style="font-size: 18px; font-weight: 700">{{ detail.queryText }}</div>
          <div class="cq-muted" style="margin-top: 4px">
            Asked {{ formatDateTime(detail.createdAt) }} · Course filter: {{ detail.courseName || 'All courses' }} · {{ detail.durationMs }} ms
          </div>
        </div>

        <template v-if="detail.topFaq">
          <div class="section-heading">FAQ answer shown at the time</div>
          <FaqAnswerCard
            :faq="{ question: detail.topFaq.question, answer: detail.topFaq.answer, courseName: detail.courseName, score: null }"
            primary
          />
          <el-alert
            v-if="!detail.topFaq.faqStillExists"
            type="warning"
            :closable="false"
            show-icon
            title="This FAQ has since been deleted or replaced. The snapshot above is what was shown when you asked."
            style="margin-bottom: 14px"
          />
        </template>

        <div class="section-heading">Passages shown at the time ({{ detail.passages.length }})</div>
        <el-alert
          v-if="detail.passages.some((p) => !p.sourceAvailable)"
          type="warning"
          :closable="false"
          show-icon
          title="Some source documents have since been removed from the repository. Their saved text snapshot is still shown below."
          style="margin-bottom: 12px"
        />
        <PassageCard
          v-for="passage in detail.passages"
          :key="passage.rank"
          :passage="normalizePassage(passage)"
        />
        <el-empty v-if="!detail.passages.length && !detail.topFaq" description="No results were returned for this query." />
      </template>
    </el-drawer>
  </div>
</template>
