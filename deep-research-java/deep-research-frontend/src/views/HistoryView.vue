<template>
  <div class="app-shell">
    <!-- Sidebar (same as ResearchView) -->
    <aside class="sidebar">
      <div class="sidebar-brand">
        <div class="brand-mark">拓</div>
        <div class="brand-text">
          <span class="brand-name">拓业智询</span>
          <span class="brand-sub">Deep Research Agent</span>
        </div>
      </div>
      <nav class="sidebar-nav">
        <a class="nav-item" @click="$router.push('/')">
          <RadarChartOutlined class="nav-icon" /><span>深度研究</span>
        </a>
        <a class="nav-item" @click="$router.push('/knowledge')">
          <DatabaseOutlined class="nav-icon" /><span>知识库</span>
        </a>
        <a class="nav-item active" @click="$router.push('/history')">
          <HistoryOutlined class="nav-icon" /><span>历史记录</span>
        </a>
      </nav>
      <div class="sidebar-footer">
        <div class="user-chip">
          <div class="user-avatar-sm">{{ (authStore.user?.username || 'U')[0].toUpperCase() }}</div>
          <span class="user-name-sm">{{ authStore.user?.username || '用户' }}</span>
        </div>
      </div>
    </aside>

    <!-- Content -->
    <main class="page-body">
      <div class="page-wrap">
        <div class="page-heading">
          <div>
            <h2>研究历史</h2>
            <p class="page-subtitle" v-if="sessions.length">共 {{ sessions.length }} 条记录</p>
          </div>
        </div>

        <a-spin :spinning="loading">
          <div v-if="!loading && sessions.length === 0" class="empty-zone">
            <HistoryOutlined class="empty-glyph" />
            <p class="empty-title">暂无研究记录</p>
            <p class="empty-sub">开始一次深度研究，记录将出现在这里</p>
          </div>

          <div v-else class="session-list">
            <div
              v-for="item in paginatedSessions"
              :key="item.id"
              class="session-row"
              @click="viewSession(item)"
            >
              <div class="session-indicator" :class="'ind-' + item.status"></div>
              <div class="session-info">
                <div class="session-top">
                  <span class="session-query">{{ item.query }}</span>
                  <span class="status-badge" :class="'badge-' + item.status">
                    {{ statusText(item.status) }}
                  </span>
                </div>
                <div class="session-dates">
                  <span>{{ formatDate(item.createdAt) }}</span>
                  <span v-if="item.completedAt"> &rarr; {{ formatDate(item.completedAt) }}</span>
                </div>
              </div>
              <div class="session-right" @click.stop>
                <button
                  v-if="item.status === 'running'"
                  class="pill-btn"
                  @click="resumeSession(item.id)"
                >继续</button>
                <button
                  class="icon-btn danger"
                  @click="deleteSession(item.id)"
                  title="删除"
                >&times;</button>
              </div>
            </div>
          </div>

          <div v-if="sessions.length > pageSize" class="pagination-zone">
            <a-pagination
              v-model:current="currentPage"
              :total="sessions.length"
              :page-size="pageSize"
              size="small"
              show-less-items
            />
          </div>
        </a-spin>
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import {
  RadarChartOutlined, DatabaseOutlined, HistoryOutlined
} from '@ant-design/icons-vue'
import api from '../api'
import { useResearchStore } from '../stores/research'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const researchStore = useResearchStore()
const authStore = useAuthStore()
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
  } catch { sessions.value = [] }
  finally { loading.value = false }
}

function resumeSession(id: string) {
  researchStore.resumeResearch(id)
  router.push('/')
}

function viewSession(item: any) {
  if (item.status === 'running') resumeSession(item.id)
  else router.push({ path: '/', query: { sessionId: item.id } })
}

function deleteSession(id: string) {
  sessions.value = sessions.value.filter(s => s.id !== id)
  message.success('已删除')
}

function statusText(status: string) {
  const map: Record<string, string> = { running: '进行中', completed: '已完成', cancelled: '已取消', failed: '失败' }
  return map[status] || status
}

function formatDate(d: string) {
  if (!d) return ''
  return new Date(d).toLocaleString('zh-CN')
}

onMounted(() => { fetchSessions(); authStore.fetchUser() })
</script>

<style scoped>
.app-shell { display: flex; height: 100vh; overflow: hidden; }

/* Sidebar — identical to ResearchView */
.sidebar { width: 220px; min-width: 220px; background: var(--ink); display: flex; flex-direction: column; position: relative; overflow: hidden; }
.sidebar::before { content: ''; position: absolute; top: -60%; left: -40%; width: 180%; height: 180%; background: radial-gradient(ellipse, rgba(229,148,58,0.06) 0%, transparent 60%); pointer-events: none; }
.sidebar-brand { display: flex; align-items: center; gap: 12px; padding: 24px 20px 20px; position: relative; }
.brand-mark { width: 36px; height: 36px; background: var(--accent); color: #fff; border-radius: 10px; display: flex; align-items: center; justify-content: center; font-family: 'Noto Serif SC',serif; font-size: 18px; font-weight: 700; flex-shrink: 0; box-shadow: 0 2px 8px rgba(229,148,58,0.3); }
.brand-text { display: flex; flex-direction: column; }
.brand-name { font-size: 16px; font-weight: 700; color: #fff; letter-spacing: 0.5px; }
.brand-sub { font-size: 10.5px; color: var(--text-on-dark-dim); }
.sidebar-nav { flex: 1; padding: 8px 10px; display: flex; flex-direction: column; gap: 2px; }
.nav-item { display: flex; align-items: center; gap: 10px; padding: 10px 14px; border-radius: 8px; color: var(--text-on-dark-dim); font-size: 14px; font-weight: 500; cursor: pointer; transition: all 0.15s; text-decoration: none; }
.nav-item:hover { background: rgba(255,255,255,0.06); color: var(--text-on-dark); }
.nav-item.active { background: rgba(255,255,255,0.1); color: #fff; }
.nav-item.active .nav-icon { color: var(--accent); }
.nav-icon { font-size: 16px; opacity: 0.7; }
.sidebar-footer { padding: 16px 14px; border-top: 1px solid rgba(255,255,255,0.06); }
.user-chip { display: flex; align-items: center; gap: 10px; }
.user-avatar-sm { width: 30px; height: 30px; border-radius: 8px; background: var(--accent); color: #fff; display: flex; align-items: center; justify-content: center; font-size: 13px; font-weight: 700; }
.user-name-sm { flex: 1; font-size: 13px; color: var(--text-on-dark); }

/* Page */
.page-body { flex: 1; overflow-y: auto; background: var(--surface-warm); }
.page-wrap { max-width: 880px; margin: 0 auto; padding: 40px 32px; }
.page-heading { margin-bottom: 28px; }
.page-heading h2 { margin: 0; font-size: 24px; font-weight: 700; color: var(--text-hero); }
.page-subtitle { margin: 4px 0 0; font-size: 14px; color: var(--text-quiet); }

/* Session list */
.session-list { display: flex; flex-direction: column; gap: 6px; }

.session-row {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 16px;
  background: var(--surface);
  border: 1px solid var(--border-soft);
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: all 0.2s;
}

.session-row:hover {
  border-color: var(--border);
  box-shadow: var(--shadow-md);
  transform: translateY(-1px);
}

.session-indicator {
  width: 4px;
  height: 32px;
  border-radius: 2px;
  flex-shrink: 0;
  background: var(--border);
}

.ind-running { background: var(--accent); }
.ind-completed { background: var(--success); }
.ind-failed { background: var(--danger); }
.ind-cancelled { background: var(--text-whisper); }

.session-info { flex: 1; min-width: 0; }

.session-top { display: flex; align-items: center; gap: 10px; margin-bottom: 4px; }

.session-query {
  font-size: 14px; font-weight: 600; color: var(--text-hero);
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}

.status-badge {
  font-size: 11px; font-weight: 600; padding: 2px 10px; border-radius: 12px;
  flex-shrink: 0;
}

.badge-running { background: var(--accent-soft); color: var(--accent); }
.badge-completed { background: var(--success-bg); color: var(--success); }
.badge-failed { background: var(--danger-bg); color: var(--danger); }
.badge-cancelled { background: #f0f0f0; color: var(--text-quiet); }

.session-dates { font-size: 12px; color: var(--text-quiet); }

.session-right { display: flex; align-items: center; gap: 8px; flex-shrink: 0; }

.pill-btn {
  padding: 5px 16px; border-radius: 20px; font-size: 12px; font-weight: 600;
  font-family: inherit; border: none; cursor: pointer;
  background: var(--ink); color: #fff; transition: all 0.15s;
}
.pill-btn:hover { background: var(--ink-soft); }

.icon-btn {
  width: 28px; height: 28px; border-radius: 6px; border: none;
  background: transparent; cursor: pointer; font-size: 18px;
  color: var(--text-whisper); transition: all 0.15s;
  display: flex; align-items: center; justify-content: center;
}
.icon-btn.danger:hover { background: var(--danger-bg); color: var(--danger); }

.pagination-zone { display: flex; justify-content: center; margin-top: 28px; }

/* Empty */
.empty-zone { display: flex; flex-direction: column; align-items: center; padding: 100px 0; gap: 8px; }
.empty-glyph { font-size: 44px; color: var(--border); margin-bottom: 8px; }
.empty-title { font-size: 16px; color: var(--text-body); font-weight: 500; margin: 0; }
.empty-sub { font-size: 13px; color: var(--text-quiet); margin: 0; }
</style>
