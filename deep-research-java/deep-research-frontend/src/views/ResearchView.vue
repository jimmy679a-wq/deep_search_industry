<template>
  <a-layout class="research-layout">
    <!-- Header -->
    <a-layout-header class="header">
      <div class="logo">
        <img src="/favicon.svg" class="logo-icon" />
        <span>拓业智询</span>
      </div>
      <a-menu mode="horizontal" :selectedKeys="['research']" class="nav-menu">
        <a-menu-item key="research" @click="$router.push('/')">
          <BulbOutlined />
          深度研究
        </a-menu-item>
        <a-menu-item key="knowledge" @click="$router.push('/knowledge')">
          <DatabaseOutlined />
          知识库
        </a-menu-item>
        <a-menu-item key="history" @click="$router.push('/history')">
          <HistoryOutlined />
          历史记录
        </a-menu-item>
      </a-menu>
      <div class="header-right">
        <a-avatar size="small" class="user-avatar">
          <template #icon><UserOutlined /></template>
        </a-avatar>
        <span v-if="authStore.user" class="username">{{ authStore.user.username }}</span>
        <a-button type="text" size="small" @click="handleLogout">
          <LogoutOutlined />
          退出
        </a-button>
      </div>
    </a-layout-header>

    <a-layout class="main-content">
      <!-- Left panel: Messages & Progress -->
      <a-layout-sider width="440" class="left-panel" theme="light">
        <!-- Input -->
        <div class="input-area">
          <a-textarea
            v-model:value="inputQuery"
            placeholder="请输入研究课题，例如：2024年中国新能源汽车市场分析"
            :rows="3"
            :disabled="store.isRunning"
            :maxlength="500"
            show-count
            class="query-input"
            @keydown.ctrl.enter="startResearch"
          />
          <div class="input-actions">
            <a-space>
              <a-checkbox v-model:checked="searchWeb">联网搜索</a-checkbox>
              <a-checkbox v-model:checked="searchLocal">本地知识库</a-checkbox>
            </a-space>
            <a-space>
              <a-button v-if="store.isRunning" danger @click="store.cancelResearch">
                <PauseCircleOutlined />
                取消研究
              </a-button>
              <a-button v-else type="primary" :disabled="!inputQuery.trim()" @click="startResearch">
                <PlayCircleOutlined />
                开始研究
              </a-button>
            </a-space>
          </div>
        </div>

        <!-- Phase Progress -->
        <div v-if="store.phase" class="phase-progress">
          <a-steps :current="phaseIndex" size="small" :items="phaseSteps" />
        </div>

        <!-- Messages -->
        <div class="messages-scroll">
          <MessageList :messages="store.messages" />
        </div>
      </a-layout-sider>

      <!-- Right panel: Report & Charts -->
      <a-layout-content class="right-panel">
        <a-tabs v-model:activeKey="rightTab" class="right-tabs">
          <a-tab-pane key="report" tab="研究报告">
            <div v-if="store.finalReport" class="report-container">
              <div class="report-header">
                <h2>{{ store.query }}</h2>
                <a-tag v-if="store.qualityScore" :color="scoreColor(store.qualityScore)">
                  质量评分 {{ store.qualityScore }}/10
                </a-tag>
              </div>
              <a-divider style="margin: 12px 0 24px" />
              <MarkdownReport :content="store.finalReport" />
            </div>
            <div v-else-if="!store.isRunning" class="empty-state">
              <a-empty description="研究结果将在此显示">
                <template #image>
                  <FileSearchOutlined class="empty-icon" />
                </template>
              </a-empty>
            </div>
            <div v-else class="waiting-report">
              <a-spin tip="正在生成研究报告..." />
            </div>
          </a-tab-pane>

          <a-tab-pane key="charts" tab="图表数据">
            <div v-if="store.charts.length" class="charts-container">
              <ChartRenderer
                v-for="chart in store.charts"
                :key="chart.id"
                :chart="chart"
              />
            </div>
            <div v-else class="empty-state">
              <a-empty description="暂无图表数据">
                <template #image>
                  <BarChartOutlined class="empty-icon" />
                </template>
              </a-empty>
            </div>
          </a-tab-pane>

          <a-tab-pane key="sources" tab="搜索来源">
            <div class="sources-header" v-if="store.searchResults.length">
              <span class="sources-count">共 {{ store.searchResults.length }} 条来源</span>
            </div>
            <div v-if="store.searchResults.length" class="sources-container">
              <SearchResultCard
                v-for="result in store.searchResults"
                :key="result.id"
                :result="result"
              />
            </div>
            <div v-else class="empty-state">
              <a-empty description="暂无搜索结果">
                <template #image>
                  <GlobalOutlined class="empty-icon" />
                </template>
              </a-empty>
            </div>
          </a-tab-pane>
        </a-tabs>
      </a-layout-content>
    </a-layout>
  </a-layout>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'
import { useResearchStore } from '../stores/research'
import {
  BulbOutlined, DatabaseOutlined, HistoryOutlined, UserOutlined,
  LogoutOutlined, PlayCircleOutlined, PauseCircleOutlined,
  FileSearchOutlined, BarChartOutlined, GlobalOutlined
} from '@ant-design/icons-vue'
import MessageList from '../components/research/MessageList.vue'
import MarkdownReport from '../components/research/MarkdownReport.vue'
import ChartRenderer from '../components/research/ChartRenderer.vue'
import SearchResultCard from '../components/research/SearchResultCard.vue'

const router = useRouter()
const authStore = useAuthStore()
const store = useResearchStore()

const inputQuery = ref('')
const searchWeb = ref(true)
const searchLocal = ref(false)
const rightTab = ref('report')

const phaseSteps = [
  { title: '规划' },
  { title: '搜索' },
  { title: '分析' },
  { title: '撰写' },
  { title: '审核' },
  { title: '完成' }
]

const phaseIndex = computed(() => {
  const map: Record<string, number> = {
    INIT: 0, PLANNING: 0, RESEARCHING: 1, RE_RESEARCHING: 1,
    ANALYZING: 2, WRITING: 3, REVIEWING: 4, REVISING: 3, COMPLETED: 5
  }
  return map[store.phase] ?? 0
})

function scoreColor(score: number) {
  if (score >= 8) return 'green'
  if (score >= 6) return 'orange'
  return 'red'
}

function startResearch() {
  if (!inputQuery.value.trim()) return
  store.startResearch(inputQuery.value.trim(), searchWeb.value, searchLocal.value)
  rightTab.value = 'report'
}

function handleLogout() {
  authStore.logout()
  router.push('/login')
}

onMounted(() => {
  authStore.fetchUser()
})
</script>

<style scoped>
.research-layout {
  height: 100vh;
  background: #f5f6fa;
}

/* Header */
.header {
  display: flex;
  align-items: center;
  background: #fff;
  border-bottom: 1px solid #f0f0f0;
  padding: 0 24px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
  z-index: 10;
}

.logo {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 700;
  color: #1677ff;
  margin-right: 40px;
  white-space: nowrap;
  letter-spacing: 0.5px;
}

.logo-icon {
  width: 28px;
  height: 28px;
}

.nav-menu {
  flex: 1;
  border-bottom: none;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.user-avatar {
  background: #e6f4ff;
  color: #1677ff;
}

.username {
  color: #595959;
  font-size: 14px;
}

/* Main layout */
.main-content {
  height: calc(100vh - 64px);
}

/* Left panel */
.left-panel {
  border-right: 1px solid #f0f0f0;
  display: flex;
  flex-direction: column;
  background: #fff;
}

.input-area {
  padding: 16px;
  border-bottom: 1px solid #f0f0f0;
  background: #fafafa;
}

.query-input {
  border-radius: 8px;
  transition: border-color 0.2s, box-shadow 0.2s;
}

.query-input:focus {
  border-color: #1677ff;
  box-shadow: 0 0 0 2px rgba(22, 119, 255, 0.1);
}

.input-actions {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 10px;
}

.phase-progress {
  padding: 16px;
  border-bottom: 1px solid #f0f0f0;
  background: #fff;
}

.messages-scroll {
  flex: 1;
  overflow-y: auto;
  padding: 12px;
  scroll-behavior: smooth;
}

.messages-scroll::-webkit-scrollbar {
  width: 4px;
}

.messages-scroll::-webkit-scrollbar-thumb {
  background: #d9d9d9;
  border-radius: 2px;
}

.messages-scroll::-webkit-scrollbar-track {
  background: transparent;
}

/* Right panel */
.right-panel {
  padding: 0;
  overflow: hidden;
  background: #fff;
}

.right-tabs {
  height: 100%;
}

.right-tabs :deep(.ant-tabs-content) {
  height: 100%;
}

.right-tabs :deep(.ant-tabs-tabpane) {
  height: calc(100vh - 120px);
  overflow-y: auto;
  padding: 24px 32px;
}

.right-tabs :deep(.ant-tabs-nav) {
  padding: 0 24px;
  margin-bottom: 0;
}

.right-tabs :deep(.ant-tabs-tab) {
  padding: 12px 16px;
  font-size: 14px;
}

/* Report */
.report-container {
  max-width: 820px;
  margin: 0 auto;
}

.report-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.report-header h2 {
  margin: 0;
  font-size: 20px;
  color: #262626;
  flex: 1;
}

/* Charts & Sources */
.charts-container,
.sources-container {
  max-width: 900px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.sources-header {
  max-width: 900px;
  margin: 0 auto 12px;
}

.sources-count {
  font-size: 13px;
  color: #8c8c8c;
}

/* Waiting & Empty states */
.waiting-report {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 300px;
}

.empty-state {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 60%;
}

.empty-icon {
  font-size: 48px;
  color: #d9d9d9;
}
</style>
