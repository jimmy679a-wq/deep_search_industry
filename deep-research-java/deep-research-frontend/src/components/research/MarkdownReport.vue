<template>
  <div class="markdown-report markdown-body" v-html="renderedContent"></div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { marked } from 'marked'
import DOMPurify from 'dompurify'

const props = defineProps<{
  content: string
}>()

const renderedContent = computed(() => {
  if (!props.content) return ''
  const raw = marked.parse(props.content, { async: false, breaks: true, gfm: true }) as string
  return DOMPurify.sanitize(raw)
})
</script>

<style scoped>
.markdown-report {
  padding: 24px;
  line-height: 1.8;
}
</style>
