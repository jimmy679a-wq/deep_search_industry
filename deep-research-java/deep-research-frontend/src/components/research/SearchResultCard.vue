<template>
  <a-card class="search-result-card" size="small" hoverable>
    <div class="result-header">
      <a :href="result.url" target="_blank" rel="noopener noreferrer" class="result-title">
        {{ result.title }}
      </a>
      <a-tag v-if="result.source" size="small" color="blue">{{ result.source }}</a-tag>
    </div>
    <p
      class="result-snippet"
      :class="{ expanded: isExpanded }"
    >{{ result.snippet }}</p>
    <a
      v-if="snippetOverflow"
      class="result-expand-btn"
      @click="isExpanded = !isExpanded"
    >
      {{ isExpanded ? '收起' : '展开全文' }}
      <DownOutlined v-if="!isExpanded" class="expand-icon" />
      <UpOutlined v-else class="expand-icon" />
    </a>
    <div class="result-footer">
      <a :href="result.url" target="_blank" rel="noopener noreferrer" class="result-url">
        <LinkOutlined />
        {{ displayUrl }}
      </a>
      <span v-if="result.date" class="result-date">
        <ClockCircleOutlined />
        {{ result.date }}
      </span>
    </div>
  </a-card>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, nextTick } from 'vue'
import { DownOutlined, UpOutlined, LinkOutlined, ClockCircleOutlined } from '@ant-design/icons-vue'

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
  try {
    return new URL(props.result.url).hostname
  } catch {
    return props.result.url
  }
})

onMounted(() => {
  nextTick(() => {
    const el = document.getElementById(`snippet-${props.result.id}`)
    if (el && el.scrollHeight > el.clientHeight + 2) {
      snippetOverflow.value = true
    } else if (props.result.snippet && props.result.snippet.length > 120) {
      snippetOverflow.value = true
    }
  })
})
</script>

<style scoped>
.search-result-card {
  margin-bottom: 8px;
  border-radius: 10px;
  transition: box-shadow 0.2s, transform 0.2s;
}

.search-result-card:hover {
  transform: translateY(-1px);
}

.result-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
}

.result-title {
  font-weight: 600;
  font-size: 14px;
  color: #1677ff;
  text-decoration: none;
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  line-height: 1.5;
}

.result-title:hover {
  text-decoration: underline;
  color: #4096ff;
}

.result-snippet {
  font-size: 13px;
  color: #595959;
  line-height: 1.7;
  margin: 6px 0;
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  word-break: break-all;
  transition: all 0.3s ease;
}

.result-snippet.expanded {
  -webkit-line-clamp: unset;
  display: block;
}

.result-expand-btn {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  font-size: 12px;
  color: #1677ff;
  margin-bottom: 6px;
  cursor: pointer;
  opacity: 0.8;
  transition: opacity 0.2s;
}

.result-expand-btn:hover {
  opacity: 1;
}

.expand-icon {
  font-size: 10px;
}

.result-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
  color: #8c8c8c;
  padding-top: 6px;
  border-top: 1px solid #f0f0f0;
}

.result-url {
  color: #8c8c8c;
  text-decoration: none;
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.result-url:hover {
  color: #1677ff;
}

.result-date {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}
</style>
