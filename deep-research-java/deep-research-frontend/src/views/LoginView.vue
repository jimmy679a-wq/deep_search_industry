<template>
  <div class="login-scene">
    <div class="login-backdrop"></div>

    <div class="login-card">
      <div class="login-brand">
        <div class="brand-mark-lg">拓</div>
        <h1>拓业智询</h1>
        <p class="brand-tagline">AI 深度研究助手 · 金融行业专版</p>
      </div>

      <div class="login-tabs">
        <button
          class="login-tab"
          :class="{ active: activeTab === 'login' }"
          @click="activeTab = 'login'"
        >登录</button>
        <button
          class="login-tab"
          :class="{ active: activeTab === 'register' }"
          @click="activeTab = 'register'"
        >注册</button>
      </div>

      <div class="login-body">
        <div v-if="activeTab === 'login'" class="form-stack">
          <div class="field">
            <label>用户名</label>
            <input
              v-model="loginForm.username"
              type="text"
              placeholder="请输入用户名"
              @pressEnter="doLogin"
            />
          </div>
          <div class="field">
            <label>密码</label>
            <input
              v-model="loginForm.password"
              type="password"
              placeholder="请输入密码"
              @keydown.enter="doLogin"
            />
          </div>
          <button class="btn-primary" :loading="authStore.loading" @click="doLogin">
            登录
          </button>
        </div>

        <div v-else class="form-stack">
          <div class="field">
            <label>用户名</label>
            <input
              v-model="registerForm.username"
              type="text"
              placeholder="请输入用户名"
            />
          </div>
          <div class="field">
            <label>密码</label>
            <input
              v-model="registerForm.password"
              type="password"
              placeholder="请输入密码"
              @keydown.enter="doRegister"
            />
          </div>
          <button class="btn-primary" :loading="authStore.loading" @click="doRegister">
            注册
          </button>
        </div>
      </div>

      <div class="login-footer">
        多智能体协作 · 假设驱动研究 · 对抗式审核
      </div>
    </div>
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
  if (!loginForm.username || !loginForm.password) {
    message.warning('请输入用户名和密码')
    return
  }
  try {
    await authStore.login(loginForm.username, loginForm.password)
    message.success('登录成功')
    router.replace('/')
  } catch (e: any) {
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
.login-scene {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  background: var(--ink);
  position: relative;
  overflow: hidden;
}

.login-backdrop {
  position: absolute;
  inset: 0;
  background:
    radial-gradient(ellipse at 20% 50%, rgba(229, 148, 58, 0.08) 0%, transparent 50%),
    radial-gradient(ellipse at 80% 20%, rgba(31, 111, 235, 0.05) 0%, transparent 40%),
    radial-gradient(ellipse at 60% 80%, rgba(229, 148, 58, 0.04) 0%, transparent 40%);
}

.login-card {
  width: 380px;
  background: var(--surface);
  border-radius: var(--radius-xl);
  padding: 40px 36px 32px;
  box-shadow: 0 24px 80px rgba(0, 0, 0, 0.3);
  position: relative;
  z-index: 1;
}

.login-brand {
  text-align: center;
  margin-bottom: 32px;
}

.brand-mark-lg {
  width: 52px;
  height: 52px;
  background: var(--ink);
  color: var(--accent);
  border-radius: 14px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-family: 'Noto Serif SC', serif;
  font-size: 26px;
  font-weight: 700;
  margin-bottom: 14px;
  box-shadow: 0 4px 16px rgba(13, 17, 23, 0.15);
}

.login-brand h1 {
  font-size: 24px;
  font-weight: 700;
  color: var(--text-hero);
  margin: 0 0 6px;
  letter-spacing: 0.5px;
}

.brand-tagline {
  font-size: 13px;
  color: var(--text-quiet);
  margin: 0;
}

.login-tabs {
  display: flex;
  gap: 0;
  border-bottom: 1px solid var(--border);
  margin-bottom: 24px;
}

.login-tab {
  flex: 1;
  padding: 10px 0;
  font-size: 14px;
  font-weight: 500;
  color: var(--text-quiet);
  background: none;
  border: none;
  border-bottom: 2px solid transparent;
  cursor: pointer;
  font-family: inherit;
  transition: all 0.15s;
}

.login-tab:hover { color: var(--text-body); }

.login-tab.active {
  color: var(--text-hero);
  font-weight: 600;
  border-bottom-color: var(--ink);
}

.form-stack {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.field {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.field label {
  font-size: 13px;
  font-weight: 600;
  color: var(--text-body);
}

.field input {
  padding: 10px 14px;
  border: 1.5px solid var(--border);
  border-radius: var(--radius-sm);
  font-size: 14px;
  font-family: inherit;
  color: var(--text-hero);
  transition: border-color 0.2s, box-shadow 0.2s;
  background: var(--surface-warm);
}

.field input::placeholder { color: var(--text-whisper); }

.field input:focus {
  outline: none;
  border-color: var(--ink);
  box-shadow: 0 0 0 3px var(--accent-glow);
  background: var(--surface);
}

.btn-primary {
  padding: 11px;
  border-radius: var(--radius-sm);
  font-size: 14px;
  font-weight: 600;
  font-family: inherit;
  border: none;
  cursor: pointer;
  background: var(--ink);
  color: #fff;
  transition: all 0.2s;
  margin-top: 4px;
  box-shadow: 0 2px 8px rgba(13, 17, 23, 0.2);
}

.btn-primary:hover {
  background: var(--ink-soft);
  transform: translateY(-1px);
  box-shadow: 0 4px 16px rgba(13, 17, 23, 0.25);
}

.login-footer {
  text-align: center;
  margin-top: 28px;
  font-size: 12px;
  color: var(--text-whisper);
  letter-spacing: 0.3px;
}
</style>
