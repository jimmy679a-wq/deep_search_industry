import { defineStore } from 'pinia'
import { ref } from 'vue'
import api from '../api'

interface User {
  id: number
  username: string
  email?: string
}

export const useAuthStore = defineStore('auth', () => {
  const user = ref<User | null>(null)
  const token = ref(localStorage.getItem('token') || '')
  const loading = ref(false)

  async function login(username: string, password: string) {
    loading.value = true
    try {
      const { data } = await api.post('/auth/login', { username, password })
      token.value = data.token
      localStorage.setItem('token', data.token)
      user.value = { id: data.userId, username: data.username }
      return data
    } finally {
      loading.value = false
    }
  }

  async function register(username: string, password: string, email?: string) {
    loading.value = true
    try {
      const { data } = await api.post('/auth/register', { username, password, email })
      return data
    } finally {
      loading.value = false
    }
  }

  async function fetchUser() {
    if (!token.value) return
    try {
      const { data } = await api.get('/auth/me')
      user.value = { id: data.userId, username: data.username }
    } catch {
      logout()
    }
  }

  function logout() {
    user.value = null
    token.value = ''
    localStorage.removeItem('token')
  }

  return { user, token, loading, login, register, fetchUser, logout }
})
