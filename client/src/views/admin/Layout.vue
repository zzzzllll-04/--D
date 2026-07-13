<!--
  管理后台布局 - 包含侧边导航栏和内容区域
-->
<template>
  <div class="admin-layout">
    <!-- 侧边导航栏 -->
    <el-aside class="admin-sidebar" width="220px">
      <div class="sidebar-header" @click="$router.push('/')">
        <h2 class="gradient-text">灵山圣境</h2>
        <span>智慧景区管理</span>
      </div>

      <el-menu
        :default-active="activeMenu"
        class="sidebar-menu"
        background-color="transparent"
        text-color="rgba(255,255,255,0.7)"
        active-text-color="#c8a45c"
        router
      >
        <el-menu-item index="/admin/dashboard">
          <el-icon><DataAnalysis /></el-icon>
          <span>数据大屏</span>
        </el-menu-item>
        <el-menu-item index="/admin/knowledge">
          <el-icon><Document /></el-icon>
          <span>知识库管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/avatar">
          <el-icon><User /></el-icon>
          <span>数字人管理</span>
        </el-menu-item>
        <el-menu-item index="/admin/report">
          <el-icon><Tickets /></el-icon>
          <span>分析报告</span>
        </el-menu-item>
      </el-menu>

      <div class="sidebar-footer">
        <el-button text class="footer-btn" @click="showPasswordDialog = true">
          <el-icon><Key /></el-icon> 修改密码
        </el-button>
        <el-button text class="footer-btn" @click="doLogout">
          <el-icon><SwitchButton /></el-icon> 退出登录
        </el-button>
        <el-button text class="home-link" @click="$router.push('/')">
          <el-icon><HomeFilled /></el-icon> 返回官网
        </el-button>
      </div>
    </el-aside>

    <!-- 内容区域 -->
    <el-main class="admin-main">
      <router-view />
    </el-main>

    <!-- 修改密码弹窗 -->
    <el-dialog v-model="showPasswordDialog" title="修改管理密码" width="400px">
      <el-input v-model="newPassword" type="password" placeholder="请输入新密码（至少6位）"
                show-password size="large" />
      <template #footer>
        <el-button @click="showPasswordDialog = false">取消</el-button>
        <el-button type="warning" @click="changePassword" :loading="changing">确认修改</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/api'

const route = useRoute()
const router = useRouter()
const activeMenu = computed(() => route.path)

const showPasswordDialog = ref(false)
const newPassword = ref('')
const changing = ref(false)

function doLogout() {
  localStorage.removeItem('admin_token')
  api.post('/admin/auth/logout').catch(() => {})
  ElMessage.success('已退出')
  router.replace('/admin/login')
}

async function changePassword() {
  const pwd = newPassword.value.trim()
  if (pwd.length < 6) { ElMessage.warning('密码至少6位'); return }
  changing.value = true
  try {
    const res = await api.post('/admin/auth/change-password', { newPassword: pwd })
    if (res.success) {
      ElMessage.success('密码修改成功')
      showPasswordDialog.value = false
      newPassword.value = ''
    } else {
      ElMessage.error(res.message)
    }
  } catch {
    ElMessage.error('修改失败')
  } finally {
    changing.value = false
  }
}
</script>

<style scoped>
.admin-layout { display: flex; min-height: 100vh; }
.admin-sidebar {
  background: linear-gradient(180deg, #1a1510 0%, #2c2416 100%);
  display: flex; flex-direction: column; padding: 0;
  position: fixed; top: 0; left: 0; bottom: 0; z-index: 100;
}
.sidebar-header {
  padding: 32px 24px 24px; text-align: center; cursor: pointer;
  border-bottom: 1px solid rgba(200,164,92,0.2);
}
.sidebar-header h2 { font-size: 22px; margin-bottom: 4px; }
.sidebar-header span { font-size: 12px; color: var(--text-light); }
.sidebar-menu { border-right: none; margin-top: 8px; }
.sidebar-menu .el-menu-item { margin: 4px 12px; border-radius: 8px; }
.sidebar-menu .el-menu-item:hover { background: rgba(200,164,92,0.1) !important; }
.sidebar-menu .el-menu-item.is-active { background: rgba(200,164,92,0.15) !important; }
.sidebar-footer { margin-top: auto; padding: 16px 24px; border-top: 1px solid rgba(200,164,92,0.1); display: flex; flex-direction: column; gap: 4px; }
.footer-btn { color: var(--text-light); justify-content: flex-start; }
.home-link { color: var(--text-light); justify-content: flex-start; }
.admin-main { margin-left: 220px; padding: 28px; min-height: 100vh; background: var(--bg-secondary); }
</style>
