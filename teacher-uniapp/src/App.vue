<template>
  <!-- 未登录状态：展示登录页 -->
  <LoginView
    v-if="!isLoggedIn"
    @login-success="handleLoginSuccess"
  />

  <!-- 已登录状态：移动端发信协同中台 -->
  <div v-else class="app-container" :class="{ 'pc-full': isFullWidth }">
    <!-- 顶部 PC 辅助栏 (方便在电脑上切换大屏) -->
    <div class="pc-helper-bar">
      <div class="helper-left">
        <span>📱 智屏协同移动端发信助手</span>
      </div>
      <div class="helper-right">
        <button class="toggle-mode-btn" @click="isFullWidth = !isFullWidth">
          {{ isFullWidth ? '📱 恢复固定宽度(720px)' : '🖥️ 切换宽屏视图(960px)' }}
        </button>
      </div>
    </div>

    <!-- 手机视口主容器 -->
    <div class="mobile-wrapper">
      <!-- 移动端顶部标题栏 -->
      <header class="mobile-header">
        <div class="mobile-header-title">
          <span>{{ currentTitle }}</span>
          <span class="header-badge">{{ currentUser?.schoolName || '所属空间' }}</span>
        </div>
      </header>

      <!-- 页面内容主体 -->
      <main class="mobile-content">
        <SendView
          v-if="currentTab === 'send'"
          :currentUser="currentUser"
          @sent-success="currentTab = 'history'"
        />
        <HistoryView
          v-else-if="currentTab === 'history'"
          :currentUser="currentUser"
        />
        <PairView
          v-else-if="currentTab === 'pair'"
          :currentUser="currentUser"
          @paired-success="currentTab = 'send'"
        />
        <MyView
          v-else-if="currentTab === 'my'"
          :currentUser="currentUser"
          @logout="handleLogout"
        />
      </main>

      <!-- 底部常驻 TabBar -->
      <nav class="mobile-tabbar">
        <div
          class="tabbar-item touch-active"
          :class="{ active: currentTab === 'send' }"
          @click="currentTab = 'send'"
        >
          <span class="tabbar-icon">🚀</span>
          <span>发信台</span>
        </div>

        <div
          class="tabbar-item touch-active"
          :class="{ active: currentTab === 'history' }"
          @click="currentTab = 'history'"
        >
          <span class="tabbar-icon">📋</span>
          <span>投送流水</span>
        </div>

        <div
          class="tabbar-item touch-active"
          :class="{ active: currentTab === 'pair' }"
          @click="currentTab = 'pair'"
        >
          <span class="tabbar-icon">📱</span>
          <span>认领大屏</span>
        </div>

        <div
          class="tabbar-item touch-active"
          :class="{ active: currentTab === 'my' }"
          @click="currentTab = 'my'"
        >
          <span class="tabbar-icon">👤</span>
          <span>我的</span>
        </div>
      </nav>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import LoginView from './views/LoginView.vue'
import SendView from './views/SendView.vue'
import HistoryView from './views/HistoryView.vue'
import PairView from './views/PairView.vue'
import MyView from './views/MyView.vue'
import { api } from './api'

const isLoggedIn = ref(false)
const currentUser = ref<any>(null)
const currentTab = ref('send')
const isFullWidth = ref(false)

const currentTitle = computed(() => {
  switch (currentTab.value) {
    case 'send':
      return '🚀 智屏协同发信台'
    case 'history':
      return '📋 投送流水与大屏回执'
    case 'pair':
      return '📱 6位配对码认领大屏'
    case 'my':
      return '👤 个人中心'
    default:
      return '教师发信协同台'
  }
})

const checkLocalLogin = async () => {
  const token = localStorage.getItem('teacher_token')
  const userJson = localStorage.getItem('teacher_user')
  if (token && userJson) {
    try {
      currentUser.value = JSON.parse(userJson)
      // 主动向服务端强校验当前会话与用户的存续状态
      const validUser: any = await api.getCurrentUser()
      if (validUser) {
        currentUser.value = { ...currentUser.value, ...validUser }
        localStorage.setItem('teacher_user', JSON.stringify(currentUser.value))
      }
      isLoggedIn.value = true
    } catch (e) {
      handleLogout()
    }
  }
}

const handleLoginSuccess = (user: any) => {
  currentUser.value = user
  isLoggedIn.value = true
  currentTab.value = 'send'
}

const handleLogout = () => {
  localStorage.removeItem('teacher_token')
  localStorage.removeItem('teacher_user')
  currentUser.value = null
  isLoggedIn.value = false
}

onMounted(() => {
  checkLocalLogin()
  window.addEventListener('teacher_logout', handleLogout)
})
</script>

<style scoped>
.app-container {
  min-height: 100vh;
  background-color: #0b1329;
  display: flex;
  flex-direction: column;
}

.pc-helper-bar {
  background: #0f172a;
  border-bottom: 1px solid #1e293b;
  padding: 6px 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #94a3b8;
  font-size: 12px;
}

.toggle-mode-btn {
  background: #1e293b;
  border: 1px solid #334155;
  color: #cbd5e1;
  font-size: 11px;
  padding: 3px 8px;
  border-radius: 6px;
  cursor: pointer;
}

.toggle-mode-btn:hover {
  background: #334155;
  color: #ffffff;
}

.header-badge {
  font-size: 11px;
  background: rgba(255, 255, 255, 0.2);
  padding: 2px 8px;
  border-radius: 12px;
  font-weight: 500;
}

/* 移动端手机隐藏 PC 辅助栏 */
@media (max-width: 767px) {
  .pc-helper-bar {
    display: none !important;
  }
}

/* 切换大屏备课宽屏模式 (PC 端由 720px 扩展到 960px) */
@media (min-width: 768px) {
  .app-container.pc-full .mobile-wrapper {
    max-width: 960px;
  }
  .app-container.pc-full .mobile-tabbar {
    max-width: 960px;
  }
}
</style>
