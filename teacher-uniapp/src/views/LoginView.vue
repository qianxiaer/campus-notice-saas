<template>
  <div class="login-page">
    <div class="login-header">
      <div class="app-icon">📢</div>
      <h1 class="app-title">智屏协同 · 移动发信台</h1>
      <p class="app-subtitle">移动端直达多屏协同中枢</p>
    </div>

    <div class="login-card">
      <div class="form-title">协同账号登录</div>

      <!-- 账号密码表单 -->
      <div class="form-group">
        <label class="form-label">所属空间 / 机构</label>
        <select
          v-model="form.schoolId"
          class="form-input form-select"
        >
          <option :value="null">-- 请选择所属空间 / 机构 --</option>
          <option
            v-for="s in schoolList"
            :key="s.id"
            :value="s.id"
          >
            {{ s.schoolName }}
          </option>
        </select>
      </div>

      <div class="form-group">
        <label class="form-label">登录账号 / 手机号</label>
        <input
          v-model="form.username"
          type="text"
          class="form-input"
          placeholder="请输入账号或手机号"
        />
      </div>

      <div class="form-group">
        <label class="form-label">登录密码</label>
        <input
          v-model="form.password"
          type="password"
          class="form-input"
          placeholder="请输入密码"
        />
      </div>

      <button
        class="login-btn touch-active"
        :disabled="loading"
        @click="handleLogin"
      >
        {{ loading ? '正在安全登录...' : '登 录 发 信 台' }}
      </button>

      <!-- 申请免费体验入口 -->
      <div class="trial-entry-box">
        <div class="divider">
          <span>或</span>
        </div>
        <button
          type="button"
          class="trial-btn touch-active"
          @click="openRegisterModal"
        >
          🎁 没有账号？申请个人免费使用
        </button>
      </div>
    </div>

    <!-- 申请个人免费使用弹窗 -->
    <div v-if="showRegisterModal" class="modal-overlay" @click.self="showRegisterModal = false">
      <div class="modal-card">
        <div class="modal-header">
          <div class="modal-title">🎁 申请个人免费使用</div>
          <button class="close-btn" @click="showRegisterModal = false">×</button>
        </div>

        <p class="modal-desc">
          系统面向一线团队开放免费体验！填写您的机构空间与信息，系统将自动为您开通专属体验环境。
        </p>

        <!-- 防重/冲突警示提示 -->
        <div v-if="registerTipError" class="modal-alert alert-warning">
          <div class="alert-title">⚠️ 无法以新空间注册</div>
          <div class="alert-content">{{ registerTipError }}</div>
        </div>

        <!-- 注册成功结果卡片 -->
        <div v-if="registerSuccessData" class="register-success-box">
          <div class="success-icon">🎉</div>
          <div class="success-title">体验账号开通成功！</div>
          <div class="success-info-list">
            <div class="info-item">
              <span class="info-label">所属空间：</span>
              <strong class="info-val">{{ registerSuccessData.schoolName }}</strong>
            </div>
            <div class="info-item">
              <span class="info-label">登录账号：</span>
              <strong class="info-val text-primary">{{ registerSuccessData.username }}</strong>
            </div>
            <div class="info-item">
              <span class="info-label">初始密码：</span>
              <strong class="info-val">{{ registerForm.password }}</strong>
            </div>
            <div class="info-item">
              <span class="info-label">已绑屏幕组：</span>
              <strong class="info-val text-success">{{ registerSuccessData.className }}</strong>
            </div>
          </div>
          <p class="success-note">
            已赠送 5 台大屏免费配额与协同屏幕组，点击下方按钮即可直接登录进入发信台！
          </p>
          <button class="auto-login-btn touch-active" :disabled="loading" @click="handleAutoLoginAfterRegister">
            {{ loading ? '正在进入...' : '立即登录进入发信台 🚀' }}
          </button>
        </div>

        <!-- 填写表单 -->
        <div v-else class="modal-form">
          <div class="form-group">
            <label class="form-label">机构 / 空间全称 <span class="required">*</span></label>
            <input
              v-model="registerForm.schoolName"
              type="text"
              class="form-input"
              placeholder="如：示范园区或文一街空间"
            />
            <span class="field-hint">若系统内已有该空间，将提示联系管理员</span>
          </div>

          <div class="form-group">
            <label class="form-label">真实姓名 / 称呼 <span class="required">*</span></label>
            <input
              v-model="registerForm.realName"
              type="text"
              class="form-input"
              placeholder="如：李老师 / 协同成员"
            />
          </div>

          <div class="form-group">
            <label class="form-label">手机号码（作为登录账号） <span class="required">*</span></label>
            <input
              v-model="registerForm.mobile"
              type="tel"
              maxlength="11"
              class="form-input"
              placeholder="请输入11位手机号码"
            />
          </div>

          <div class="form-group">
            <label class="form-label">设置登录密码 <span class="required">*</span></label>
            <input
              v-model="registerForm.password"
              type="password"
              class="form-input"
              placeholder="至少6位密码，如：123456"
            />
          </div>

          <div class="form-group">
            <label class="form-label">首个屏幕组 / 班组名称</label>
            <input
              v-model="registerForm.className"
              type="text"
              class="form-input"
              placeholder="如：三年级1班 / 会议屏1（默认自动生成）"
            />
          </div>

          <button
            class="submit-register-btn touch-active"
            :disabled="registering"
            @click="handleSubmitRegister"
          >
            {{ registering ? '正在开通体验环境中...' : '立即开通并获取账号' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { api } from '../api'

const emit = defineEmits(['login-success'])

const schoolList = ref<Array<{ id: number; schoolName: string; schoolCode: string }>>([])
const form = ref<{
  schoolId: number | null
  username: string
  password: string
}>({
  schoolId: null,
  username: '',
  password: ''
})

const loading = ref(false)

// 注册弹窗与表单状态
const showRegisterModal = ref(false)
const registering = ref(false)
const registerTipError = ref('')
const registerSuccessData = ref<any>(null)

const registerForm = ref({
  schoolName: '',
  realName: '',
  mobile: '',
  password: '',
  className: '三年级1班'
})

const loadSchools = async () => {
  try {
    const list: any = await api.getPublicSchools()
    schoolList.value = list || []
    const lastSchool = localStorage.getItem('teacher_last_school_id')
    if (lastSchool) {
      const parsedId = Number(lastSchool)
      if (schoolList.value.some(s => s.id === parsedId)) {
        form.value.schoolId = parsedId
      }
    }
  } catch (e) {
    console.error('加载学校列表异常:', e)
  }
}

onMounted(() => {
  loadSchools()
})

const openRegisterModal = () => {
  registerTipError.value = ''
  registerSuccessData.value = null
  showRegisterModal.value = true
}

const handleSubmitRegister = async () => {
  registerTipError.value = ''
  if (!registerForm.value.schoolName.trim()) {
    alert('请输入空间或机构全称')
    return
  }
  if (!registerForm.value.realName.trim()) {
    alert('请输入真实姓名或称呼')
    return
  }
  if (!registerForm.value.mobile.trim() || registerForm.value.mobile.trim().length < 11) {
    alert('请输入正确的11位手机号码')
    return
  }
  if (!registerForm.value.password.trim() || registerForm.value.password.trim().length < 6) {
    alert('请设置不少于6位的登录密码')
    return
  }

  registering.value = true
  try {
    const res: any = await api.registerTrialTeacher({
      schoolName: registerForm.value.schoolName.trim(),
      realName: registerForm.value.realName.trim(),
      mobile: registerForm.value.mobile.trim(),
      password: registerForm.value.password.trim(),
      className: registerForm.value.className.trim() || '三年级1班'
    })
    registerSuccessData.value = res
    // 同步刷新学校下拉列表
    await loadSchools()
  } catch (e: any) {
    registerTipError.value = e.message || '注册申请失败，请稍后重试'
  } finally {
    registering.value = false
  }
}

const handleAutoLoginAfterRegister = async () => {
  if (!registerSuccessData.value) return
  form.value.schoolId = registerSuccessData.value.schoolId
  form.value.username = registerSuccessData.value.username
  form.value.password = registerForm.value.password
  showRegisterModal.value = false
  await handleLogin()
}

const handleLogin = async () => {
  if (!form.value.schoolId) {
    alert('请选择所属空间或机构')
    return
  }
  if (!form.value.username || !form.value.password) {
    alert('请输入登录账号和密码')
    return
  }

  loading.value = true
  try {
    const res: any = await api.login({
      schoolId: form.value.schoolId,
      username: form.value.username,
      password: form.value.password
    })
    if (res.role !== 'TEACHER' && res.role !== 'SCHOOL_ADMIN' && res.role !== 'SUPER_ADMIN') {
      alert('非教师权限账号，无法进入教师发信端')
      return
    }

    if (form.value.schoolId) {
      localStorage.setItem('teacher_last_school_id', String(form.value.schoolId))
    }
    localStorage.setItem('teacher_token', res.token)
    localStorage.setItem('teacher_user', JSON.stringify(res))
    emit('login-success', res)
  } catch (e: any) {
    alert(e.message || '登录失败，请检查账号密码')
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  background: linear-gradient(135deg, #0f172a 0%, #1e3a8a 50%, #2563eb 100%);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.login-header {
  text-align: center;
  color: #ffffff;
  margin-bottom: 24px;
}

.app-icon {
  font-size: 48px;
  margin-bottom: 8px;
}

.app-title {
  font-size: 22px;
  font-weight: 800;
  letter-spacing: 0.5px;
}

.app-subtitle {
  font-size: 13px;
  color: #93c5fd;
  margin-top: 4px;
}

.login-card {
  width: 100%;
  max-width: 380px;
  background: #ffffff;
  border-radius: 20px;
  padding: 24px 20px;
  box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.3);
}

.form-title {
  font-size: 18px;
  font-weight: 700;
  color: #1e293b;
  margin-bottom: 20px;
  text-align: center;
}

.form-group {
  margin-bottom: 14px;
}

.form-label {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 6px;
}

.required {
  color: #ef4444;
}

.form-input {
  width: 100%;
  padding: 11px 14px;
  border-radius: 10px;
  border: 1px solid #cbd5e1;
  font-size: 14px;
  outline: none;
  transition: border-color 0.2s;
  box-sizing: border-box;
}

.form-input:focus {
  border-color: #2563eb;
  box-shadow: 0 0 0 2px rgba(37, 99, 235, 0.15);
}

.field-hint {
  display: block;
  font-size: 11px;
  color: #64748b;
  margin-top: 4px;
}

.login-btn {
  width: 100%;
  padding: 13px;
  border-radius: 12px;
  background: #2563eb;
  color: #ffffff;
  font-size: 15px;
  font-weight: 700;
  border: none;
  cursor: pointer;
  margin-top: 8px;
  box-shadow: 0 4px 6px -1px rgba(37, 99, 235, 0.3);
}

.trial-entry-box {
  margin-top: 20px;
}

.divider {
  display: flex;
  align-items: center;
  text-align: center;
  color: #94a3b8;
  font-size: 12px;
  margin-bottom: 12px;
}

.divider::before,
.divider::after {
  content: '';
  flex: 1;
  border-bottom: 1px solid #e2e8f0;
}

.divider span {
  padding: 0 10px;
}

.trial-btn {
  width: 100%;
  padding: 11px;
  border-radius: 12px;
  background: #f0fdf4;
  color: #15803d;
  font-size: 13px;
  font-weight: 700;
  border: 1px dashed #86efac;
  cursor: pointer;
}

/* 弹窗设计 */
.modal-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background: rgba(15, 23, 42, 0.65);
  backdrop-filter: blur(4px);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
  z-index: 999;
}

.modal-card {
  width: 100%;
  max-width: 420px;
  max-height: 90vh;
  overflow-y: auto;
  background: #ffffff;
  border-radius: 20px;
  padding: 22px 20px;
  box-shadow: 0 25px 50px -12px rgba(0, 0, 0, 0.25);
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.modal-title {
  font-size: 17px;
  font-weight: 700;
  color: #0f172a;
}

.close-btn {
  background: transparent;
  border: none;
  font-size: 24px;
  color: #94a3b8;
  cursor: pointer;
}

.modal-desc {
  font-size: 12px;
  color: #64748b;
  line-height: 1.5;
  margin-bottom: 16px;
}

.modal-alert {
  border-radius: 10px;
  padding: 12px 14px;
  margin-bottom: 16px;
}

.alert-warning {
  background: #fffbeb;
  border: 1px solid #fde68a;
  color: #b45309;
}

.alert-title {
  font-weight: 700;
  font-size: 13px;
  margin-bottom: 4px;
}

.alert-content {
  font-size: 12px;
  line-height: 1.5;
}

.submit-register-btn {
  width: 100%;
  padding: 12px;
  border-radius: 12px;
  background: #16a34a;
  color: #ffffff;
  font-size: 14px;
  font-weight: 700;
  border: none;
  cursor: pointer;
  margin-top: 10px;
  box-shadow: 0 4px 6px -1px rgba(22, 163, 74, 0.3);
}

/* 注册成功呈现 */
.register-success-box {
  text-align: center;
  padding: 10px 0;
}

.success-icon {
  font-size: 42px;
  margin-bottom: 6px;
}

.success-title {
  font-size: 18px;
  font-weight: 700;
  color: #15803d;
  margin-bottom: 14px;
}

.success-info-list {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 12px 14px;
  text-align: left;
  margin-bottom: 14px;
}

.info-item {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  padding: 5px 0;
  border-bottom: 1px dashed #f1f5f9;
}

.info-item:last-child {
  border-bottom: none;
}

.info-label {
  color: #64748b;
}

.info-val {
  color: #1e293b;
}

.text-primary {
  color: #2563eb;
}

.text-success {
  color: #16a34a;
}

.success-note {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 16px;
  line-height: 1.5;
}

.auto-login-btn {
  width: 100%;
  padding: 13px;
  border-radius: 12px;
  background: #2563eb;
  color: #ffffff;
  font-size: 15px;
  font-weight: 700;
  border: none;
  cursor: pointer;
  box-shadow: 0 4px 6px -1px rgba(37, 99, 235, 0.3);
}
</style>
