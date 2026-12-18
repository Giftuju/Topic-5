<script setup>
defineProps({
  faq: { type: Object, required: true },
  primary: { type: Boolean, default: false }
})
</script>

<template>
  <section class="faq-card" :class="{ 'faq-card--secondary': !primary }">
    <div class="faq-card__label">{{ primary ? 'Prioritised standard answer' : 'Standard answer' }}</div>
    <h3 class="faq-card__question">{{ faq.question }}</h3>
    <p class="faq-card__answer">{{ faq.answer }}</p>
    <div class="cq-muted">
      <el-tag v-if="faq.courseName" size="small" effect="plain" style="margin-right: 6px">{{ faq.courseName }}</el-tag>
      <el-tag v-if="faq.documentTitle" size="small" type="info" effect="plain" style="margin-right: 6px">
        Linked material: {{ faq.documentTitle }}
      </el-tag>
      <span v-if="faq.score !== null && faq.score !== undefined">FAQ match score {{ Math.round(faq.score * 100) }}%</span>
    </div>
  </section>
</template>
