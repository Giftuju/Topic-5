<script setup>
import { computed } from 'vue'
import { statusMeta } from '../utils/format'

const props = defineProps({
  status: { type: String, default: '' }
})

const meta = computed(() => statusMeta(props.status))
</script>

<template>
  <el-tag :type="meta.type" size="small" effect="light">{{ meta.label }}</el-tag>
</template>
