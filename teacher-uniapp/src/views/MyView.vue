<template>
  <div class="my-view">
    <!-- 1. 用户基本资料卡片 -->
    <div class="m-card profile-card">
      <div class="profile-header">
        <div class="profile-avatar">👨‍💼</div>
        <div class="profile-info">
          <div class="profile-name">{{ currentUser.realName || '协同发信人' }}</div>
          <div class="profile-role">
            <span class="role-badge">已认证协同成员</span>
            <span class="subject-badge">业务组</span>
          </div>
        </div>
      </div>
      <div class="profile-meta">
        <div class="meta-item">
          <div class="meta-label">所属空间</div>
          <div class="meta-val">{{ currentUser.schoolName || '默认空间' }}</div>
        </div>
        <div class="meta-item">
          <div class="meta-label">运行周期</div>
          <div class="meta-val">2026-2027 周期</div>
        </div>
      </div>
    </div>

    <!-- 2. 我的协同班组清单 -->
    <div class="m-card">
      <div class="m-card-title">
        <span>🖥️ 我的协同班组 (大屏)</span>
      </div>
      <div class="class-list">
        <div
          v-for="c in classList"
          :key="c.classId"
          class="class-item"
        >
          <div class="class-left">
            <div class="class-title">{{ c.displayName }}</div>
            <div class="class-sub">{{ c.roomName || '未绑定大屏' }}</div>
          </div>
          <div class="class-right">
            <span class="role-tag">{{ c.roleType === 'HEAD' ? '主理人' : '协作者' }}</span>
          </div>
        </div>
      </div>
    </div>

    <!-- 3. 常用快捷短语管理入口 -->
    <div class="m-card action-card touch-active" @click="openPhraseModal">
      <div class="action-left">
        <span class="action-icon">⚡</span>
        <div class="action-info">
          <div class="action-title">常用发信快捷短语管理</div>
          <div class="action-desc">
            {{ phraseList.length > 0 ? `已维护 ${phraseList.length} 条专属短语，轻触即可管理` : '未自定义，当前展示系统默认短语' }}
          </div>
        </div>
      </div>
      <div class="action-right">
        <span class="action-tag" :class="{ custom: phraseList.length > 0 }">
          {{ phraseList.length > 0 ? '已个性化' : '系统默认' }}
        </span>
        <span class="action-arrow">›</span>
      </div>
    </div>

    <!-- 4. 智屏大屏接收端软件获取入口 -->
    <div class="m-card action-card touch-active" @click="softwareModalVisible = true">
      <div class="action-left">
        <span class="action-icon">💻</span>
        <div class="action-info">
          <div class="action-title">智屏大屏接收端软件</div>
          <div class="action-desc">
            百度网盘下载 Windows 单文件版（开机自启/终端绑定）
          </div>
        </div>
      </div>
      <div class="action-right">
        <span class="action-tag custom">获取软件</span>
        <span class="action-arrow">›</span>
      </div>
    </div>

    <!-- 5. 退出登录 -->
    <div class="m-card">
      <button class="logout-btn touch-active" @click="handleLogout">
        🚪 退出当前账号
      </button>
    </div>

    <!-- 移动端快捷短语管理全屏/抽屉弹窗 -->
    <div v-if="phraseModalVisible" class="modal-mask">
      <div class="modal-box">
        <div class="modal-header">
          <div class="modal-title">⚡ 常用快捷短语管理</div>
          <button class="modal-close-btn" @click="phraseModalVisible = false">✕</button>
        </div>

        <div class="modal-body">
          <div class="modal-sub-bar">
            <span class="sub-text">在发信台轻触即填，支持自定义</span>
            <div class="modal-sub-actions">
              <button class="btn-sub btn-init" @click="handleImportDefault">导入模板</button>
              <button class="btn-sub btn-add" @click="openEditModal(null)">+ 新增</button>
            </div>
          </div>

          <div v-if="loadingPhrases" class="modal-loading">加载短语中...</div>
          <div v-else-if="phraseList.length === 0" class="modal-empty">
            <div class="empty-icon">📝</div>
            <div class="empty-text">您当前暂无专属短语</div>
            <button class="btn-import-lg touch-active" @click="handleImportDefault">
              一键导入系统推荐常用模板
            </button>
          </div>

          <div v-else class="phrase-scroll-list">
            <div v-for="p in phraseList" :key="p.id" class="p-card">
              <div class="p-card-top">
                <span class="p-icon">{{ p.icon || '⚡' }}</span>
                <span class="p-title">{{ p.phraseTitle }}</span>
                <div class="p-ops">
                  <span class="p-op-btn op-edit" @click="openEditModal(p)">编辑</span>
                  <span class="p-op-btn op-del" @click="handleDeletePhrase(p)">删除</span>
                </div>
              </div>
              <div class="p-content">{{ p.content }}</div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- 新增/编辑短语小弹窗 -->
    <div v-if="editModalVisible" class="modal-mask inner-mask">
      <div class="inner-modal-box">
        <div class="modal-header">
          <div class="modal-title">{{ editForm.id ? '编辑快捷短语' : '新增专属快捷短语' }}</div>
          <button class="modal-close-btn" @click="editModalVisible = false">✕</button>
        </div>
        <div class="inner-modal-body">
          <div class="form-row">
            <label class="form-label">标题分类</label>
            <input v-model="editForm.phraseTitle" class="form-input" placeholder="如: 收作业、操场集合" maxlength="20" />
          </div>
          <div class="form-row">
            <label class="form-label">展示图标</label>
            <div class="emoji-picker">
              <span
                v-for="e in ['⚡', '📚', '🏃', '🔌', '📋', '📢', '⚠️', '🔔', '💡']"
                :key="e"
                class="emoji-item"
                :class="{ active: editForm.icon === e }"
                @click="editForm.icon = e"
              >
                {{ e }}
              </span>
            </div>
          </div>
          <div class="form-row">
            <label class="form-label">短语正文 (点击填入)</label>
            <textarea
              v-model="editForm.content"
              class="form-textarea"
              rows="3"
              placeholder="请输入点击该短语时填入的完整通知正文..."
              maxlength="200"
            ></textarea>
          </div>
          <button class="save-btn touch-active" :disabled="savingPhrase" @click="handleSavePhrase">
            {{ savingPhrase ? '保存中...' : '保存短语' }}
          </button>
        </div>
      </div>
    </div>

    <!-- 智屏大屏接收端软件获取详情弹窗 -->
    <div v-if="softwareModalVisible" class="modal-mask inner-mask" @click.self="softwareModalVisible = false">
      <div class="inner-modal-box software-modal-box">
        <div class="modal-header">
          <div class="modal-title">💻 智屏大屏接收端软件</div>
          <button class="modal-close-btn" @click="softwareModalVisible = false">✕</button>
        </div>
        <div class="inner-modal-body">
          <div class="software-intro">
            <div class="intro-badge">触摸一体机 / 智能大屏专用</div>
            <div class="intro-desc">
              请将该软件拷贝至各目标大屏的 Windows 电脑或触摸大屏上运行。软件为单文件绿色免安装版，首次打开会自动勾选开机自启。
            </div>
          </div>

          <div class="download-info-card">
            <div class="info-row">
              <span class="info-label">软件名称</span>
              <span class="info-val strong">智屏大屏接收端软件 (Windows版)</span>
            </div>
            <div class="info-row">
              <span class="info-label">网盘链接</span>
              <div class="link-wrap">
                <a :href="panUrl" target="_blank" class="pan-link">{{ panUrl }}</a>
              </div>
            </div>
            <div class="info-row">
              <span class="info-label">提取密码</span>
              <div class="pwd-badge">{{ panPwd }}</div>
            </div>
          </div>

          <div class="software-actions">
            <button class="action-btn copy-btn touch-active" @click="handleCopyShareInfo">
              📋 一键复制链接与提取码
            </button>
            <button class="action-btn open-btn touch-active" @click="handleOpenPan">
              🚀 在浏览器打开网盘
            </button>
          </div>

          <div v-if="copyTip" class="copy-success-tip">
            {{ copyTip }}
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { api } from '../api'

const props = defineProps<{
  currentUser: any
}>()

const emit = defineEmits(['logout'])

const classList = ref<any[]>([])
const phraseList = ref<any[]>([])
const loadingPhrases = ref(false)
const phraseModalVisible = ref(false)
const editModalVisible = ref(false)
const savingPhrase = ref(false)

const softwareModalVisible = ref(false)
const panUrl = ref('https://pan.baidu.com/s/1trIZ49FP5E2pJ2fNlc6nwg?pwd=ezqs')
const panPwd = ref('ezqs')
const copyTip = ref('')

const handleCopyShareInfo = () => {
  const shareText = `通过网盘分享的文件：智屏接收端软件\n链接: ${panUrl.value} 提取码: ${panPwd.value}`
  if (navigator.clipboard && navigator.clipboard.writeText) {
    navigator.clipboard.writeText(shareText).then(() => {
      showCopyToast('复制成功！快去微信/QQ粘贴分享吧')
    }).catch(() => {
      fallbackCopy(shareText)
    })
  } else {
    fallbackCopy(shareText)
  }
}

const fallbackCopy = (text: string) => {
  try {
    const textArea = document.createElement('textarea')
    textArea.value = text
    textArea.style.position = 'fixed'
    textArea.style.top = '0'
    textArea.style.left = '0'
    textArea.style.opacity = '0'
    document.body.appendChild(textArea)
    textArea.focus()
    textArea.select()
    const successful = document.execCommand('copy')
    document.body.removeChild(textArea)
    if (successful) {
      showCopyToast('复制成功！快去微信/QQ粘贴分享吧')
    } else {
      showCopyToast('请长按复制链接：' + text)
    }
  } catch (err) {
    showCopyToast('请手动复制链接与提取码')
  }
}

const showCopyToast = (msg: string) => {
  copyTip.value = msg
  setTimeout(() => {
    copyTip.value = ''
  }, 3000)
}

const handleOpenPan = () => {
  window.open(panUrl.value, '_blank')
}

const editForm = ref({
  id: undefined as number | undefined,
  phraseTitle: '',
  content: '',
  icon: '⚡',
  sortOrder: 0
})

const fetchClasses = async () => {
  try {
    const res: any = await api.getClasses(props.currentUser?.userId || 3, props.currentUser?.schoolId || 1)
    classList.value = res || []
  } catch (e: any) {
    console.error(e)
  }
}

const fetchPhrases = async () => {
  loadingPhrases.value = true
  try {
    const res: any = await api.getTeacherPhrases(props.currentUser?.userId, props.currentUser?.schoolId)
    phraseList.value = res || []
  } catch (e: any) {
    console.error(e)
  } finally {
    loadingPhrases.value = false
  }
}

const openPhraseModal = () => {
  fetchPhrases()
  phraseModalVisible.value = true
}

const openEditModal = (p: any) => {
  if (p) {
    editForm.value = {
      id: p.id,
      phraseTitle: p.phraseTitle,
      content: p.content,
      icon: p.icon || '⚡',
      sortOrder: p.sortOrder || 0
    }
  } else {
    editForm.value = {
      id: undefined,
      phraseTitle: '',
      content: '',
      icon: '⚡',
      sortOrder: phraseList.value.length + 1
    }
  }
  editModalVisible.value = true
}

const handleSavePhrase = async () => {
  if (!editForm.value.phraseTitle.trim()) {
    alert('请输入短语标题')
    return
  }
  if (!editForm.value.content.trim()) {
    alert('请输入短语正文内容')
    return
  }
  savingPhrase.value = true
  try {
    if (editForm.value.id) {
      await api.updatePhrase({
        id: editForm.value.id,
        phraseTitle: editForm.value.phraseTitle,
        content: editForm.value.content,
        icon: editForm.value.icon,
        sortOrder: editForm.value.sortOrder
      })
    } else {
      await api.createPhrase({
        phraseTitle: editForm.value.phraseTitle,
        content: editForm.value.content,
        icon: editForm.value.icon,
        sortOrder: editForm.value.sortOrder
      })
    }
    editModalVisible.value = false
    fetchPhrases()
  } catch (e: any) {
    alert(e.message || '保存短语失败')
  } finally {
    savingPhrase.value = false
  }
}

const handleDeletePhrase = async (p: any) => {
  if (confirm(`确定删除短语【${p.phraseTitle}】吗？`)) {
    try {
      await api.deletePhrase(p.id)
      fetchPhrases()
    } catch (e: any) {
      alert(e.message || '删除失败')
    }
  }
}

const handleImportDefault = async () => {
  if (confirm('是否一键导入系统推荐的 4 条常用短语模板（任务收缴、场地集合、离场闭门等）？')) {
    try {
      await api.initDefaultPhrases(props.currentUser?.userId, props.currentUser?.schoolId)
      fetchPhrases()
    } catch (e: any) {
      alert(e.message || '导入模板失败')
    }
  }
}

const handleLogout = () => {
  if (confirm('确定退出当前发信台账号吗？')) {
    emit('logout')
  }
}

onMounted(() => {
  fetchClasses()
  fetchPhrases()
})
</script>

<style scoped>
.my-view {
  padding-bottom: 20px;
}

.profile-card {
  background: linear-gradient(135deg, #ffffff 0%, #f8fafc 100%);
}

.profile-header {
  display: flex;
  align-items: center;
  margin-bottom: 14px;
}

.profile-avatar {
  font-size: 40px;
  margin-right: 14px;
  background: #eff6ff;
  border-radius: 50%;
  width: 60px;
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.profile-name {
  font-size: 17px;
  font-weight: 800;
  color: #1e293b;
}

.profile-role {
  display: flex;
  gap: 6px;
  margin-top: 4px;
}

.role-badge {
  font-size: 11px;
  background: #dbeafe;
  color: #1d4ed8;
  padding: 2px 6px;
  border-radius: 4px;
  font-weight: 600;
}

.subject-badge {
  font-size: 11px;
  background: #f1f5f9;
  color: #475569;
  padding: 2px 6px;
  border-radius: 4px;
}

.profile-meta {
  display: flex;
  border-top: 1px solid #f1f5f9;
  padding-top: 12px;
}

.meta-item {
  flex: 1;
}

.meta-label {
  font-size: 11px;
  color: #94a3b8;
}

.meta-val {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  margin-top: 2px;
}

.class-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

@media (min-width: 768px) {
  .class-list {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(280px, 1fr));
    gap: 10px;
  }
}

.class-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  background: #f8fafc;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
}

.class-title {
  font-size: 14px;
  font-weight: 700;
  color: #1e293b;
}

.class-sub {
  font-size: 11px;
  color: #64748b;
  margin-top: 2px;
}

.role-tag {
  font-size: 11px;
  background: #e2e8f0;
  color: #475569;
  padding: 2px 8px;
  border-radius: 4px;
  font-weight: 600;
}

.logout-btn {
  width: 100%;
  padding: 12px;
  border-radius: 10px;
  background: #fee2e2;
  color: #dc2626;
  border: none;
  font-size: 14px;
  font-weight: 700;
  cursor: pointer;
}

.action-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  cursor: pointer;
}
.action-left {
  display: flex;
  align-items: center;
  gap: 12px;
}
.action-icon {
  font-size: 24px;
}
.action-title {
  font-size: 15px;
  font-weight: 700;
  color: #1e293b;
}
.action-desc {
  font-size: 12px;
  color: #64748b;
  margin-top: 2px;
}
.action-right {
  display: flex;
  align-items: center;
  gap: 8px;
}
.action-tag {
  font-size: 11px;
  padding: 2px 6px;
  border-radius: 4px;
  background: #f1f5f9;
  color: #64748b;
}
.action-tag.custom {
  background: #dcfce7;
  color: #15803d;
}
.action-arrow {
  font-size: 18px;
  color: #cbd5e1;
}

/* 弹窗遮罩 */
.modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.6);
  z-index: 999;
  display: flex;
  align-items: flex-end;
  justify-content: center;
}
@media (min-width: 768px) {
  .modal-mask {
    align-items: center;
  }
}
.inner-mask {
  z-index: 1000;
}
.modal-box {
  width: 100%;
  max-width: 520px;
  max-height: 85vh;
  background: #ffffff;
  border-radius: 16px 16px 0 0;
  display: flex;
  flex-direction: column;
}
@media (min-width: 768px) {
  .modal-box {
    border-radius: 16px;
  }
}
.inner-modal-box {
  width: 90%;
  max-width: 440px;
  background: #ffffff;
  border-radius: 16px;
  padding-bottom: 16px;
}
.modal-header {
  padding: 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid #f1f5f9;
}
.modal-title {
  font-size: 16px;
  font-weight: 700;
  color: #0f172a;
}
.modal-close-btn {
  background: none;
  border: none;
  font-size: 16px;
  color: #94a3b8;
  cursor: pointer;
}
.modal-body {
  padding: 16px;
  overflow-y: auto;
}
.modal-sub-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}
.sub-text {
  font-size: 12px;
  color: #64748b;
}
.modal-sub-actions {
  display: flex;
  gap: 8px;
}
.btn-sub {
  font-size: 12px;
  padding: 4px 10px;
  border-radius: 6px;
  border: none;
  cursor: pointer;
  font-weight: 600;
}
.btn-init {
  background: #f1f5f9;
  color: #475569;
}
.btn-add {
  background: #10b981;
  color: #ffffff;
}
.modal-empty {
  text-align: center;
  padding: 30px 10px;
}
.empty-icon {
  font-size: 32px;
}
.empty-text {
  font-size: 13px;
  color: #64748b;
  margin: 8px 0 16px;
}
.btn-import-lg {
  background: #10b981;
  color: #ffffff;
  border: none;
  padding: 10px 16px;
  border-radius: 8px;
  font-weight: 700;
  font-size: 13px;
  cursor: pointer;
}
.phrase-scroll-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.p-card {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  padding: 10px 12px;
}
.p-card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}
.p-icon {
  font-size: 16px;
  margin-right: 6px;
}
.p-title {
  font-size: 14px;
  font-weight: 700;
  color: #1e293b;
  flex: 1;
}
.p-ops {
  display: flex;
  gap: 8px;
}
.p-op-btn {
  font-size: 12px;
  cursor: pointer;
  font-weight: 600;
}
.op-edit {
  color: #2563eb;
}
.op-del {
  color: #dc2626;
}
.p-content {
  font-size: 12px;
  color: #475569;
  line-height: 1.5;
}
.inner-modal-body {
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}
.form-row {
  display: flex;
  flex-direction: column;
  gap: 6px;
}
.form-label {
  font-size: 12px;
  font-weight: 600;
  color: #475569;
}
.form-input {
  padding: 8px 10px;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  font-size: 13px;
  outline: none;
}
.form-textarea {
  padding: 8px 10px;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  font-size: 13px;
  outline: none;
  resize: vertical;
}
.emoji-picker {
  display: flex;
  gap: 6px;
  flex-wrap: wrap;
}
.emoji-item {
  font-size: 18px;
  padding: 4px 6px;
  border-radius: 6px;
  cursor: pointer;
  background: #f1f5f9;
}
.emoji-item.active {
  background: #d1fae5;
  border: 1px solid #10b981;
}
.save-btn {
  background: #10b981;
  color: #ffffff;
  border: none;
  padding: 10px;
  border-radius: 8px;
  font-weight: 700;
  font-size: 14px;
  cursor: pointer;
  margin-top: 6px;
}

/* 软件获取弹窗样式 */
.software-modal-box {
  width: 92%;
  max-width: 460px;
}
.software-intro {
  background: #eff6ff;
  border: 1px solid #bfdbfe;
  border-radius: 10px;
  padding: 12px;
}
.intro-badge {
  font-size: 11px;
  font-weight: 700;
  color: #1d4ed8;
  background: #dbeafe;
  display: inline-block;
  padding: 2px 6px;
  border-radius: 4px;
  margin-bottom: 6px;
}
.intro-desc {
  font-size: 12px;
  color: #1e3a8a;
  line-height: 1.5;
}
.download-info-card {
  background: #f8fafc;
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.info-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
}
.info-label {
  font-size: 12px;
  color: #64748b;
  min-width: 56px;
  padding-top: 2px;
}
.info-val {
  font-size: 13px;
  color: #1e293b;
}
.info-val.strong {
  font-weight: 700;
}
.link-wrap {
  flex: 1;
  word-break: break-all;
}
.pan-link {
  font-size: 12px;
  color: #2563eb;
  text-decoration: underline;
  word-break: break-all;
}
.pwd-badge {
  font-size: 14px;
  font-weight: 800;
  color: #047857;
  background: #d1fae5;
  padding: 2px 8px;
  border-radius: 4px;
  letter-spacing: 1px;
}
.software-actions {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 4px;
}
.action-btn {
  padding: 11px;
  border-radius: 8px;
  font-size: 14px;
  font-weight: 700;
  cursor: pointer;
  border: none;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
}
.copy-btn {
  background: #10b981;
  color: #ffffff;
}
.open-btn {
  background: #f1f5f9;
  color: #334155;
  border: 1px solid #cbd5e1;
}
.copy-success-tip {
  background: #ecfdf5;
  color: #065f46;
  border: 1px solid #a7f3d0;
  border-radius: 6px;
  padding: 8px;
  font-size: 12px;
  text-align: center;
  font-weight: 600;
  animation: fadeIn 0.3s;
}
@keyframes fadeIn {
  from { opacity: 0; transform: translateY(-4px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
