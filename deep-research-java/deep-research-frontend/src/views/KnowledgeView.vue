<template>
  <a-layout class="knowledge-layout">
    <a-layout-header class="header">
      <div class="logo">
        <img src="/favicon.svg" class="logo-icon" />
        <span>拓业智询</span>
      </div>
      <a-menu mode="horizontal" :selectedKeys="['knowledge']" class="nav-menu">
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
        <h2>知识库管理</h2>
        <a-button type="primary" @click="showCreateModal = true">
          <template #icon><PlusOutlined /></template>
          新建知识库
        </a-button>
      </div>

      <a-spin :spinning="store.loading">
        <a-row :gutter="[16, 16]">
          <a-col :span="8" v-for="kb in store.knowledgeBases" :key="kb.id">
            <a-card hoverable class="kb-card">
              <template #title>{{ kb.name }}</template>
              <template #extra>
                <a-popconfirm title="确定删除此知识库？" @confirm="store.remove(kb.id)">
                  <a-button type="text" danger size="small">删除</a-button>
                </a-popconfirm>
              </template>
              <p class="kb-desc">{{ kb.description || '暂无描述' }}</p>
              <a-tag color="blue">{{ kb.documentCount || 0 }} 个文档</a-tag>
              <template #actions>
                <a-upload
                  :beforeUpload="(file: File) => handleUpload(kb.id, file)"
                  :showUploadList="false"
                  accept=".pdf,.docx,.txt,.md,.csv"
                >
                  <span><UploadOutlined /> 上传文档</span>
                </a-upload>
                <span @click="openChunks(kb.id, kb.name)"><SearchOutlined /> 查看切片</span>
              </template>
            </a-card>
          </a-col>
        </a-row>

        <div v-if="!store.loading && !store.knowledgeBases.length" class="empty-state">
          <a-empty description="暂无知识库" />
        </div>
      </a-spin>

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
              v-for="(chunk, i) in store.chunks"
              :key="chunk.id"
              :header="'#' + chunk.chunkIndex + '  (doc_id=' + chunk.docId + ', id=' + chunk.id + ')'"
            >
              <p class="chunk-text">{{ chunk.text }}</p>
            </a-collapse-panel>
          </a-collapse>
        </a-spin>
      </a-drawer>
    </a-layout-content>
  </a-layout>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { message } from 'ant-design-vue'
import {
  BulbOutlined, DatabaseOutlined, HistoryOutlined,
  PlusOutlined, UploadOutlined, SearchOutlined
} from '@ant-design/icons-vue'
import { useKnowledgeStore } from '../stores/knowledge'

const store = useKnowledgeStore()
const showCreateModal = ref(false)
const newKb = reactive({ name: '', description: '' })
const showChunksDrawer = ref(false)
const chunksKbName = ref('')

async function handleCreate() {
  if (!newKb.name.trim()) {
    message.warning('请输入名称')
    return
  }
  await store.create(newKb.name, newKb.description)
  message.success('创建成功')
  showCreateModal.value = false
  newKb.name = ''
  newKb.description = ''
}

async function handleUpload(kbId: number, file: File) {
  try {
    await store.upload(kbId, file)
    message.success('上传成功')
  } catch (e: any) {
    message.error('上传失败')
  }
  return false
}

function openChunks(kbId: number, kbName: string) {
  chunksKbName.value = kbName
  showChunksDrawer.value = true
  store.fetchChunks(kbId)
}

onMounted(() => store.fetchList())
</script>

<style scoped>
.knowledge-layout {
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
  padding: 32px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.page-header h2 {
  margin: 0;
  font-size: 22px;
  color: #262626;
}

.kb-card {
  border-radius: 10px;
  transition: box-shadow 0.2s, transform 0.2s;
}

.kb-card:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 16px rgba(0, 0, 0, 0.08);
}

.kb-desc {
  color: #595959;
  font-size: 14px;
  line-height: 1.6;
  min-height: 44px;
}

.empty-state {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 80px 0;
}

.chunk-text {
  white-space: pre-wrap;
  word-break: break-all;
  font-size: 13px;
  color: #595959;
  line-height: 1.8;
  margin: 0;
  max-height: 200px;
  overflow-y: auto;
}
</style>
