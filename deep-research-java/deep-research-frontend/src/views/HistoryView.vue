<template>
  <a-layout class="history-layout">
    <a-layout-header class="header">
      <div class="logo">
        <img src="/favicon.svg" class="logo-icon" />
        <span>拓业智询</span>
      </div>
      <a-menu mode="horizontal" :selectedKeys="['history']" class="nav-menu">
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
    </a-layout-header>

    <a-layout-content class="content">
      <div class="page-header">
        <h2>研究历史</h2>
        <span class="session-count" v-if="sessions.length">共 {{ sessions.length }} 条记录</span>
      </div>

      <a-spin :spinning="loading">
        <div v-if="!loading && sessions.length === 0" class="empty-state">
          <a-empty description="暂无研究记录">
            <template #image>
              <HistoryOutlined class="empty-icon" />
            </template>
          </a-empty>
        </div>

        <div v-else class="session-list">
          <div
            v-for="item in paginatedSessions"
            :key="item.id"
            class="session-card"
            @click="viewSession(item)"
          >
            <div class="session-main">
              <div class="session-title">
                <span class="session-query">{{ item.query }}</span>
                <a-tag :color="statusColor(item.status)" class="status-tag">
                  {{ statusText(item.status) }}
                </a-tag>
              </div>
              <div class="session-meta">
                <span class="meta-item">
                  <ClockCircleOutlined />
                  {{ formatDate(item.createdAt) }}
                </span>
                <span v-if="item.completedAt" class="meta-item">
                  <CheckCircleOutlined />
                  完成于 {{ formatDate(item.completedAt) }}
                </span>
              </div>
            </div>
            <div class="session-actions" @click.stop>
              <a-button
                v-if="item.status === 'running'"
                type="primary"
                size="small"
                @click="resumeSession(item.id)"
              >
                <PlayCircleOutlined />
                继续
              </a-button>
              <a-button
                v-if="item.status === 'completed'"
                type="link"
                size="small"
                @click="viewSession(item)"
              >
                查看详情
              </a-button>
              <a-button
                type="text"
                danger
                size="small"
                @click="deleteSession(item.id)"
              >
                <DeleteOutlined />
              </a-button>
            </div>
          </div>
        </div>

        <div v-if="sessions.length > pageSize" class="pagination-wrap">
          <a-pagination
            v-model:current="currentPage"
            :total="sessions.length"
            :page-size="pageSize"
            size="small"
            show-less-items
          />
        </div>
      </a-spin>
    </a-layout-content>
  </a-layout>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import {
  BulbOutlined, DatabaseOutlined, HistoryOutlined,
  ClockCircleOutlined, CheckCircleOutlined, PlayCircleOutlined, DeleteOutlined
} from '@ant-design/icons-vue'
import api from '../api'
import { useResearchStore } from '../stores/research'

const router = useRouter()
const researchStore = useResearchStore()
const sessions = ref<any[]>([])
const loading = ref(false)
const currentPage = ref(1)
const pageSize = 10

const paginatedSessions = computed(() => {
  const start = (currentPage.value - 1) * pageSize
  return sessions.value.slice(start, start + pageSize)
})

async function fetchSessions() {
  loading.value = true
  try {
    const { data } = await api.get('/research/sessions')
    sessions.value = Array.isArray(data) ? data : []
  } catch {
    sessions.value = []
  } finally {
    loading.value = false
  }
}

function resumeSession(sessionId: string) {
  researchStore.resumeResearch(sessionId)
  router.push('/')
}

function viewSession(item: any) {
  if (item.status === 'running') {
    resumeSession(item.id)
  } else {
    router.push({ path: '/', query: { sessionId: item.id } })
  }
}

async function deleteSession(sessionId: string) {
  try {
    sessions.value = sessions.value.filter(s => s.id !== sessionId)
    message.success('已删除')
  } catch {
    message.error('删除失败')
  }
}

function statusColor(status: string) {
  const map: Record<string, string> = {
    running: 'processing', completed: 'success', cancelled: 'default', failed: 'error'
  }
  return map[status] || 'default'
}

function statusText(status: string) {
  const map: Record<string, string> = {
    running: '进行中', completed: '已完成', cancelled: '已取消', failed: '失败'
  }
  return map[status] || status
}

function formatDate(date: string) {
  if (!date) return ''
  return new Date(date).toLocaleString('zh-CN')
}

onMounted(fetchSessions)
</script>

<style scoped>
.history-layout {
  min-height: 100vh;
  background: #f5f6fa;
}

.header {
  display: flex;
  align-items: center;
  background: #fff;
  border-bottom: 1px solid #f0f0f0;
  padding: 0 24px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}

.logo {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 18px;
  font-weight: 700;
  color: #1677ff;
  margin-right: 40px;
}

.logo-icon {
  width: 28px;
  height: 28px;
}

.nav-menu {
  flex: 1;
  border-bottom: none;
}

.content {
  padding: 32px 48px;
  max-width: 960px;
  margin: 0 auto;
}

.page-header {
  display: flex;
  align-items: baseline;
  gap: 12px;
  margin-bottom: 20px;
}

.page-header h2 {
  margin: 0;
  font-size: 22px;
  color: #262626;
}

.session-count {
  font-size: 14px;
  color: #8c8c8c;
}

/* Session list */
.session-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.session-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  background: #fff;
  border-radius: 10px;
  padding: 14px 18px;
  border: 1px solid #f0f0f0;
  cursor: pointer;
  transition: box-shadow 0.2s, border-color 0.2s, transform 0.15s;
}

.session-card:hover {
  border-color: #d9d9d9;
  box-shadow: 0 2px 12px rgba(0, 0, 0, 0.06);
  transform: translateY(-1px);
}

.session-main {
  flex: 1;
  min-width: 0;
}

.session-title {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 6px;
}

.session-query {
  font-size: 15px;
  font-weight: 500;
  color: #262626;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.status-tag {
  flex-shrink: 0;
}

.session-meta {
  display: flex;
  align-items: center;
  gap: 16px;
  font-size: 13px;
  color: #8c8c8c;
}

.meta-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.session-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

/* Pagination */
.pagination-wrap {
  display: flex;
  justify-content: center;
  margin-top: 24px;
}

/* Empty */
.empty-state {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 100px 0;
}

.empty-icon {
  font-size: 48px;
  color: #d9d9d9;
}
</style>
