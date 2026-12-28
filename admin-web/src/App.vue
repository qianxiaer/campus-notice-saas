<template>
  <!-- 未登录状态：展示登录页 -->
  <LoginView v-if="!isLoggedIn" @login-success="handleLoginSuccess" />

  <!-- 已登录状态：标准企业级中后台布局 -->
  <div v-else class="admin-layout">
    <!-- 左侧侧边栏导航 -->
    <aside class="sidebar">
      <div class="sidebar-logo">
        <span class="logo-emoji">🏫</span>
        <div class="logo-info">
          <div class="logo-title">智慧校园大屏协同</div>
          <div class="logo-badge">SaaS 企业版 v2.0</div>
        </div>
      </div>

      <div class="tenant-banner" :class="{ 'impersonate-tenant': isImpersonating }">
        <div class="tenant-label">{{ isImpersonating ? '当前代管学校' : '当前管理域' }}</div>
        <div class="tenant-name">{{ currentUser?.schoolName || '平台运营总台' }}</div>
      </div>

      <el-menu
        :default-active="activeMenu"
        class="sidebar-menu"
        background-color="#0f172a"
        text-color="#94a3b8"
        active-text-color="#10b981"
        @select="handleMenuSelect"
      >
        <el-menu-item v-for="m in navMenus" :key="m.path" :index="m.path">
          <el-icon>
            <component :is="getMenuIcon(m.icon)" />
          </el-icon>
          <span>{{ m.menuName }}</span>
        </el-menu-item>
      </el-menu>
    </aside>

    <!-- 右侧主体内容区域 -->
    <div class="main-wrapper">
      <!-- 顶部 Header -->
      <header class="app-header">
        <div class="header-left">
          <span class="breadcrumb-prefix">当前板块：</span>
          <span class="breadcrumb-active font-bold">{{ currentMenuName }}</span>
          <!-- 超管穿透代管醒目标识 -->
          <div v-if="isImpersonating" class="impersonate-badge-box ml-4">
            <el-tag type="danger" effect="dark" class="impersonate-tag">
              👑 超管穿透代管中：【{{ currentUser?.schoolName }}】
            </el-tag>
            <el-button type="warning" size="small" @click="handleExitImpersonate">
              ← 退出代管，返回平台总台
            </el-button>
          </div>
        </div>

        <div class="header-right">
          <!-- SaaS 授权到期日标签（校级用户可见） -->
          <el-tag
            v-if="currentUser?.role !== 'SUPER_ADMIN' && currentUser?.expireAt"
            :type="expireStatus.type"
            effect="dark"
            round
          >
            ⏳ SaaS授权至：{{ currentUser.expireAt.substring(0, 10) }}（{{ expireStatus.text }}）
          </el-tag>
          <el-tag type="success" effect="dark" round>
            学年：{{ currentUser?.currentAcademicYear || '2026-2027' }}
          </el-tag>
          <el-tag
            :type="currentUser?.role === 'SUPER_ADMIN' ? 'danger' : (currentUser?.role === 'TEACHER' ? 'success' : 'primary')"
            effect="plain"
          >
            {{ currentUser?.role === 'SUPER_ADMIN' ? '平台超管' : (currentUser?.role === 'TEACHER' ? '任课教师' : '校管理员') }}
          </el-tag>
          <div class="user-block">
            <span class="user-avatar">👨‍💼</span>
            <span class="user-name">{{ currentUser?.realName }}</span>
          </div>
          <el-button link type="primary" @click="openPasswordDialog">修改密码</el-button>
          <el-button link type="danger" @click="handleLogout">退出登录</el-button>
        </div>
      </header>

      <!-- 视图挂载区 -->
      <main class="page-content">
        <TenantView v-if="activeMenu === 'tenant'" />
        <DashboardView v-else-if="activeMenu === 'dashboard'" />
        <RoomView v-else-if="activeMenu === 'room'" />
        <TeacherView v-else-if="activeMenu === 'teacher'" />
        <AcademicView v-else-if="activeMenu === 'academic'" />
        <ArchiveView v-else-if="activeMenu === 'archive'" />
        <NoticeView v-else-if="activeMenu === 'notice'" />
        <PhraseView v-else-if="activeMenu === 'phrase'" />
        <DictView v-else-if="activeMenu === 'dict'" />
      </main>
    </div>

    <!-- 个人修改密码弹窗 -->
    <el-dialog v-model="pwdDialogVisible" title="修改个人登录密码" width="440px" destroy-on-close>
      <el-form ref="pwdFormRef" :model="pwdForm" :rules="pwdRules" label-width="100px" status-icon>
        <el-form-item label="原登录密码" prop="oldPassword">
          <el-input
            v-model="pwdForm.oldPassword"
            type="password"
            show-password
            placeholder="请输入当前原密码"
            autocomplete="off"
          />
        </el-form-item>
        <el-form-item label="新登录密码" prop="newPassword">
          <el-input
            v-model="pwdForm.newPassword"
            type="password"
            show-password
            placeholder="请输入新密码（至少6位）"
            autocomplete="off"
          />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input
            v-model="pwdForm.confirmPassword"
            type="password"
            show-password
            placeholder="请再次输入新密码"
            autocomplete="off"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pwdDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="pwdSubmitting" @click="handleConfirmChangePwd">
          确认修改
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { ElMessage } from 'element-plus'
import type { FormInstance } from 'element-plus'
import {
  Monitor,
  OfficeBuilding,
  User,
  Histogram,
  Bell,
  School,
  Management,
  FolderChecked,
  ChatDotRound
} from '@element-plus/icons-vue'
import LoginView from './views/LoginView.vue'
import DashboardView from './views/DashboardView.vue'
import AcademicView from './views/AcademicView.vue'
import ArchiveView from './views/archive/ArchiveView.vue'
import NoticeView from './views/NoticeView.vue'
import PhraseView from './views/phrase/PhraseView.vue'
import TeacherView from './views/system/TeacherView.vue'
import RoomView from './views/classroom/RoomView.vue'
import DictView from './views/system/DictView.vue'
import TenantView from './views/tenant/TenantView.vue'
import { api } from './api'

const isLoggedIn = ref(false)
const currentUser = ref<any>(null)
const activeMenu = ref('dashboard')
const navMenus = ref<any[]>([])
const isImpersonating = ref(false)

// SaaS 授权截止日状态标签
const expireStatus = computed(() => {
  if (!currentUser.value?.expireAt) return { type: 'info', text: '永久' }
  const expireDate = new Date(currentUser.value.expireAt)
  const now = new Date()
  const diffDays = Math.ceil((expireDate.getTime() - now.getTime()) / (1000 * 3600 * 24))
  if (diffDays < 0) {
    return { type: 'danger', text: '已到期' }
  } else if (diffDays <= 30) {
    return { type: 'warning', text: `仅剩${diffDays}天` }
  } else {
    return { type: 'success', text: `剩余${diffDays}天` }
  }
})

// 修改密码弹窗相关
const pwdDialogVisible = ref(false)
const pwdSubmitting = ref(false)
const pwdFormRef = ref<FormInstance>()
const pwdForm = ref({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const validateConfirmPwd = (_rule: any, value: string, callback: any) => {
  if (!value) {
    callback(new Error('请再次输入新密码'))
  } else if (value !== pwdForm.value.newPassword) {
    callback(new Error('两次输入的新密码不一致'))
  } else {
    callback()
  }
}

const pwdRules = {
  oldPassword: [{ required: true, message: '请输入原登录密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新登录密码', trigger: 'blur' },
    { min: 6, message: '新密码长度至少为6位', trigger: 'blur' }
  ],
  confirmPassword: [{ required: true, validator: validateConfirmPwd, trigger: 'blur' }]
}

const openPasswordDialog = () => {
  pwdForm.value = {
    oldPassword: '',
    newPassword: '',
    confirmPassword: ''
  }
  pwdDialogVisible.value = true
}

const handleConfirmChangePwd = async () => {
  if (!pwdFormRef.value) return
  await pwdFormRef.value.validate(async (valid) => {
    if (!valid) return
    pwdSubmitting.value = true
    try {
      await api.changePassword({
        oldPassword: pwdForm.value.oldPassword,
        newPassword: pwdForm.value.newPassword
      })
      ElMessage.success('登录密码修改成功！请使用新密码重新登录')
      pwdDialogVisible.value = false
      handleLogout()
    } catch (e: any) {
      ElMessage.error(e?.message || '修改密码失败，请核对原密码')
    } finally {
      pwdSubmitting.value = false
    }
  })
}

const currentMenuName = computed(() => {
  const item = navMenus.value.find((m) => m.path === activeMenu.value)
  return item ? item.menuName : '管理控制台'
})

const getMenuIcon = (iconName: string) => {
  const map: Record<string, any> = {
    Monitor,
    OfficeBuilding,
    User,
    Histogram,
    Bell,
    School,
    Management,
    FolderChecked,
    ChatDotRound
  }
  return map[iconName] || Monitor
}

const checkLogin = async () => {
  const token = localStorage.getItem('campus_token')
  const userJson = localStorage.getItem('campus_user')
  if (token && userJson) {
    try {
      currentUser.value = JSON.parse(userJson)
      // 若存在 super token，说明处于穿透代管中
      if (localStorage.getItem('campus_super_token')) {
        isImpersonating.value = true
      }
      // 主动向服务端强校验当前会话与用户的存续状态
      const validUser: any = await api.getCurrentUser()
      if (validUser) {
        currentUser.value = { ...currentUser.value, ...validUser }
        localStorage.setItem('campus_user', JSON.stringify(currentUser.value))
      }
      isLoggedIn.value = true
      fetchNavMenus()
      // 若当前属于学校租户，自动校准最新学年与 SaaS 授权截止日
      if (currentUser.value?.schoolId) {
        try {
          const schools: any = await api.getPublicSchools()
          const matched = schools?.find((s: any) => s.id === currentUser.value.schoolId)
          if (matched) {
            if (matched.currentAcademicYear) {
              currentUser.value.currentAcademicYear = matched.currentAcademicYear
            }
            if (matched.expireAt) {
              currentUser.value.expireAt = matched.expireAt
            }
            localStorage.setItem('campus_user', JSON.stringify(currentUser.value))
          }
        } catch {
          // 容错处理
        }
      }
    } catch {
      handleLogout()
    }
  } else {
    isLoggedIn.value = false
  }
}

const handleLoginSuccess = (user: any) => {
  currentUser.value = user
  isLoggedIn.value = true
  isImpersonating.value = false
  fetchNavMenus()
}

const fetchNavMenus = async () => {
  try {
    const res: any = await api.getNavMenus()
    navMenus.value = res || []
    if (navMenus.value.length > 0) {
      activeMenu.value = navMenus.value[0].path
    }
  } catch (e) {
    console.error(e)
  }
}

const handleMenuSelect = (path: string) => {
  activeMenu.value = path
}

// 穿透代管指定学校
const handleSwitchImpersonate = (e: any) => {
  const impersonateData = e.detail
  if (!impersonateData) return

  // 1. 若当前还没保存原超管会话，先备份
  if (!localStorage.getItem('campus_super_token')) {
    localStorage.setItem('campus_super_token', localStorage.getItem('campus_token') || '')
    localStorage.setItem('campus_super_user', localStorage.getItem('campus_user') || '')
  }

  // 2. 覆盖为代管会话
  localStorage.setItem('campus_token', impersonateData.token)
  localStorage.setItem('campus_user', JSON.stringify(impersonateData))
  currentUser.value = impersonateData
  isImpersonating.value = true

  // 3. 动态加载校级管理员菜单
  navMenus.value = impersonateData.menus || []
  if (navMenus.value.length > 0) {
    activeMenu.value = navMenus.value[0].path
  }
}

// 退出穿透代管，恢复超管总台
const handleExitImpersonate = () => {
  const superToken = localStorage.getItem('campus_super_token')
  const superUserJson = localStorage.getItem('campus_super_user')

  if (superToken && superUserJson) {
    localStorage.setItem('campus_token', superToken)
    localStorage.setItem('campus_user', superUserJson)
    localStorage.removeItem('campus_super_token')
    localStorage.removeItem('campus_super_user')
    currentUser.value = JSON.parse(superUserJson)
    isImpersonating.value = false
    ElMessage.success('已安全退出代管，返回平台超管运营总台！')
    fetchNavMenus()
    activeMenu.value = 'tenant'
  } else {
    handleLogout()
  }
}

const handleLogout = () => {
  localStorage.removeItem('campus_token')
  localStorage.removeItem('campus_user')
  localStorage.removeItem('campus_super_token')
  localStorage.removeItem('campus_super_user')
  isLoggedIn.value = false
  currentUser.value = null
  isImpersonating.value = false
}

onMounted(() => {
  checkLogin()
  window.addEventListener('auth_logout', handleLogout)
  window.addEventListener('switch_impersonate', handleSwitchImpersonate)
  window.addEventListener('academic_year_changed', (e: any) => {
    if (currentUser.value && e.detail) {
      currentUser.value.currentAcademicYear = e.detail
    }
  })
})
</script>

<style scoped>
.admin-layout {
  min-height: 100vh;
  display: flex;
  background-color: #f8fafc;
}

/* 侧边栏 */
.sidebar {
  width: 250px;
  background-color: #0f172a;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  border-right: 1px solid #1e293b;
}

.sidebar-logo {
  height: 64px;
  display: flex;
  align-items: center;
  padding: 0 20px;
  gap: 12px;
  border-bottom: 1px solid #1e293b;
}

.logo-emoji {
  font-size: 26px;
}

.logo-title {
  font-size: 14px;
  font-weight: 800;
  color: #f8fafc;
}

.logo-badge {
  font-size: 11px;
  color: #10b981;
  font-family: monospace;
}

.tenant-banner {
  background: #1e293b;
  margin: 14px 16px;
  padding: 10px 14px;
  border-radius: 8px;
  border-left: 3px solid #10b981;
}

.tenant-label {
  font-size: 11px;
  color: #94a3b8;
}

.tenant-name {
  font-size: 13px;
  font-weight: 700;
  color: #f1f5f9;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.sidebar-menu {
  flex: 1;
  border-right: none;
}

/* 右侧主体 */
.main-wrapper {
  flex: 1;
  display: flex;
  flex-direction: column;
  overflow-x: hidden;
}

.app-header {
  height: 64px;
  background-color: #ffffff;
  border-bottom: 1px solid #e2e8f0;
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.breadcrumb-prefix {
  font-size: 13px;
  color: #94a3b8;
}

.breadcrumb-active {
  font-size: 15px;
  color: #0f172a;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.user-block {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 13px;
  color: #334155;
  font-weight: 600;
}

.page-content {
  flex: 1;
  padding: 24px;
  max-width: 1440px;
  margin: 0 auto;
  width: 100%;
}

.impersonate-badge-box {
  display: flex;
  align-items: center;
  gap: 10px;
  background: #fef2f2;
  border: 1px solid #fecaca;
  padding: 4px 10px;
  border-radius: 8px;
  margin-left: 12px;
}

.impersonate-tag {
  font-weight: 700;
  letter-spacing: 0.5px;
}

.impersonate-tenant {
  background: #450a0a !important;
  border-left-color: #ef4444 !important;
}
</style>
