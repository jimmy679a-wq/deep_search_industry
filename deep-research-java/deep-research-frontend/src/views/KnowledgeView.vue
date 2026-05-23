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
        <a class="nav-item" @click="$router.push('/')">
          <RadarChartOutlined class="nav-icon" /><span>深度研究</span>
        </a>
        <a class="nav-item active" @click="$router.push('/knowledge')">
          <DatabaseOutlined class="nav-icon" /><span>知识库</span>
        </a>
        <a class="nav-item" @click="$router.push('/history')">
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
            <h2>知识库管理</h2>
            <p class="page-subtitle">上传文档，构建您的行业知识图谱</p>
          </div>
          <button class="btn-create" @click="showCreateModal = true">
            <PlusOutlined />
            新建知识库
          </button>
        </div>

        <a-spin :spinning="store.loading">
          <div v-if="!store.loading && !store.knowledgeBases.length" class="empty-zone">
            <DatabaseOutlined class="empty-glyph" />
            <p class="empty-title">暂无知识库</p>
            <p class="empty-sub">创建知识库并上传文档，AI 将自动切片并建立索引</p>
          </div>

          <div v-else class="kb-grid">
            <div
              v-for="kb in store.knowledgeBases"
              :key="kb.id"
              class="kb-card"
            >
              <div class="kb-card-header">
                <h3 class="kb-name">{{ kb.name }}</h3>
                <a-popconfirm title="确定删除此知识库？" @confirm="store.remove(kb.id)">
                  <button class="icon-btn danger" title="删除">&times;</button>
                </a-popconfirm>
              </div>
              <p class="kb-desc">{{ kb.description || '暂无描述' }}</p>
              <div class="kb-card-footer">
                <span class="doc-count">
                  <FileTextOutlined />
                  {{ kb.documentCount || 0 }} 个文档
                </span>
                <div class="kb-actions">
                  <a-upload
                    :beforeUpload="(file: File) => handleUpload(kb.id, file)"
                    :showUploadList="false"
                    accept=".pdf,.docx,.txt,.md,.csv"
                  >
                    <button class="pill-btn sm">
                      <UploadOutlined /> 上传
                    </button>
                  </a-upload>
                  <button class="pill-btn sm outline" @click="openChunks(kb.id, kb.name)">
                    <SearchOutlined /> 切片
                  </button>
                </div>
              </div>
            </div>
          </div>
        </a-spin>

        <!-- Create modal -->
        <a-modal v-model:open="showCreateModal" title="新建知识库" @ok="handleCreate">
          <a-form layout="vertical">
            <a-form-item label="名称" required>
              <a-input v-model:value="newKb.name" placeholder="请输入知识库名称" />
            </a-form-item>
            <a-form-item label="描述">
              <a-textarea v-model:value="newKb.description" placeholder="请输入描述" :rows="3" />
            </a-form-item>
          </a-form>
        </a-modal>

        <!-- Chunks drawer -->
        <a-drawer
          v-model:open="showChunksDrawer"
          :title="chunksKbName + ' — 切片详情'"
          width="640"
          placement="right"
        >
          <a-spin :spinning="store.chunksLoading">
            <a-empty v-if="!store.chunksLoading && !store.chunks.length" description="暂无切片数据" />
            <a-collapse v-else>
              <a-collapse-panel
                v-for="chunk in store.chunks"
                :key="chunk.id"
                :header="'#' + chunk.chunkIndex + '  (doc_id=' + chunk.docId + ', id=' + chunk.id + ')'"
              >
                <p class="chunk-text">{{ chunk.text }}</p>
              </a-collapse-panel>
            </a-collapse>
          </a-spin>
        </a-drawer>
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import {
  RadarChartOutlined, DatabaseOutlined, HistoryOutlined,
  PlusOutlined, UploadOutlined, SearchOutlined, FileTextOutlined
} from '@ant-design/icons-vue'
import { useKnowledgeStore } from '../stores/knowledge'
import { useAuthStore } from '../stores/auth'

const store = useKnowledgeStore()
const authStore = useAuthStore()
const showCreateModal = ref(false)
const newKb = reactive({ name: '', description: '' })
const showChunksDrawer = ref(false)
const chunksKbName = ref('')

async function handleCreate() {
  if (!newKb.name.trim()) { message.warning('请输入名称'); return }
  await store.create(newKb.name, newKb.description)
  message.success('创建成功')
  showCreateModal.value = false
  newKb.name = ''
  newKb.description = ''
}

async function handleUpload(kbId: number, file: File) {
  try { await store.upload(kbId, file); message.success('上传成功') }
  catch { message.error('上传失败') }
  return false
}

function openChunks(kbId: number, kbName: string) {
  chunksKbName.value = kbName
  showChunksDrawer.value = true
  store.fetchChunks(kbId)
}

onMounted(() => { store.fetchList(); authStore.fetchUser() })
</script>

<style scoped>
.app-shell { display: flex; height: 100vh; overflow: hidden; }

/* Sidebar — identical */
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
.page-wrap { max-width: 960px; margin: 0 auto; padding: 40px 32px; }
.page-heading { display: flex; justify-content: space-between; align-items: flex-start; margin-bottom: 28px; }
.page-heading h2 { margin: 0; font-size: 24px; font-weight: 700; color: var(--text-hero); }
.page-subtitle { margin: 4px 0 0; font-size: 14px; color: var(--text-quiet); }

.btn-create {
  display: inline-flex; align-items: center; gap: 6px;
  padding: 8px 20px; border-radius: 8px; font-size: 13px; font-weight: 600;
  font-family: inherit; border: none; cursor: pointer;
  background: var(--ink); color: #fff; transition: all 0.2s;
  box-shadow: 0 2px 8px rgba(13,17,23,0.15);
}
.btn-create:hover { background: var(--ink-soft); transform: translateY(-1px); }

/* KB grid */
.kb-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
  gap: 14px;
}

.kb-card {
  background: var(--surface);
  border: 1px solid var(--border-soft);
  border-radius: var(--radius-md);
  padding: 18px;
  transition: all 0.2s;
}

.kb-card:hover {
  border-color: var(--border);
  box-shadow: var(--shadow-md);
  transform: translateY(-2px);
}

.kb-card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.kb-name {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--text-hero);
}

.icon-btn {
  width: 28px; height: 28px; border-radius: 6px; border: none;
  background: transparent; cursor: pointer; font-size: 18px;
  color: var(--text-whisper); transition: all 0.15s;
  display: inline-flex; align-items: center; justify-content: center;
}
.icon-btn.danger:hover { background: var(--danger-bg); color: var(--danger); }

.kb-desc {
  font-size: 13px;
  color: var(--text-quiet);
  line-height: 1.6;
  margin: 0 0 14px;
  min-height: 42px;
}

.kb-card-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: 12px;
  border-top: 1px solid var(--border-soft);
}

.doc-count {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 13px;
  color: var(--text-quiet);
}

.kb-actions { display: flex; gap: 8px; }

.pill-btn {
  display: inline-flex; align-items: center; gap: 4px;
  padding: 5px 14px; border-radius: 20px; font-size: 12px; font-weight: 600;
  font-family: inherit; border: none; cursor: pointer;
  background: var(--ink); color: #fff; transition: all 0.15s;
}
.pill-btn:hover { background: var(--ink-soft); }
.pill-btn.sm { padding: 4px 12px; font-size: 11px; }
.pill-btn.outline { background: transparent; color: var(--text-body); border: 1px solid var(--border); }
.pill-btn.outline:hover { border-color: var(--ink); color: var(--ink); }

/* Empty */
.empty-zone { display: flex; flex-direction: column; align-items: center; padding: 100px 0; gap: 8px; }
.empty-glyph { font-size: 44px; color: var(--border); margin-bottom: 8px; }
.empty-title { font-size: 16px; color: var(--text-body); font-weight: 500; margin: 0; }
.empty-sub { font-size: 13px; color: var(--text-quiet); margin: 0; }

.chunk-text { white-space: pre-wrap; word-break: break-all; font-size: 13px; color: var(--text-body); line-height: 1.8; margin: 0; max-height: 200px; overflow-y: auto; }
</style>
