<!--
  管理后台登录页
  通过密钥验证进入后台管理
-->
<template>
  <div class="login-page">
    <div class="login-card">
      <div class="login-header">
        <h2 class="gradient-text">灵山圣境</h2>
        <p>智慧景区管理后台</p>
      </div>
      <div class="login-form">
        <el-input
          v-model="secretKey"
          type="password"
          placeholder="请输入管理密钥"
          show-password
          size="large"
          @keyup.enter="doLogin"
        >
          <template #prefix><el-icon><Lock /></el-icon></template>
        </el-input>
        <el-button
          type="warning"
          size="large"
          :loading="loading"
          @click="doLogin"
          block
        >
          登录管理后台
        </el-button>
      </div>
      <div class="login-error" v-if="errorMsg">{{ errorMsg }}</div>
      <div class="login-footer">
        <el-button text @click="$router.push('/')">返回官网</el-button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/api'

const router = useRouter()
const secretKey = ref('')
const loading = ref(false)
const errorMsg = ref('')

async function doLogin() {
  const key = secretKey.value.trim()
  if (!key) { errorMsg.value = '请输入密钥'; return }

  loading.value = true
  errorMsg.value = ''
  try {
    const res = await api.post('/admin/auth/login', { secretKey: key })
    if (res.success) {
      localStorage.setItem('admin_token', res.token)
      ElMessage.success('登录成功')
      router.replace('/admin/dashboard')
    } else {
      errorMsg.value = res.message || '密钥错误'
    }
  } catch {
    errorMsg.value = '登录失败，请稍后重试'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, #1a1510 0%, #2c2416 50%, #1f1a13 100%);
}
.login-card {
  width: 420px; padding: 48px 40px;
  background: rgba(255,255,255,0.04);
  border: 1px solid rgba(200,164,92,0.2);
  border-radius: 16px;
  backdrop-filter: blur(12px);
}
.login-header { text-align: center; margin-bottom: 36px; }
.login-header h2 { font-size: 28px; margin-bottom: 8px; }
.login-header p { color: var(--text-light); font-size: 14px; }
.login-form { display: flex; flex-direction: column; gap: 16px; }
.login-error { color: #f56c6c; text-align: center; font-size: 13px; margin-top: 12px; }
.login-footer { text-align: center; margin-top: 24px; }
</style>
