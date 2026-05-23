/**
 * POST SSE client using fetch + ReadableStream
 * EventSource only supports GET, so we need this for POST endpoints
 */

export interface SseCallbacks {
  onEvent?: (event: string, data: any) => void
  onError?: (error: Error) => void
  onComplete?: () => void
}

export function postSse(url: string, body: any, callbacks: SseCallbacks): () => void {
  const controller = new AbortController()

  const doFetch = async () => {
    try {
      const token = localStorage.getItem('token')
      const response = await fetch(url, {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
          ...(token ? { Authorization: `Bearer ${token}` } : {})
        },
        body: JSON.stringify(body),
        signal: controller.signal
      })

      if (!response.ok) {
        throw new Error(`HTTP ${response.status}: ${response.statusText}`)
      }

      const reader = response.body?.getReader()
      if (!reader) {
        throw new Error('No response body')
      }

      const decoder = new TextDecoder()
      let buffer = ''

      while (true) {
        const { done, value } = await reader.read()
        if (done) {
          callbacks.onComplete?.()
          break
        }

        buffer += decoder.decode(value, { stream: true })
        const lines = buffer.split('\n')
        buffer = lines.pop() || ''

        let currentEvent = ''
        for (const line of lines) {
          if (line.startsWith('event:')) {
            currentEvent = line.slice(6).trim()
          } else if (line.startsWith('data:')) {
            const dataStr = line.slice(5).trim()
            if (dataStr) {
              try {
                const data = JSON.parse(dataStr)
                callbacks.onEvent?.(currentEvent || data.event, data.data ?? data)
              } catch {
                callbacks.onEvent?.(currentEvent || 'message', dataStr)
              }
            }
            currentEvent = ''
          }
        }
      }
    } catch (err: any) {
      if (err.name !== 'AbortError') {
        callbacks.onError?.(err)
      }
    }
  }

  doFetch()

  return () => controller.abort()
}
