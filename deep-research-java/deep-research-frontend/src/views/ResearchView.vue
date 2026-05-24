<template>
  <div class="app-shell">
    <!-- Sidebar -->
    <aside class="sidebar">
      <div class="sidebar-brand">
        <div class="brand-mark">拓</div>
        <div class="brand-text">
          <span class="brand-name">拓业智询</span>
          <span class="brand-sub">Deep Research Agent</span>
        </div>
      </div>

      <nav class="sidebar-nav">
        <a
          class="nav-item active"
          @click="$router.push('/')"
        >
          <RadarChartOutlined class="nav-icon" />
          <span>深度研究</span>
        </a>
        <a
          class="nav-item"
          @click="$router.push('/knowledge')"
        >
          <DatabaseOutlined class="nav-icon" />
          <span>知识库</span>
        </a>
        <a
          class="nav-item"
          @click="$router.push('/history')"
        >
          <HistoryOutlined class="nav-icon" />
          <span>历史记录</span>
        </a>
      </nav>

      <div class="sidebar-footer">
        <div class="user-chip">
          <div class="user-avatar-sm">
            {{ (authStore.user?.username || 'U')[0].toUpperCase() }}
          </div>
          <span class="user-name-sm">{{ authStore.user?.username || '用户' }}</span>
          <a class="logout-btn" @click="handleLogout" title="退出">
            <LogoutOutlined />
          </a>
        </div>
      </div>
    </aside>

    <!-- Main area -->
    <main class="main-arena">
      <!-- Left: Flow panel -->
      <section class="flow-panel">
        <!-- Input -->
        <div class="query-zone">
          <div class="query-label">
            <BulbOutlined />
            <span>研究课题</span>
          </div>
          <textarea
            v-model="inputQuery"
            class="query-textarea"
            placeholder="输入您想研究的行业课题..."
            :disabled="store.isRunning"
            rows="3"
            maxlength="500"
            @keydown.ctrl.enter="startResearch"
          ></textarea>
          <div class="query-footer">
            <div class="query-options">
              <label class="option-toggle" :class="{ on: searchWeb }">
                <input type="checkbox" v-model="searchWeb" />
                <GlobalOutlined />
                <span>联网</span>
              </label>
              <label class="option-toggle" :class="{ on: searchLocal }">
                <input type="checkbox" v-model="searchLocal" />
                <DatabaseOutlined />
                <span>知识库</span>
              </label>
              <a-select
                v-if="searchLocal"
                v-model:value="selectedKbId"
                :options="kbOptions"
                placeholder="选择知识库"
                size="small"
                class="kb-select"
                :disabled="store.isRunning"
              />
            </div>
            <div class="query-actions">
              <span class="char-count">{{ inputQuery.length }}/500</span>
              <button
                v-if="store.isRunning"
                class="btn-cancel"
                @click="store.cancelResearch"
              >
                <PauseCircleOutlined />
                中止
              </button>
              <button
                v-else
                class="btn-start"
                :disabled="!inputQuery.trim()"
                @click="startResearch"
              >
                <PlayCircleOutlined />
                开始研究
              </button>
            </div>
          </div>
        </div>

        <!-- Phase -->
        <div v-if="store.phase" class="phase-track">
          <div
            v-for="(step, i) in phaseSteps"
            :key="i"
            class="phase-dot"
            :class="{
              done: i < phaseIndex,
              current: i === phaseIndex,
              upcoming: i > phaseIndex
            }"
          >
            <div class="dot-pip"></div>
            <span class="dot-label">{{ step }}</span>
          </div>
        </div>

        <!-- Messages -->
        <div class="flow-stream">
          <MessageList :messages="store.messages" />
        </div>
      </section>

      <!-- Right: Output panel -->
      <section class="output-panel">
        <!-- Tabs -->
        <div class="output-tabs">
          <button
            v-for="tab in tabs"
            :key="tab.key"
            class="output-tab"
            :class="{ active: rightTab === tab.key }"
            @click="rightTab = tab.key"
          >
            <component :is="tab.icon" class="tab-icon" />
            {{ tab.label }}
            <span v-if="tab.count !== undefined" class="tab-badge">{{ tab.count }}</span>
          </button>
        </div>

        <!-- Report -->
        <div v-show="rightTab === 'report'" class="output-body">
          <div v-if="store.finalReport" class="report-wrap">
            <div class="report-title-bar">
              <h2 class="report-title">{{ store.query }}</h2>
              <div class="report-actions">
                <a-dropdown trigger="click">
                  <a-button size="small" class="export-btn">
                    <DownloadOutlined />
                    导出
                  </a-button>
                  <template #overlay>
                    <a-menu @click="({ key }: any) => key === 'pdf' ? handleExportPdf() : handleExportMd()">
                      <a-menu-item key="pdf">
                        <FilePdfOutlined />
                        导出 PDF
                      </a-menu-item>
                      <a-menu-item key="md">
                        <FileMarkdownOutlined />
                        导出 Markdown
                      </a-menu-item>
                    </a-menu>
                  </template>
                </a-dropdown>
                <div v-if="store.qualityScore" class="quality-pill" :class="scoreClass(store.qualityScore)">
                  <SafetyCertificateOutlined />
                  {{ store.qualityScore }}/10
                </div>
              </div>
            </div>
            <div class="report-divider"></div>
            <MarkdownReport ref="reportRef" :content="store.finalReport" />
          </div>
          <div v-else-if="!store.isRunning" class="empty-void">
            <div class="empty-art">
              <svg viewBox="0 0 120 120" fill="none" class="empty-svg">
                <circle cx="60" cy="60" r="50" stroke="var(--border)" stroke-width="2" stroke-dasharray="6 4"/>
                <path d="M40 50 L60 35 L80 50" stroke="var(--text-whisper)" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"/>
                <rect x="42" y="50" width="36" height="28" rx="3" stroke="var(--text-whisper)" stroke-width="2"/>
                <line x1="48" y1="60" x2="72" y2="60" stroke="var(--border)" stroke-width="1.5"/>
                <line x1="48" y1="66" x2="66" y2="66" stroke="var(--border)" stroke-width="1.5"/>
                <line x1="48" y1="72" x2="58" y2="72" stroke="var(--border)" stroke-width="1.5"/>
              </svg>
            </div>
            <p class="empty-hint">输入研究课题，开始您的深度行业研究</p>
            <p class="empty-sub">支持市场分析、竞品研究、政策解读等多种课题</p>
          </div>
          <div v-else class="waiting-zone">
            <div class="pulse-ring"></div>
            <p class="waiting-text">正在生成研究报告</p>
            <p class="waiting-sub">AI 多智能体协作中...</p>
          </div>
        </div>

        <!-- Charts -->
        <div v-show="rightTab === 'charts'" class="output-body">
          <div v-if="store.charts.length" class="grid-output">
            <ChartRenderer
              v-for="chart in store.charts"
              :key="chart.id"
              :chart="chart"
            />
          </div>
          <div v-else class="empty-void">
            <BarChartOutlined class="empty-glyph" />
            <p class="empty-hint">暂无图表数据</p>
          </div>
        </div>

        <!-- Sources -->
        <div v-show="rightTab === 'sources'" class="output-body">
          <div v-if="store.searchResults.length" class="grid-output">
            <div class="sources-count-bar">
              共 <strong>{{ store.searchResults.length }}</strong> 条来源
            </div>
            <SearchResultCard
              v-for="result in store.searchResults"
              :key="result.id"
              :result="result"
            />
          </div>
          <div v-else class="empty-void">
            <GlobalOutlined class="empty-glyph" />
            <p class="empty-hint">暂无搜索结果</p>
          </div>
        </div>
      </section>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { useResearchStore } from '../stores/research'
import { useKnowledgeStore } from '../stores/knowledge'
import {
  RadarChartOutlined, DatabaseOutlined, HistoryOutlined, LogoutOutlined,
  BulbOutlined, GlobalOutlined, PlayCircleOutlined, PauseCircleOutlined,
  FileTextOutlined, BarChartOutlined, ShareAltOutlined,
  SafetyCertificateOutlined, DownloadOutlined, FilePdfOutlined, FileMarkdownOutlined
} from '@ant-design/icons-vue'
import MessageList from '../components/research/MessageList.vue'
import MarkdownReport from '../components/research/MarkdownReport.vue'
import ChartRenderer from '../components/research/ChartRenderer.vue'
import SearchResultCard from '../components/research/SearchResultCard.vue'
import { exportMarkdown, exportPdf } from '../utils/export'

const router = useRouter()
const authStore = useAuthStore()
const store = useResearchStore()
const knowledgeStore = useKnowledgeStore()

const inputQuery = ref('')
const searchWeb = ref(true)
const searchLocal = ref(false)
const selectedKbId = ref<number | null>(null)
const rightTab = ref('report')
const reportRef = ref<InstanceType<typeof MarkdownReport>>()

const kbOptions = computed(() =>
  knowledgeStore.knowledgeBases.map(kb => ({ label: kb.name, value: kb.id }))
)

const phaseSteps = ['规划', '搜索', '分析', '撰写', '审核', '完成']

const tabs = computed(() => [
  { key: 'report', label: '研究报告', icon: FileTextOutlined },
  { key: 'charts', label: '图表数据', icon: BarChartOutlined, count: store.charts.length || undefined },
  { key: 'sources', label: '搜索来源', icon: ShareAltOutlined, count: store.searchResults.length || undefined }
])

const phaseIndex = computed(() => {
  const map: Record<string, number> = {
    INIT: 0, PLANNING: 0, RESEARCHING: 1, RE_RESEARCHING: 1,
    ANALYZING: 2, WRITING: 3, REVIEWING: 4, REVISING: 3, COMPLETED: 5
  }
  return map[store.phase] ?? 0
})

function scoreClass(score: number) {
  if (score >= 8) return 'score-high'
  if (score >= 6) return 'score-mid'
  return 'score-low'
}

function getExportFilename() {
  const q = store.query.slice(0, 30).replace(/[\\/:*?"<>|]/g, '')
  return q || '研究报告'
}

function handleExportMd() {
  exportMarkdown(store.finalReport, getExportFilename())
}

function handleExportPdf() {
  const el = reportRef.value?.el
  if (el) exportPdf(el, getExportFilename())
}

function startResearch() {
  if (!inputQuery.value.trim()) return
  store.startResearch(inputQuery.value.trim(), searchWeb.value, searchLocal.value,
    searchLocal.value ? selectedKbId.value : undefined)
  rightTab.value = 'report'
}

function handleLogout() {
  authStore.logout()
  router.push('/login')
}

onMounted(() => {
  authStore.fetchUser()
  knowledgeStore.fetchList()
  const sid = router.currentRoute.value.query.sessionId as string
  if (sid) {
    store.loadSession(sid)
    rightTab.value = 'report'
  }
})
</script>

<style scoped>
/* ═══════════════════════════════════════
   App Shell
   ═══════════════════════════════════════ */
.app-shell {
  display: flex;
  height: 100vh;
  overflow: hidden;
  background: var(--surface-warm);
}

/* ═══════════════════════════════════════
   Sidebar — Deep navy
   ═══════════════════════════════════════ */
.sidebar {
  width: 220px;
  min-width: 220px;
  background: var(--ink);
  display: flex;
  flex-direction: column;
  padding: 0;
  position: relative;
  overflow: hidden;
}

.sidebar::before {
  content: '';
  position: absolute;
  top: -60%;
  left: -40%;
  width: 180%;
  height: 180%;
  background: radial-gradient(ellipse, rgba(229, 148, 58, 0.06) 0%, transparent 60%);
  pointer-events: none;
}

.sidebar-brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 24px 20px 20px;
  position: relative;
}

.brand-mark {
  width: 36px;
  height: 36px;
  background: var(--accent);
  color: #fff;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-family: 'Noto Serif SC', serif;
  font-size: 18px;
  font-weight: 700;
  flex-shrink: 0;
  box-shadow: 0 2px 8px rgba(229, 148, 58, 0.3);
}

.brand-text {
  display: flex;
  flex-direction: column;
}

.brand-name {
  font-size: 16px;
  font-weight: 700;
  color: #fff;
  letter-spacing: 0.5px;
  line-height: 1.2;
}

.brand-sub {
  font-size: 10.5px;
  color: var(--text-on-dark-dim);
  letter-spacing: 0.3px;
  margin-top: 1px;
}

/* Nav */
.sidebar-nav {
  flex: 1;
  padding: 8px 10px;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.nav-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  border-radius: 8px;
  color: var(--text-on-dark-dim);
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.15s;
  text-decoration: none;
}

.nav-item:hover {
  background: rgba(255, 255, 255, 0.06);
  color: var(--text-on-dark);
}

.nav-item.active {
  background: rgba(255, 255, 255, 0.1);
  color: #fff;
}

.nav-item.active .nav-icon {
  color: var(--accent);
}

.nav-icon {
  font-size: 16px;
  opacity: 0.7;
}

/* Sidebar footer */
.sidebar-footer {
  padding: 16px 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.06);
}

.user-chip {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-avatar-sm {
  width: 30px;
  height: 30px;
  border-radius: 8px;
  background: var(--accent);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
  font-weight: 700;
  flex-shrink: 0;
}

.user-name-sm {
  flex: 1;
  font-size: 13px;
  color: var(--text-on-dark);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.logout-btn {
  color: var(--text-on-dark-dim);
  cursor: pointer;
  padding: 4px;
  border-radius: 4px;
  transition: color 0.15s;
}

.logout-btn:hover { color: var(--danger); }

/* ═══════════════════════════════════════
   Main Arena — Two-panel layout
   ═══════════════════════════════════════ */
.main-arena {
  flex: 1;
  display: flex;
  overflow: hidden;
}

/* ── Flow Panel (left) ── */
.flow-panel {
  width: 420px;
  min-width: 420px;
  display: flex;
  flex-direction: column;
  border-right: 1px solid var(--border);
  background: var(--surface);
}

/* Query zone */
.query-zone {
  padding: 20px;
  border-bottom: 1px solid var(--border-soft);
  background: var(--surface);
}

.query-label {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  font-weight: 600;
  color: var(--text-quiet);
  text-transform: uppercase;
  letter-spacing: 0.5px;
  margin-bottom: 10px;
}

.query-label .anticon {
  color: var(--accent);
  font-size: 14px;
}

.query-textarea {
  width: 100%;
  border: 1.5px solid var(--border);
  border-radius: var(--radius-md);
  padding: 12px 14px;
  font-size: 14px;
  font-family: inherit;
  color: var(--text-hero);
  line-height: 1.6;
  resize: none;
  transition: border-color 0.2s, box-shadow 0.2s;
  background: var(--surface-warm);
  box-sizing: border-box;
}

.query-textarea::placeholder {
  color: var(--text-whisper);
}

.query-textarea:focus {
  outline: none;
  border-color: var(--ink);
  box-shadow: 0 0 0 3px var(--accent-glow);
  background: var(--surface);
}

.query-textarea:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

.query-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
  gap: 8px;
}

.query-options {
  display: flex;
  gap: 6px;
  align-items: center;
  flex-wrap: wrap;
}

.option-toggle {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 4px 10px;
  border-radius: 20px;
  font-size: 12px;
  color: var(--text-quiet);
  border: 1px solid var(--border);
  cursor: pointer;
  transition: all 0.15s;
  user-select: none;
}

.option-toggle input { display: none; }

.option-toggle.on {
  background: var(--ink);
  color: #fff;
  border-color: var(--ink);
}

.option-toggle .anticon { font-size: 12px; }

.kb-select {
  width: 160px;
  margin-left: 2px;
}

.query-options :deep(.kb-select .ant-select-selector) {
  border-radius: 20px !important;
  font-size: 12px;
  height: 28px !important;
  line-height: 28px !important;
}

.query-options :deep(.kb-select .ant-select-selection-item) {
  line-height: 28px !important;
}

.query-options :deep(.kb-select .ant-select-selection-placeholder) {
  line-height: 28px !important;
}

.query-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.char-count {
  font-size: 11px;
  color: var(--text-whisper);
}

.btn-start {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 18px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  font-family: inherit;
  border: none;
  cursor: pointer;
  background: var(--ink);
  color: #fff;
  transition: all 0.2s;
  box-shadow: 0 2px 6px rgba(13, 17, 23, 0.2);
}

.btn-start:hover:not(:disabled) {
  background: var(--ink-soft);
  transform: translateY(-1px);
  box-shadow: 0 4px 12px rgba(13, 17, 23, 0.25);
}

.btn-start:disabled {
  opacity: 0.35;
  cursor: not-allowed;
  box-shadow: none;
}

.btn-cancel {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 6px 16px;
  border-radius: 8px;
  font-size: 13px;
  font-weight: 600;
  font-family: inherit;
  border: 1.5px solid var(--danger);
  cursor: pointer;
  background: transparent;
  color: var(--danger);
  transition: all 0.15s;
}

.btn-cancel:hover {
  background: var(--danger-bg);
}

/* Phase track */
.phase-track {
  display: flex;
  align-items: center;
  padding: 14px 20px;
  gap: 0;
  border-bottom: 1px solid var(--border-soft);
  background: var(--surface-warm);
}

.phase-dot {
  display: flex;
  align-items: center;
  flex: 1;
  position: relative;
}

.phase-dot:last-child { flex: 0 0 auto; }

.dot-pip {
  width: 10px;
  height: 10px;
  border-radius: 50%;
  border: 2px solid var(--border);
  background: var(--surface);
  flex-shrink: 0;
  transition: all 0.3s;
  position: relative;
  z-index: 1;
}

.phase-dot.done .dot-pip {
  background: var(--success);
  border-color: var(--success);
}

.phase-dot.current .dot-pip {
  background: var(--accent);
  border-color: var(--accent);
  box-shadow: 0 0 0 4px var(--accent-glow);
  animation: pipPulse 2s ease-in-out infinite;
}

@keyframes pipPulse {
  0%, 100% { box-shadow: 0 0 0 4px var(--accent-glow); }
  50% { box-shadow: 0 0 0 8px rgba(229, 148, 58, 0.06); }
}

.phase-dot:not(:last-child)::after {
  content: '';
  flex: 1;
  height: 2px;
  background: var(--border);
  margin: 0 4px;
}

.phase-dot.done:not(:last-child)::after {
  background: var(--success);
}

.dot-label {
  position: absolute;
  top: 18px;
  left: 50%;
  transform: translateX(-50%);
  font-size: 10px;
  color: var(--text-whisper);
  white-space: nowrap;
  font-weight: 500;
}

.phase-dot.current .dot-label {
  color: var(--accent);
  font-weight: 600;
}

.phase-dot.done .dot-label {
  color: var(--success);
}

/* Flow stream */
.flow-stream {
  flex: 1;
  overflow-y: auto;
  padding: 28px 14px 14px;
}

/* ── Output Panel (right) ── */
.output-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: var(--surface);
}

.output-tabs {
  display: flex;
  gap: 0;
  padding: 0 28px;
  border-bottom: 1px solid var(--border);
  background: var(--surface);
}

.output-tab {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 14px 20px;
  font-size: 14px;
  font-weight: 500;
  color: var(--text-quiet);
  border: none;
  background: none;
  cursor: pointer;
  font-family: inherit;
  border-bottom: 2px solid transparent;
  margin-bottom: -1px;
  transition: all 0.15s;
}

.output-tab:hover { color: var(--text-body); }

.output-tab.active {
  color: var(--text-hero);
  font-weight: 600;
  border-bottom-color: var(--ink);
}

.tab-icon { font-size: 15px; }

.tab-badge {
  background: var(--accent-soft);
  color: var(--accent);
  font-size: 11px;
  font-weight: 700;
  padding: 1px 7px;
  border-radius: 10px;
  min-width: 18px;
  text-align: center;
}

.output-body {
  flex: 1;
  overflow-y: auto;
  padding: 28px 32px;
}

/* Report */
.report-wrap {
  max-width: 800px;
  margin: 0 auto;
}

.report-title-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.report-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

.export-btn {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: 12px;
  color: var(--text-quiet);
  border-color: var(--border);
}

.export-btn:hover {
  color: var(--text-hero);
  border-color: var(--ink);
}

.report-title {
  margin: 0;
  font-size: 20px;
  font-weight: 700;
  color: var(--text-hero);
  flex: 1;
  line-height: 1.3;
}

.quality-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 5px 14px;
  border-radius: 20px;
  font-size: 13px;
  font-weight: 600;
  flex-shrink: 0;
}

.score-high { background: var(--success-bg); color: var(--success); }
.score-mid  { background: var(--warning-bg); color: var(--warning); }
.score-low  { background: var(--danger-bg); color: var(--danger); }

.report-divider {
  height: 1px;
  background: linear-gradient(90deg, var(--ink) 0%, var(--border) 40%, transparent 100%);
  margin: 16px 0 28px;
}

/* Charts & Sources */
.grid-output {
  max-width: 880px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.sources-count-bar {
  font-size: 13px;
  color: var(--text-quiet);
  padding-bottom: 4px;
}

/* Empty states */
.empty-void {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 60%;
  gap: 12px;
}

.empty-art { width: 100px; height: 100px; }
.empty-svg { width: 100%; height: 100%; }

.empty-glyph {
  font-size: 44px;
  color: var(--border);
}

.empty-hint {
  font-size: 15px;
  color: var(--text-quiet);
  margin: 0;
}

.empty-sub {
  font-size: 13px;
  color: var(--text-whisper);
  margin: 0;
}

/* Waiting */
.waiting-zone {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  height: 300px;
  gap: 16px;
}

.pulse-ring {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  border: 3px solid var(--border);
  border-top-color: var(--accent);
  animation: spin 1s linear infinite;
}

@keyframes spin { to { transform: rotate(360deg); } }

.waiting-text {
  font-size: 15px;
  color: var(--text-body);
  font-weight: 500;
  margin: 0;
}

.waiting-sub {
  font-size: 13px;
  color: var(--text-quiet);
  margin: 0;
}
</style>
