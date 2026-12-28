<template>
  <div class="login-wrapper">
    <div class="login-box">
      <div class="login-header">
        <span class="logo-icon">🏫</span>
        <h2 class="title">智慧校园大屏协同通知系统</h2>
        <p class="subtitle">CampusNotice SaaS 企业级中后台管理平台</p>
      </div>

      <el-form :model="loginForm" class="login-form" @keyup.enter="handleLogin">
        <el-form-item>
          <el-select
            v-model="loginForm.schoolId"
            placeholder="请选择所属学校 / 平台总台"
            size="large"
            style="width: 100%"
            clearable
            filterable
          >
            <el-option :value="0" label="👑 平台运营总台 (超级管理员)" />
            <el-option
              v-for="s in schoolList"
              :key="s.id"
              :label="s.schoolName"
              :value="s.id"
            />
          </el-select>
        </el-form-item>

        <el-form-item>
          <el-input
            v-model="loginForm.username"
            placeholder="请输入管理员或教师账号"
            size="large"
            :prefix-icon="User"
          />
        </el-form-item>

        <el-form-item>
          <el-input
            v-model="loginForm.password"
            type="password"
            placeholder="请输入登录密码"
            size="large"
            show-password
            :prefix-icon="Lock"
          />
        </el-form-item>

        <el-button
          type="primary"
          size="large"
          class="login-btn"
          :loading="loading"
          @click="handleLogin"
        >
          立即登录控制台
        </el-button>
      </el-form>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { User, Lock } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { api } from '../api'

const emit = defineEmits(['login-success'])

const loading = ref(false)
const schoolList = ref<Array<{ id: number; schoolName: string; schoolCode: string }>>([])
const loginForm = ref<{
  schoolId: number | null
  username: string
  password: string
}>({
  schoolId: null,
  username: '',
  password: ''
})

onMounted(async () => {
  try {
    const list: any = await api.getPublicSchools()
    schoolList.value = list || []
  } catch (e) {
    console.error('加载学校列表失败:', e)
  }
})

const handleLogin = async () => {
  if (!loginForm.value.username || !loginForm.value.password) {
    ElMessage.warning('请输入账号与密码')
    return
  }

  loading.value = true
  try {
    const res: any = await api.login({
      schoolId: loginForm.value.schoolId,
      username: loginForm.value.username,
      password: loginForm.value.password
    })
    localStorage.setItem('campus_token', res.token)
    localStorage.setItem('campus_user', JSON.stringify(res))
    ElMessage.success(`欢迎进入，${res.realName}！`)
    emit('login-success', res)
  } catch (e: any) {
    ElMessage.error(e.message || '登录失败，请检查账号密码')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-wrapper {
  min-height: 100vh;
  display: flex;
  justify-content: center;
  align-items: center;
  background: linear-gradient(135deg, #0f172a 0%, #1e293b 50%, #0f766e 100%);
  padding: 20px;
}

.login-box {
  width: 100%;
  max-width: 440px;
  background: #ffffff;
  border-radius: 16px;
  padding: 40px 32px;
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.25);
}

.login-header {
  text-align: center;
  margin-bottom: 30px;
}

.logo-icon {
  font-size: 42px;
  display: inline-block;
  margin-bottom: 8px;
}

.title {
  font-size: 20px;
  font-weight: 800;
  color: #0f172a;
  margin-bottom: 6px;
}

.subtitle {
  font-size: 13px;
  color: #64748b;
}

.login-form {
  margin-bottom: 24px;
}

.login-btn {
  width: 100%;
  margin-top: 10px;
  font-weight: 700;
  border-radius: 8px;
  background-color: #10b981;
  border-color: #10b981;
}

.login-btn:hover {
  background-color: #059669;
  border-color: #059669;
}
</style>
