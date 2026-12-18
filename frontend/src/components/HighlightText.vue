<script setup>
import { computed } from 'vue'
import { buildSegments } from '../utils/highlight'

/**
 * Renders text with highlighted keyword ranges. Every segment is rendered with Vue's
 * text interpolation (equivalent to textContent), never with v-html, so extracted
 * document content can never inject HTML or scripts (XSS protection).
 */
const props = defineProps({
  text: { type: String, default: '' },
  highlights: { type: Array, default: () => [] }
})

const segments = computed(() => buildSegments(props.text, props.highlights))
</script>

<template>
  <span class="highlight-text">
    <template v-for="(segment, index) in segments" :key="index">
      <mark v-if="segment.highlight" class="hl">{{ segment.text }}</mark>
      <template v-else>{{ segment.text }}</template>
    </template>
  </span>
</template>
