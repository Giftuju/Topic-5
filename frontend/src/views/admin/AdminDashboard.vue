<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { adminApi } from '../../api'
import { errorMessage, formatDateTime } from '../../utils/format'
import StatusTag from '../../components/StatusTag.vue'

const stats = ref(null)
const loading = ref(false)

async function load() {
  loading.value = true
  try {
    stats.value = await adminApi.stats()
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not load dashboard statistics'))
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div>
    <div class="cq-page-header">
      <div>
        <h1 class="cq-page-title">Administration dashboard</h1>
        <p class="cq-page-subtitle">Site-wide overview of users, courses, documents, FAQs and student questions.</p>
      </div>
      <el-button :loading="loading" @click="load">Refresh statistics</el-button>
    </div>

    <div v-loading="loading">
      <template v-if="stats">
        <div class="stat-grid">
          <div class="stat-card">
            <div class="stat-card__label">Users</div>
            <div class="stat-card__value">{{ stats.totalUsers }}</div>
            <div class="stat-card__hint">{{ stats.activeUsers }} active · {{ stats.usersByRole.STUDENT || 0 }} students · {{ stats.usersByRole.INSTRUCTOR || 0 }} instructors</div>
          </div>
          <div class="stat-card">
            <div class="stat-card__label">Categories &amp; courses</div>
            <div class="stat-card__value">{{ stats.categories }} / {{ stats.courses }}</div>
            <div class="stat-card__hint">course categories / courses</div>
          </div>
          <div class="stat-card">
            <div class="stat-card__label">Documents</div>
            <div class="stat-card__value">{{ stats.documents }}</div>
            <div class="stat-card__hint">
              {{ stats.documentsByStatus.READY || 0 }} ready · {{ stats.documentsByStatus.PROCESSING || 0 }} processing · {{ stats.documentsByStatus.FAILED || 0 }} failed
            </div>
          </div>
          <div class="stat-card">
            <div class="stat-card__label">Knowledge chunks</div>
            <div class="stat-card__value">{{ stats.chunks }}</div>
            <div class="stat-card__hint">searchable passages in the index</div>
          </div>
          <div class="stat-card">
            <div class="stat-card__label">FAQs</div>
            <div class="stat-card__value">{{ stats.faqs }}</div>
            <div class="stat-card__hint">standard questions and answers</div>
          </div>
          <div class="stat-card">
            <div class="stat-card__label">Student queries</div>
            <div class="stat-card__value">{{ stats.totalQueries }}</div>
            <div class="stat-card__hint">{{ stats.queriesLast7Days }} in the last 7 days · {{ stats.noResultQueries }} without results</div>
          </div>
          <div class="stat-card">
            <div class="stat-card__label">Answer feedback</div>
            <div class="stat-card__value">{{ stats.helpfulFeedbackCount + stats.notHelpfulFeedbackCount }}</div>
            <div class="stat-card__hint">{{ stats.helpfulFeedbackCount }} helpful · {{ stats.notHelpfulFeedbackCount }} not helpful</div>
          </div>
        </div>

        <el-row :gutter="16">
          <el-col :xs="24" :lg="12" style="margin-bottom: 16px">
            <div class="cq-card" style="height: 100%">
              <div class="section-heading" style="margin-top: 0">Most frequent student questions</div>
              <p class="cq-muted" style="margin-top: 0">Aggregated across all students — no student names or individual histories are shown.</p>
              <el-table :data="stats.topQueries" empty-text="No student queries yet.">
                <el-table-column prop="query" label="Question" min-width="200" />
                <el-table-column prop="total" label="Times asked" width="110" />
                <el-table-column prop="noResultCount" label="No result" width="95" />
                <el-table-column label="Last asked" width="150">
                  <template #default="{ row }">{{ formatDateTime(row.lastAskedAt) }}</template>
                </el-table-column>
              </el-table>
            </div>
          </el-col>
          <el-col :xs="24" :lg="12" style="margin-bottom: 16px">
            <div class="cq-card" style="height: 100%">
              <div class="section-heading" style="margin-top: 0">Unanswered questions (knowledge gaps)</div>
              <p class="cq-muted" style="margin-top: 0">Queries with no FAQ match and no passage — good candidates for new materials or FAQs.</p>
              <el-table :data="stats.unansweredQueries" empty-text="Every question found at least one FAQ or passage.">
                <el-table-column prop="query" label="Question" min-width="200" />
                <el-table-column prop="total" label="Times asked" width="110" />
                <el-table-column label="Last asked" width="150">
                  <template #default="{ row }">{{ formatDateTime(row.lastAskedAt) }}</template>
                </el-table-column>
              </el-table>
            </div>
          </el-col>
        </el-row>

        <div class="cq-card" style="margin-bottom: 16px">
          <div class="section-heading" style="margin-top: 0">Recently uploaded documents</div>
          <el-table :data="stats.recentDocuments" empty-text="No documents have been uploaded yet.">
            <el-table-column prop="title" label="Title" min-width="200" />
            <el-table-column prop="courseCode" label="Course" width="95" />
            <el-table-column prop="uploaderName" label="Uploaded by" width="170" />
            <el-table-column label="Status" width="110">
              <template #default="{ row }"><StatusTag :status="row.status" /></template>
            </el-table-column>
            <el-table-column prop="chunkCount" label="Chunks" width="80" />
            <el-table-column label="Uploaded" width="160">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
        </div>

        <div class="cq-card" data-testid="recent-feedback">
          <div class="section-heading" style="margin-top: 0">Recent answer feedback</div>
          <p class="cq-muted" style="margin-top: 0">The latest ratings students gave to answers, with any optional comment. Student names are not shown.</p>
          <el-table :data="stats.recentFeedback" empty-text="No feedback has been submitted yet.">
            <el-table-column prop="queryText" label="Question asked" min-width="220" />
            <el-table-column label="Rating" width="120">
              <template #default="{ row }">
                <el-tag :type="row.helpful ? 'success' : 'info'" size="small" effect="light">{{ row.helpful ? 'Helpful' : 'Not helpful' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="Comment" min-width="220">
              <template #default="{ row }">
                <span v-if="row.comment">{{ row.comment }}</span>
                <span v-else class="cq-muted">No comment</span>
              </template>
            </el-table-column>
            <el-table-column label="When" width="160">
              <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
            </el-table-column>
          </el-table>
        </div>
      </template>
    </div>
  </div>
</template>
