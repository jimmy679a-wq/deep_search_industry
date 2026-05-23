<template>
  <div class="login-container">
    <div class="login-card">
      <h1>拓业智询</h1>
      <p class="subtitle">AI深度研究助手 - 金融行业专版</p>

      <div class="tabs">
        <span :class="{ active: activeTab === 'login' }" @click="activeTab = 'login'">登录</span>
        <span :class="{ active: activeTab === 'register' }" @click="activeTab = 'register'">注册</span>
      </div>

      <div v-if="activeTab === 'login'" class="form">
        <input v-model="loginForm.username" placeholder="用户名" class="input" />
        <input v-model="loginForm.password" type="password" placeholder="密码" class="input" @keyup.enter="doLogin" />
        <button class="btn" @click="doLogin" :disabled="authStore.loading">
          {{ authStore.loading ? '登录中...' : '登录' }}
        </button>
      </div>

      <div v-else class="form">
        <input v-model="registerForm.username" placeholder="用户名" class="input" />
        <input v-model="registerForm.password" type="password" placeholder="密码" class="input" @keyup.enter="doRegister" />
        <button class="btn" @click="doRegister" :disabled="authStore.loading">
          {{ authStore.loading ? '注册中...' : '注册' }}
        </button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const authStore = useAuthStore()
const activeTab = ref('login')

const loginForm = reactive({ username: '', password: '' })
const registerForm = reactive({ username: '', password: '' })

async function doLogin() {
  console.log('>>> doLogin called, user:', loginForm.username)
  if (!loginForm.username || !loginForm.password) {
    alert('请输入用户名和密码')
    return
  }
  try {
    console.log('>>> calling authStore.login...')
    const res = await authStore.login(loginForm.username, loginForm.password)
    console.log('>>> login success:', res)
    console.log('>>> token:', localStorage.getItem('token'))
    console.log('>>> navigating to /')
    router.replace('/')
  } catch (e: any) {
    console.error('>>> login failed:', e)
    alert('登录失败: ' + (e?.response?.data?.error || e?.message || '未知错误'))
  }
}

async function doRegister() {
  if (!registerForm.username || !registerForm.password) {
    alert('请输入用户名和密码')
    return
  }
  try {
    await authStore.register(registerForm.username, registerForm.password)
    alert('注册成功，请登录')
    activeTab.value = 'login'
    loginForm.username = registerForm.username
  } catch (e: any) {
    alert('注册失败: ' + (e?.response?.data?.error || '未知错误'))
  }
}
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}
.login-card {
  width: 420px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 20px 60px rgba(0,0,0,0.3);
  padding: 40px;
}
.login-card h1 {
  text-align: center;
  margin-bottom: 4px;
  font-size: 28px;
  color: #1677ff;
}
.subtitle {
  text-align: center;
  color: #999;
  margin-bottom: 24px;
}
.tabs {
  display: flex;
  justify-content: center;
  gap: 24px;
  margin-bottom: 24px;
}
.tabs span {
  cursor: pointer;
  padding-bottom: 8px;
  font-size: 16px;
  color: #999;
  border-bottom: 2px solid transparent;
}
.tabs span.active {
  color: #1677ff;
  border-bottom-color: #1677ff;
}
.form {
  display: flex;
  flex-direction: column;
  gap: 16px;
}
.input {
  padding: 10px 12px;
  border: 1px solid #d9d9d9;
  border-radius: 6px;
  font-size: 16px;
  outline: none;
  transition: border-color 0.3s;
}
.input:focus {
  border-color: #1677ff;
}
.btn {
  padding: 10px;
  background: #1677ff;
  color: #fff;
  border: none;
  border-radius: 6px;
  font-size: 16px;
  cursor: pointer;
}
.btn:hover {
  background: #4096ff;
}
.btn:disabled {
  background: #d9d9d9;
  cursor: not-allowed;
}
</style>
