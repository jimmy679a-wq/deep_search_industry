<template>
  <div class="message-list">
    <div
      v-for="msg in messages"
      :key="msg.id"
      class="message-item"
      :class="'msg-' + msg.type"
    >
      <!-- Thought -->
      <div v-if="msg.type === 'thought'" class="msg-thought">
        <div class="msg-row">
          <BulbOutlined class="msg-icon" />
          <div class="msg-body">
            <div
              class="msg-text"
              :class="{ expanded: expandedIds.has(msg.id) }"
              ref="textRefs"
            >
              {{ msg.content?.message || msg.content }}
            </div>
            <a
              v-if="isOverflow(msg.id)"
              class="msg-expand-btn"
              @click="toggleExpand(msg.id)"
            >
              {{ expandedIds.has(msg.id) ? '收起' : '展开' }}
              <DownOutlined v-if="!expandedIds.has(msg.id)" class="expand-icon" />
              <UpOutlined v-else class="expand-icon" />
            </a>
          </div>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Phase transition -->
      <div v-else-if="msg.type === 'phase'" class="msg-phase">
        <div class="msg-row">
          <RightOutlined class="msg-icon" />
          <span>进入阶段: <strong>{{ phaseLabel(msg.content?.phase) }}</strong></span>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Search progress -->
      <div v-else-if="msg.type === 'search_progress'" class="msg-search-progress">
        <div class="msg-row">
          <SearchOutlined class="msg-icon" />
          <div class="msg-body">
            <div class="msg-search-info">
              <span class="msg-agent">{{ msg.content?.agent }}</span>
              <span>正在搜索:</span>
              <span class="msg-query">"{{ msg.content?.query }}"</span>
              <a-tag size="small" color="orange">{{ msg.content?.progress }}</a-tag>
            </div>
          </div>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Search results -->
      <div v-else-if="msg.type === 'search_results'" class="msg-search-results">
        <div class="msg-row">
          <FileSearchOutlined class="msg-icon" />
          <span>找到 <strong>{{ msg.content?.results?.length || 0 }}</strong> 条搜索结果</span>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Outline -->
      <div v-else-if="msg.type === 'outline'" class="msg-outline">
        <div class="msg-row">
          <ProfileOutlined class="msg-icon" />
          <div class="msg-body">
            <span>研究大纲已生成</span>
            <div class="msg-outline-tags">
              <a-tag color="green">{{ msg.content?.sections?.length || 0 }} 个章节</a-tag>
              <a-tag color="purple">{{ msg.content?.hypotheses?.length || 0 }} 个假设</a-tag>
            </div>
          </div>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Chart -->
      <div v-else-if="msg.type === 'chart'" class="msg-chart">
        <div class="msg-row">
          <BarChartOutlined class="msg-icon" />
          <span>图表已生成: <strong>{{ msg.content?.title }}</strong></span>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Review -->
      <div v-else-if="msg.type === 'review'" class="msg-review">
        <div class="msg-row">
          <SafetyCertificateOutlined class="msg-icon" />
          <div class="msg-body">
            <div class="msg-review-header">
              <a-tag :color="scoreColor(msg.content?.qualityScore)">
                评分 {{ msg.content?.qualityScore }}/10
              </a-tag>
              <span v-if="msg.content?.criticalCount" class="msg-review-count critical">
                {{ msg.content?.criticalCount }} 严重
              </span>
              <span v-if="msg.content?.majorCount" class="msg-review-count major">
                {{ msg.content?.majorCount }} 重要
              </span>
            </div>
            <div
              v-if="msg.content?.summary"
              class="msg-text"
              :class="{ expanded: expandedIds.has(msg.id) }"
            >
              {{ msg.content.summary }}
            </div>
            <a
              v-if="msg.content?.summary && isOverflow(msg.id)"
              class="msg-expand-btn"
              @click="toggleExpand(msg.id)"
            >
              {{ expandedIds.has(msg.id) ? '收起' : '展开详情' }}
              <DownOutlined v-if="!expandedIds.has(msg.id)" class="expand-icon" />
              <UpOutlined v-else class="expand-icon" />
            </a>
          </div>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Warning -->
      <div v-else-if="msg.type === 'warning'" class="msg-warning">
        <div class="msg-row">
          <WarningOutlined class="msg-icon" />
          <span>{{ msg.content?.message || msg.content }}</span>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Error -->
      <div v-else-if="msg.type === 'error'" class="msg-error">
        <div class="msg-row">
          <CloseCircleOutlined class="msg-icon" />
          <span>{{ msg.content?.message || msg.content }}</span>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Complete -->
      <div v-else-if="msg.type === 'complete'" class="msg-complete">
        <div class="msg-row">
          <CheckCircleOutlined class="msg-icon" />
          <span>研究完成! 质量评分: <strong>{{ msg.content?.qualityScore }}/10</strong></span>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Fallback -->
      <div v-else class="msg-default">
        <div class="msg-row">
          <InfoCircleOutlined class="msg-icon" />
          <div class="msg-body">
            <div
              class="msg-text"
              :class="{ expanded: expandedIds.has(msg.id) }"
            >
              {{ typeof msg.content === 'string' ? msg.content : JSON.stringify(msg.content) }}
            </div>
            <a
              v-if="isOverflow(msg.id)"
              class="msg-expand-btn"
              @click="toggleExpand(msg.id)"
            >
              {{ expandedIds.has(msg.id) ? '收起' : '展开' }}
              <DownOutlined v-if="!expandedIds.has(msg.id)" class="expand-icon" />
              <UpOutlined v-else class="expand-icon" />
            </a>
          </div>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, nextTick, watch } from 'vue'
import {
  BulbOutlined, RightOutlined, SearchOutlined, FileSearchOutlined,
  ProfileOutlined, BarChartOutlined, SafetyCertificateOutlined,
  WarningOutlined, CloseCircleOutlined, CheckCircleOutlined, InfoCircleOutlined,
  DownOutlined, UpOutlined
} from '@ant-design/icons-vue'

const props = defineProps<{
  messages: Array<{
    id: string
    type: string
    content: any
    timestamp: number
  }>
}>()

const expandedIds = reactive(new Set<string>())
const overflowIds = reactive(new Set<string>())

function phaseLabel(phase: string) {
  const map: Record<string, string> = {
    INIT: '初始化', PLANNING: '研究规划', RESEARCHING: '信息搜索',
    RE_RESEARCHING: '补充搜索', ANALYZING: '数据分析', WRITING: '报告撰写',
    REVIEWING: '报告审核', REVISING: '报告修订', COMPLETED: '研究完成'
  }
  return map[phase] || phase
}

function scoreColor(score: number) {
  if (score >= 8) return 'green'
  if (score >= 6) return 'orange'
  return 'red'
}

function formatTime(ts: number) {
  return new Date(ts).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit', second: '2-digit' })
}

function toggleExpand(id: string) {
  if (expandedIds.has(id)) {
    expandedIds.delete(id)
  } else {
    expandedIds.add(id)
  }
}

function isOverflow(id: string) {
  return overflowIds.has(id)
}

watch(() => props.messages.length, () => {
  nextTick(() => {
    const items = document.querySelectorAll('.message-item')
    items.forEach(item => {
      const textEl = item.querySelector('.msg-text') as HTMLElement
      if (textEl) {
        const id = item.getAttribute('data-msg-id')
        if (id && textEl.scrollHeight > textEl.clientHeight + 2) {
          overflowIds.add(id)
        }
      }
    })
  })
}, { immediate: true })
</script>

<style scoped>
.message-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.message-item {
  padding: 10px 14px;
  border-radius: 10px;
  font-size: 13px;
  line-height: 1.6;
  animation: fadeIn 0.3s ease;
  position: relative;
}

@keyframes fadeIn {
  from { opacity: 0; transform: translateY(6px); }
  to { opacity: 1; transform: translateY(0); }
}

.msg-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}

.msg-icon {
  margin-top: 3px;
  flex-shrink: 0;
  font-size: 14px;
}

.msg-body {
  flex: 1;
  min-width: 0;
}

.msg-text {
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  word-break: break-all;
}

.msg-text.expanded {
  -webkit-line-clamp: unset;
  display: block;
}

.msg-expand-btn {
  display: inline-flex;
  align-items: center;
  gap: 2px;
  margin-top: 4px;
  font-size: 12px;
  cursor: pointer;
  opacity: 0.7;
  transition: opacity 0.2s;
}

.msg-expand-btn:hover {
  opacity: 1;
}

.expand-icon {
  font-size: 10px;
}

.msg-time {
  display: block;
  font-size: 11px;
  color: rgba(0, 0, 0, 0.3);
  margin-top: 4px;
  text-align: right;
}

/* Search progress */
.msg-search-info {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
}

.msg-agent {
  font-weight: 600;
}

.msg-query {
  color: inherit;
  opacity: 0.8;
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

/* Outline */
.msg-outline-tags {
  margin-top: 4px;
  display: flex;
  gap: 6px;
}

/* Review */
.msg-review-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.msg-review-count {
  font-size: 12px;
  font-weight: 500;
}

.msg-review-count.critical { color: #ff4d4f; }
.msg-review-count.major { color: #fa8c16; }

/* Theme colors */
.msg-thought {
  background: #f0f5ff;
  color: #1d39c4;
}
.msg-thought .msg-icon { color: #1890ff; }
.msg-thought .msg-expand-btn { color: #1890ff; }

.msg-phase {
  background: #f6ffed;
  color: #135200;
}
.msg-phase .msg-icon { color: #52c41a; }

.msg-search-progress {
  background: #fffbe6;
  color: #874d00;
}
.msg-search-progress .msg-icon { color: #fa8c16; }
.msg-search-progress .msg-expand-btn { color: #fa8c16; }

.msg-search-results {
  background: #fff7e6;
  color: #874d00;
}
.msg-search-results .msg-icon { color: #fa8c16; }

.msg-outline {
  background: #f6ffed;
  color: #135200;
}
.msg-outline .msg-icon { color: #52c41a; }

.msg-chart {
  background: #f9f0ff;
  color: #531dab;
}
.msg-chart .msg-icon { color: #722ed1; }

.msg-review {
  background: #e6fffb;
  color: #006d75;
}
.msg-review .msg-icon { color: #13c2c2; }
.msg-review .msg-expand-btn { color: #13c2c2; }

.msg-warning {
  background: #fffbe6;
  color: #874d00;
}
.msg-warning .msg-icon { color: #faad14; }

.msg-error {
  background: #fff2f0;
  color: #a8071a;
}
.msg-error .msg-icon { color: #ff4d4f; }

.msg-complete {
  background: linear-gradient(135deg, #f6ffed 0%, #d9f7be 100%);
  color: #135200;
  border: 1px solid #b7eb8f;
}
.msg-complete .msg-icon { color: #52c41a; }

.msg-default {
  background: #fafafa;
  color: #666;
}
.msg-default .msg-expand-btn { color: #999; }
</style>
