import { defineStore } from 'pinia'
import { ref } from 'vue'
import { postSse } from '../utils/sse'
import api from '../api'

export interface Message {
  id: string
  type: 'thought' | 'search_progress' | 'search_results' | 'chart' | 'review' | 'warning' | 'error' | 'phase' | 'outline' | 'complete'
  content: any
  timestamp: number
}

export interface SearchResult {
  id: string
  title: string
  source: string
  url: string
  snippet: string
  date: string
}

export interface ChartData {
  id: string
  title: string
  type: string
  echartsOption?: any
  base64?: string
  description: string
}

export const useResearchStore = defineStore('research', () => {
  const sessionId = ref('')
  const query = ref('')
  const phase = ref('')
  const iteration = ref(0)
  const messages = ref<Message[]>([])
  const searchResults = ref<SearchResult[]>([])
  const charts = ref<ChartData[]>([])
  const finalReport = ref('')
  const qualityScore = ref(0)
  const isRunning = ref(false)
  const error = ref('')
  let abortFn: (() => void) | null = null

  function startResearch(searchQuery: string, searchWeb = true, searchLocal = false, selectedKbId?: number | null) {
    reset()
    query.value = searchQuery
    isRunning.value = true
    error.value = ''

    abortFn = postSse('/api/research/start', {
      query: searchQuery,
      searchWeb,
      searchLocal,
      selectedKbId: selectedKbId || null
    }, {
      onEvent(event, data) {
        handleEvent(event, data)
      },
      onError(err) {
        error.value = err.message
        isRunning.value = false
      },
      onComplete() {
        isRunning.value = false
      }
    })
  }

  function resumeResearch(sid: string) {
    reset()
    sessionId.value = sid
    isRunning.value = true
    error.value = ''

    abortFn = postSse(`/api/research/resume/${sid}`, {}, {
      onEvent(event, data) {
        handleEvent(event, data)
      },
      onError(err) {
        error.value = err.message
        isRunning.value = false
      },
      onComplete() {
        isRunning.value = false
      }
    })
  }

  function handleEvent(event: string, data: any) {
    const msg: Message = {
      id: `msg_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
      type: event as Message['type'],
      content: data,
      timestamp: Date.now()
    }
    messages.value.push(msg)

    if (data?.sessionId) sessionId.value = data.sessionId

    switch (event) {
      case 'phase':
        phase.value = data.phase
        iteration.value = data.iteration || 0
        break
      case 'search_results':
        if (data.results) {
          searchResults.value.push(...data.results)
        }
        break
      case 'chart':
        if (data) {
          charts.value.push(data as ChartData)
        }
        break
      case 'complete':
        finalReport.value = data.report || ''
        qualityScore.value = data.qualityScore || 0
        if (data.charts) {
          charts.value = data.charts
        }
        isRunning.value = false
        break
      case 'error':
        error.value = data.message || '未知错误'
        break
    }
  }

  async function loadSession(sid: string) {
    reset()
    sessionId.value = sid
    isRunning.value = true
    error.value = ''
    try {
      const { data } = await api.get(`/research/load/${sid}`)
      query.value = data.query || ''
      finalReport.value = data.finalReport || ''
      qualityScore.value = data.qualityScore || 0
      if (data.charts) {
        charts.value = data.charts
      }
      if (data.references) {
        // references are not shown in UI currently but kept for future use
      }
    } catch (e: any) {
      error.value = e.response?.data?.message || '加载会话数据失败'
    } finally {
      isRunning.value = false
    }
  }

  function cancelResearch() {
    if (sessionId.value) {
      fetch(`/api/research/cancel/${sessionId.value}`, {
        method: 'POST',
        headers: {
          Authorization: `Bearer ${localStorage.getItem('token')}`
        }
      })
    }
    abortFn?.()
    isRunning.value = false
  }

  function reset() {
    sessionId.value = ''
    phase.value = ''
    iteration.value = 0
    messages.value = []
    searchResults.value = []
    charts.value = []
    finalReport.value = ''
    qualityScore.value = 0
    error.value = ''
    isRunning.value = false
    abortFn?.()
  }

  return {
    sessionId, query, phase, iteration, messages, searchResults, charts,
    finalReport, qualityScore, isRunning, error,
    startResearch, resumeResearch, loadSession, cancelResearch, reset
  }
})
