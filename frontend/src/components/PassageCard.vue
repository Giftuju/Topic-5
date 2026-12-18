<script setup>
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import HighlightText from './HighlightText.vue'
import { citationText, errorMessage } from '../utils/format'
import { downloadDocument } from '../api'

const props = defineProps({
  passage: { type: Object, required: true }
})

const downloading = ref(false)
const citation = computed(() => citationText(props.passage))
const breakdownText = computed(() => {
  const b = props.passage.breakdown
  if (!b) return ''
  const pct = (value) => `${Math.round(value * 100)}%`
  return `Full-text relevance ${pct(b.fullText)} · Term coverage ${pct(b.coverage)} · Phrase proximity ${pct(b.phrase)} · Section match ${pct(b.section)}`
})

async function download() {
  if (!props.passage.documentId) return
  downloading.value = true
  try {
    await downloadDocument(props.passage.documentId, props.passage.documentTitle)
  } catch (err) {
    ElMessage.error(errorMessage(err, 'Could not download the document'))
  } finally {
    downloading.value = false
  }
}
</script>

<template>
  <article class="passage-card">
    <div class="passage-card__head">
      <div>
        <div class="passage-card__title">
          <span class="passage-card__rank">{{ passage.rank }}</span>
          <span>{{ passage.documentTitle }}</span>
          <el-tag v-if="passage.courseCode" size="small" effect="plain">{{ passage.courseCode }}</el-tag>
          <el-tag v-if="passage.sourceAvailable === false" size="small" type="warning">Source document removed</el-tag>
        </div>
        <div v-if="citation" class="passage-card__cite">{{ citation }}</div>
      </div>
      <el-tooltip v-if="passage.breakdown" placement="left" :content="breakdownText">
        <el-tag type="success" effect="light" round>Relevance {{ passage.score }}</el-tag>
      </el-tooltip>
      <el-tag v-else-if="passage.score !== null && passage.score !== undefined" type="success" effect="light" round>
        Score {{ passage.score }}
      </el-tag>
    </div>

    <div class="passage-card__body">
      <HighlightText :text="passage.content" :highlights="passage.highlights" />
    </div>

    <div class="passage-card__foot">
      <div>
        <span v-for="term in passage.matchedTerms || []" :key="term" class="term-chip">{{ term }}</span>
      </div>
      <el-button
        v-if="passage.documentId && passage.sourceAvailable !== false"
        size="small"
        :loading="downloading"
        @click="download"
      >
        Open source document
      </el-button>
    </div>
  </article>
</template>
