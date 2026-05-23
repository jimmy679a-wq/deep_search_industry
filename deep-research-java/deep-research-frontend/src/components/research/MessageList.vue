<template>
  <div class="message-list">
    <div
      v-for="msg in messages"
      :key="msg.id"
      class="message-item"
      :class="'msg-' + msg.type"
    >
      <!-- Thought -->
      <div v-if="msg.type === 'thought'" class="msg-card">
        <div class="msg-row">
          <div class="msg-dot blue"></div>
          <div class="msg-body">
            <div class="msg-label">推理过程</div>
            <div
              class="msg-text"
              :class="{ expanded: expandedIds.has(msg.id) }"
            >{{ msg.content?.message || msg.content }}</div>
            <a
              v-if="isOverflow(msg.id)"
              class="msg-expand"
              @click="toggleExpand(msg.id)"
            >{{ expandedIds.has(msg.id) ? '收起' : '展开' }} {{ expandedIds.has(msg.id) ? '∧' : '∨' }}</a>
          </div>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Phase transition -->
      <div v-else-if="msg.type === 'phase'" class="msg-card phase">
        <div class="msg-row">
          <div class="msg-dot green"></div>
          <span>进入 <strong>{{ phaseLabel(msg.content?.phase) }}</strong> 阶段</span>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Search progress -->
      <div v-else-if="msg.type === 'search_progress'" class="msg-card search">
        <div class="msg-row">
          <div class="msg-dot amber pulse"></div>
          <div class="msg-body">
            <div class="msg-label">{{ msg.content?.agent }}</div>
            <div class="msg-search-line">
              搜索中: <span class="query-text">"{{ msg.content?.query }}"</span>
              <span class="progress-tag">{{ msg.content?.progress }}</span>
            </div>
          </div>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Search results -->
      <div v-else-if="msg.type === 'search_results'" class="msg-card">
        <div class="msg-row">
          <div class="msg-dot amber"></div>
          <span>发现 <strong>{{ msg.content?.results?.length || 0 }}</strong> 条搜索结果</span>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Outline -->
      <div v-else-if="msg.type === 'outline'" class="msg-card">
        <div class="msg-row">
          <div class="msg-dot green"></div>
          <div class="msg-body">
            <span>研究大纲已生成</span>
            <div class="msg-tags">
              <span class="mini-tag green">{{ msg.content?.sections?.length || 0 }} 章节</span>
              <span class="mini-tag purple">{{ msg.content?.hypotheses?.length || 0 }} 假设</span>
            </div>
          </div>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Chart -->
      <div v-else-if="msg.type === 'chart'" class="msg-card">
        <div class="msg-row">
          <div class="msg-dot purple"></div>
          <span>图表已生成: <strong>{{ msg.content?.title }}</strong></span>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Review -->
      <div v-else-if="msg.type === 'review'" class="msg-card review">
        <div class="msg-row">
          <div class="msg-dot teal"></div>
          <div class="msg-body">
            <div class="review-header">
              <span class="score-badge" :class="scoreClass(msg.content?.qualityScore)">
                {{ msg.content?.qualityScore }}/10
              </span>
              <span v-if="msg.content?.criticalCount" class="issue-count critical">{{ msg.content?.criticalCount }} 严重</span>
              <span v-if="msg.content?.majorCount" class="issue-count major">{{ msg.content?.majorCount }} 重要</span>
            </div>
            <div
              v-if="msg.content?.summary"
              class="msg-text"
              :class="{ expanded: expandedIds.has(msg.id) }"
            >{{ msg.content.summary }}</div>
            <a
              v-if="msg.content?.summary && isOverflow(msg.id)"
              class="msg-expand"
              @click="toggleExpand(msg.id)"
            >{{ expandedIds.has(msg.id) ? '收起详情' : '展开详情' }} {{ expandedIds.has(msg.id) ? '∧' : '∨' }}</a>
          </div>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Warning -->
      <div v-else-if="msg.type === 'warning'" class="msg-card warning">
        <div class="msg-row">
          <div class="msg-dot amber"></div>
          <span>{{ msg.content?.message || msg.content }}</span>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Error -->
      <div v-else-if="msg.type === 'error'" class="msg-card error">
        <div class="msg-row">
          <div class="msg-dot red"></div>
          <span>{{ msg.content?.message || msg.content }}</span>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Complete -->
      <div v-else-if="msg.type === 'complete'" class="msg-card complete">
        <div class="msg-row">
          <div class="msg-dot green glow"></div>
          <span>研究完成 &middot; 质量评分 <strong>{{ msg.content?.qualityScore }}/10</strong></span>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>

      <!-- Fallback -->
      <div v-else class="msg-card">
        <div class="msg-row">
          <div class="msg-dot gray"></div>
          <div class="msg-body">
            <div
              class="msg-text"
              :class="{ expanded: expandedIds.has(msg.id) }"
            >{{ typeof msg.content === 'string' ? msg.content : JSON.stringify(msg.content) }}</div>
            <a
              v-if="isOverflow(msg.id)"
              class="msg-expand"
              @click="toggleExpand(msg.id)"
            >{{ expandedIds.has(msg.id) ? '收起' : '展开' }} {{ expandedIds.has(msg.id) ? '∧' : '∨' }}</a>
          </div>
        </div>
        <span class="msg-time">{{ formatTime(msg.timestamp) }}</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, nextTick, watch } from 'vue'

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

function scoreClass(score: number) {
  if (score >= 8) return 'high'
  if (score >= 6) return 'mid'
  return 'low'
}

function formatTime(ts: number) {
  return new Date(ts).toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit', second: '2-digit' })
}

function toggleExpand(id: string) {
  if (expandedIds.has(id)) expandedIds.delete(id)
  else expandedIds.add(id)
}

function isOverflow(id: string) {
  return overflowIds.has(id)
}

watch(() => props.messages.length, () => {
  nextTick(() => {
    const items = document.querySelectorAll('.message-item')
    items.forEach(item => {
      const textEl = item.querySelector('.msg-text') as HTMLElement
      if (textEl && textEl.scrollHeight > textEl.clientHeight + 2) {
        const id = item.getAttribute('data-msg-id')
        if (id) overflowIds.add(id)
      }
    })
  })
}, { immediate: true })
</script>

<style scoped>
.message-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.message-item {
  animation: slideIn 0.25s ease;
}

@keyframes slideIn {
  from { opacity: 0; transform: translateY(8px); }
  to { opacity: 1; transform: translateY(0); }
}

.msg-card {
  padding: 10px 14px;
  border-radius: 8px;
  border-left: 3px solid transparent;
  font-size: 13px;
  line-height: 1.5;
  position: relative;
  transition: background 0.15s;
}

.msg-row {
  display: flex;
  align-items: flex-start;
  gap: 10px;
}

/* Dots — replaces icons */
.msg-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;
  margin-top: 5px;
}

.msg-dot.blue   { background: #1f6feb; }
.msg-dot.green  { background: #2ea043; }
.msg-dot.amber  { background: #d29922; }
.msg-dot.purple { background: #8957e5; }
.msg-dot.teal   { background: #3fb9a6; }
.msg-dot.red    { background: #cf222e; }
.msg-dot.gray   { background: #d0d7de; }

.msg-dot.pulse {
  animation: dotPulse 1.5s ease-in-out infinite;
}

@keyframes dotPulse {
  0%, 100% { opacity: 1; transform: scale(1); }
  50% { opacity: 0.5; transform: scale(0.8); }
}

.msg-dot.glow {
  box-shadow: 0 0 6px 2px rgba(46, 160, 67, 0.3);
}

.msg-body {
  flex: 1;
  min-width: 0;
}

.msg-label {
  font-size: 11px;
  font-weight: 600;
  color: var(--text-quiet);
  text-transform: uppercase;
  letter-spacing: 0.4px;
  margin-bottom: 2px;
}

.msg-text {
  overflow: hidden;
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  word-break: break-all;
  color: var(--text-body);
}

.msg-text.expanded {
  -webkit-line-clamp: unset;
  display: block;
}

.msg-expand {
  display: inline-block;
  margin-top: 3px;
  font-size: 11px;
  color: var(--text-quiet);
  cursor: pointer;
  transition: color 0.15s;
}
.msg-expand:hover { color: var(--text-hero); }

.msg-time {
  display: block;
  font-size: 10px;
  color: var(--text-whisper);
  margin-top: 3px;
  text-align: right;
}

/* Search */
.msg-search-line {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--text-body);
}

.query-text {
  color: var(--text-hero);
  max-width: 180px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.progress-tag {
  font-size: 10px;
  font-weight: 600;
  padding: 1px 6px;
  border-radius: 8px;
  background: var(--accent-soft);
  color: var(--accent);
  flex-shrink: 0;
}

/* Tags */
.msg-tags { display: flex; gap: 6px; margin-top: 4px; }

.mini-tag {
  font-size: 10px;
  font-weight: 600;
  padding: 2px 8px;
  border-radius: 8px;
}

.mini-tag.green  { background: var(--success-bg); color: var(--success); }
.mini-tag.purple { background: #f0edff; color: #8957e5; }

/* Review */
.review-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 4px;
}

.score-badge {
  font-size: 11px;
  font-weight: 700;
  padding: 2px 8px;
  border-radius: 8px;
}

.score-badge.high { background: var(--success-bg); color: var(--success); }
.score-badge.mid  { background: var(--warning-bg); color: var(--warning); }
.score-badge.low  { background: var(--danger-bg); color: var(--danger); }

.issue-count {
  font-size: 11px;
  font-weight: 600;
}

.issue-count.critical { color: var(--danger); }
.issue-count.major { color: var(--warning); }

/* Theme — very subtle tints */
.msg-thought { background: #f8faff; border-left-color: #1f6feb; }
.msg-phase { background: #f3fbf5; border-left-color: #2ea043; }
.msg-search-progress { background: #fffcf0; border-left-color: #d29922; }
.msg-search-results { background: #fffcf0; border-left-color: #d29922; }
.msg-outline { background: #f3fbf5; border-left-color: #2ea043; }
.msg-chart { background: #f9f5ff; border-left-color: #8957e5; }
.msg-review { background: #f0faf8; border-left-color: #3fb9a6; }
.msg-warning { background: #fffcf0; border-left-color: #d29922; }
.msg-error { background: #fff5f4; border-left-color: #cf222e; }
.msg-complete {
  background: linear-gradient(135deg, #f3fbf5 0%, #e8f8eb 100%);
  border-left-color: #2ea043;
  border: 1px solid rgba(46, 160, 67, 0.15);
}
.msg-default { background: #fafafa; border-left-color: #d0d7de; }
</style>
