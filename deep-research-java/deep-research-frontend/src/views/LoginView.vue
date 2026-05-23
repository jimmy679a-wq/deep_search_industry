<template>
  <div class="login-container">
    <a-card class="login-card">
      <h1>拓业智询</h1>
      <p class="subtitle">AI深度研究助手 - 金融行业专版</p>

      <a-tabs v-model:activeKey="activeTab">
        <a-tab-pane key="login" tab="登录">
          <a-space direction="vertical" style="width: 100%">
            <a-input v-model:value="loginForm.username" placeholder="用户名" size="large" />
            <a-input-password v-model:value="loginForm.password" placeholder="密码" size="large" @pressEnter="doLogin" />
            <a-button type="primary" block size="large" :loading="authStore.loading" @click="doLogin">
              登录
            </a-button>
          </a-space>
        </a-tab-pane>

        <a-tab-pane key="register" tab="注册">
          <a-space direction="vertical" style="width: 100%">
            <a-input v-model:value="registerForm.username" placeholder="用户名" size="large" />
            <a-input-password v-model:value="registerForm.password" placeholder="密码" size="large" @pressEnter="doRegister" />
            <a-button type="primary" block size="large" :loading="authStore.loading" @click="doRegister">
              注册
            </a-button>
          </a-space>
        </a-tab-pane>
      </a-tabs>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { message } from 'ant-design-vue'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const authStore = useAuthStore()
const activeTab = ref('login')

const loginForm = reactive({ username: '', password: '' })
const registerForm = reactive({ username: '', password: '' })

async function doLogin() {
  console.log('[LOGIN] clicked', loginForm.username)
  if (!loginForm.username || !loginForm.password) {
    message.warning('请输入用户名和密码')
    return
  }
  try {
    await authStore.login(loginForm.username, loginForm.password)
    console.log('[LOGIN] success, navigating...')
    message.success('登录成功')
    router.replace('/')
  } catch (e: any) {
    console.error('[LOGIN] failed', e)
    message.error(e?.response?.data?.error || '登录失败')
  }
}

async function doRegister() {
  if (!registerForm.username || !registerForm.password) {
    message.warning('请输入用户名和密码')
    return
  }
  try {
    await authStore.register(registerForm.username, registerForm.password)
    message.success('注册成功，请登录')
    activeTab.value = 'login'
    loginForm.username = registerForm.username
  } catch (e: any) {
    message.error(e?.response?.data?.error || '注册失败')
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
  border-radius: 12px;
  box-shadow: 0 20px 60px rgba(0,0,0,0.3);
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
</style>
