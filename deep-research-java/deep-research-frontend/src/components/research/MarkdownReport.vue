<template>
  <div ref="containerRef" class="markdown-report markdown-body" v-html="renderedContent"></div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { marked } from 'marked'
import DOMPurify from 'dompurify'

const props = defineProps<{
  content: string
}>()

const containerRef = ref<HTMLElement>()

const renderedContent = computed(() => {
  if (!props.content) return ''
  const raw = marked.parse(props.content, { async: false, breaks: true, gfm: true }) as string
  return DOMPurify.sanitize(raw)
})

defineExpose({ el: containerRef })
</script>

<style scoped>
.markdown-report {
  padding: 0 0 40px;
}
</style>
