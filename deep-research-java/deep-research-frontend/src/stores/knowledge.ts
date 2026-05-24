import { defineStore } from 'pinia'
import { ref } from 'vue'
import api from '../api'

export interface KnowledgeBase {
  id: number
  name: string
  description: string
  documentCount: number
  createdAt: string
}

export interface ChunkInfo {
  id: number
  docId: number
  kbId: number
  chunkIndex: number
  text: string
}

export interface Document {
  id: number
  kbId: number
  filename: string
  fileType: string
  fileSize: number
  chunkCount: number
  uploadedAt: string
}

export const useKnowledgeStore = defineStore('knowledge', () => {
  const knowledgeBases = ref<KnowledgeBase[]>([])
  const loading = ref(false)
  const documents = ref<Document[]>([])
  const docsLoading = ref(false)
  const chunks = ref<ChunkInfo[]>([])
  const chunksLoading = ref(false)

  async function fetchList() {
    loading.value = true
    try {
      const { data } = await api.get('/knowledge/list')
      knowledgeBases.value = data
    } finally {
      loading.value = false
    }
  }

  async function create(name: string, description: string) {
    const { data } = await api.post('/knowledge/create', { name, description })
    await fetchList()
    return data
  }

  async function upload(kbId: number, file: File) {
    const formData = new FormData()
    formData.append('file', file)
    formData.append('kbId', String(kbId))
    const { data } = await api.post('/knowledge/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' }
    })
    await fetchList()
    return data
  }

  async function remove(kbId: number) {
    await api.delete(`/knowledge/${kbId}`)
    await fetchList()
  }

  async function fetchChunks(kbId: number) {
    chunksLoading.value = true
    try {
      const { data } = await api.get(`/knowledge/${kbId}/chunks`, { params: { limit: 200 } })
      chunks.value = data.chunks || []
    } finally {
      chunksLoading.value = false
    }
  }

  async function fetchDocuments(kbId: number) {
    docsLoading.value = true
    try {
      const { data } = await api.get(`/knowledge/${kbId}/documents`)
      documents.value = data
    } finally {
      docsLoading.value = false
    }
  }

  async function removeDocument(docId: number, kbId: number) {
    await api.delete(`/knowledge/document/${docId}`)
    await fetchDocuments(kbId)
    await fetchList()
  }

  return {
    knowledgeBases, loading, documents, docsLoading, chunks, chunksLoading,
    fetchList, create, upload, remove, fetchChunks, fetchDocuments, removeDocument
  }
})
