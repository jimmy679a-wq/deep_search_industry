<template>
  <div class="source-card">
    <div class="source-top">
      <a :href="result.url" target="_blank" rel="noopener noreferrer" class="source-title">
        {{ result.title }}
      </a>
      <span v-if="result.source" class="source-badge">{{ result.source }}</span>
    </div>
    <p
      class="source-snippet"
      :class="{ expanded: isExpanded }"
    >{{ result.snippet }}</p>
    <a
      v-if="snippetOverflow"
      class="source-expand"
      @click="isExpanded = !isExpanded"
    >{{ isExpanded ? '收起' : '展开' }} {{ isExpanded ? '∧' : '∨' }}</a>
    <div class="source-footer">
      <a :href="result.url" target="_blank" rel="noopener noreferrer" class="source-url">
        {{ displayUrl }}
      </a>
      <span v-if="result.date" class="source-date">{{ result.date }}</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, nextTick } from 'vue'

const props = defineProps<{
  result: {
    id: string
    title: string
    source: string
    url: string
    snippet: string
    date: string
  }
}>()

const isExpanded = ref(false)
const snippetOverflow = ref(false)

const displayUrl = computed(() => {
  try { return new URL(props.result.url).hostname }
  catch { return props.result.url }
})

onMounted(() => {
  nextTick(() => {
    if (props.result.snippet && props.result.snippet.length > 120) {
      snippetOverflow.value = true
    }
  })
})
</script>

<style scoped>
.source-card {
  background: var(--surface);
  border: 1px solid var(--border-soft);
  border-radius: var(--radius-md);
  padding: 16px 18px;
  transition: all 0.2s;
}

.source-card:hover {
  border-color: var(--border);
  box-shadow: var(--shadow-sm);
}

.source-top {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.source-title {
  font-weight: 600;
  font-size: 14px;
  color: var(--text-hero);
  text-decoration: none;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  line-height: 1.4;
  transition: color 0.15s;
}

.source-title:hover {
  color: var(--info);
}

.source-badge {
  font-size: 10px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 8px;
  background: #f0f0ee;
  color: var(--text-quiet);
  flex-shrink: 0;
  max-width: 120px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.source-snippet {
  font-size: 13px;
  color: var(--text-quiet);
  line-height: 1.7;
  margin: 4px 0 6px;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  word-break: break-all;
  transition: all 0.25s ease;
}

.source-snippet.expanded {
  -webkit-line-clamp: unset;
  display: block;
}

.source-expand {
  display: inline-block;
  font-size: 11px;
  color: var(--text-whisper);
  cursor: pointer;
  margin-bottom: 6px;
  transition: color 0.15s;
}
.source-expand:hover { color: var(--text-hero); }

.source-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 11px;
  color: var(--text-whisper);
  padding-top: 8px;
  border-top: 1px solid var(--border-soft);
}

.source-url {
  color: var(--text-whisper);
  text-decoration: none;
  transition: color 0.15s;
}
.source-url:hover { color: var(--info); }

.source-date {
  color: var(--text-whisper);
}
</style>
