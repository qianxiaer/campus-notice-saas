<template>
  <div class="send-view">
    <!-- 1. 协同身份状态横幅 -->
    <div class="teacher-banner">
      <div class="banner-avatar">👨‍💼</div>
      <div class="banner-content">
        <div class="banner-name">{{ currentUser.realName || '协同发信人' }}</div>
        <div class="banner-school">{{ currentUser.schoolName || '所属空间' }} · 协同发信台</div>
      </div>
      <div class="banner-badge">在线</div>
    </div>

    <!-- 2. 目标投送班组选择 -->
    <div class="m-card">
      <div class="m-card-title">
        <span>🎯 投送目标班组 (可多选)</span>
        <span class="title-action" @click="fetchClasses">刷新列表</span>
      </div>

      <div v-if="loadingClasses" class="class-loading">正在同步协同班组...</div>
      <div v-else-if="classList.length === 0" class="class-empty">
        暂无可用班组，请在后台分配或先认领终端大屏。
      </div>
      <div v-else class="class-grid">
        <div
          v-for="c in classList"
          :key="c.classId"
          class="class-chip touch-active"
          :class="{ selected: isClassSelected(c.classId) }"
          @click="toggleClass(c.classId)"
        >
          <div class="chip-check">{{ isClassSelected(c.classId) ? '✓' : '' }}</div>
          <div class="chip-info">
            <div class="chip-name">{{ c.displayName }}</div>
            <div class="chip-room">
              <span class="room-dot" :class="{ online: c.isDeviceOnline === 1 }"></span>
              {{ c.roomName || '未绑大屏' }}
            </div>
          </div>
          <div class="chip-role">{{ c.roleType === 'HEAD' ? '主理' : '协同' }}</div>
        </div>
      </div>
    </div>

    <!-- 3. 常用快捷短语 (轻触即填) -->
    <div class="m-card">
      <div class="m-card-title">
        <div style="display: flex; align-items: center; justify-content: space-between; width: 100%">
          <span>⚡ 常用快捷短语 (轻触填入)</span>
          <span
            style="font-size: 11px; padding: 2px 6px; border-radius: 4px; font-weight: normal"
            :style="{ background: isCustomPhrases ? '#dcfce7' : '#f1f5f9', color: isCustomPhrases ? '#15803d' : '#64748b' }"
          >
            {{ isCustomPhrases ? `个人短语 (${phraseList.length})` : '系统推荐' }}
          </span>
        </div>
      </div>
      <div class="phrase-grid">
        <div
          v-for="(p, idx) in phraseDisplayList"
          :key="idx"
          class="phrase-card touch-active"
          :class="{ active: form.content === p.content }"
          @click="fillPhrase(p)"
        >
          <div class="phrase-header">
            <span class="phrase-icon">{{ p.icon || '⚡' }}</span>
            <span class="phrase-title">{{ p.phraseTitle || p.title }}</span>
          </div>
          <div class="phrase-desc">{{ p.content }}</div>
        </div>
      </div>
    </div>

    <!-- 4. 通知正文输入 -->
    <div class="m-card">
      <div class="m-card-title">
        <div class="title-left">
          <span>📝 通知正文内容</span>
          <span class="type-badge">{{ form.noticeType }}</span>
        </div>
        <span class="char-count">{{ form.content.length }} / 200</span>
      </div>
      <div class="textarea-box">
        <textarea
          v-model="form.content"
          class="m-textarea"
          rows="4"
          placeholder="请输入需下发到大屏的通知内容（系统内置 830+ 敏感词实时安全阻断）..."
          maxlength="200"
        ></textarea>
        <button v-if="form.content" class="clear-btn" @click="clearContent">✕ 清空</button>
      </div>
    </div>

    <!-- 5. 呈现形态与播报配置 -->
    <div class="m-card">
      <div class="m-card-title">
        <span>🖥️ 大屏呈现形态</span>
      </div>
      <div class="mode-selector">
        <div
          class="mode-item touch-active"
          :class="{ active: form.displayMode === 'FULLSCREEN' }"
          @click="form.displayMode = 'FULLSCREEN'"
        >
          <div class="mode-icon">🖥️</div>
          <div class="mode-text">
            <div class="mode-name">全屏置顶强提醒</div>
            <div class="mode-sub">重大广播 · 沉浸覆盖</div>
          </div>
        </div>

        <div
          class="mode-item touch-active"
          :class="{ active: form.displayMode === 'BANNER' }"
          @click="form.displayMode = 'BANNER'"
        >
          <div class="mode-icon">📌</div>
          <div class="mode-text">
            <div class="mode-name">顶部静止横幅</div>
            <div class="mode-sub">课上免打扰 · 不挡课件</div>
          </div>
        </div>
      </div>

      <div class="config-row">
        <div class="config-label">
          <span class="icon">🔊</span> 大屏语音朗读 (TTS)
        </div>
        <label class="switch">
          <input type="checkbox" v-model="form.ttsEnabled" />
          <span class="slider"></span>
        </label>
      </div>

      <div class="config-row">
        <div class="config-label">
          <span class="icon">⏱️</span> 弹窗停留时长
        </div>
        <div class="duration-capsules">
          <span
            v-for="d in [10, 15, 30]"
            :key="d"
            class="duration-capsule touch-active"
            :class="{ active: form.durationSec === d }"
            @click="form.durationSec = d"
          >
            {{ d }}s
          </span>
        </div>
      </div>
    </div>

    <!-- 6. 底部投送按钮 -->
    <div class="submit-bar">
      <button
        class="send-btn touch-active"
        :disabled="sending"
        @click="handleSend"
      >
        <span class="btn-icon">🚀</span>
        {{ sending ? '正在极速投送...' : `立即投送大屏 (已选 ${form.classIds.length} 组)` }}
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { api } from '../api'

const props = defineProps<{
  currentUser: any
}>()

const emit = defineEmits(['sent-success'])

const classList = ref<any[]>([])
const loadingClasses = ref(false)
const sending = ref(false)

const defaultPhrases = [
  { phraseTitle: '收齐任务材料', title: '收齐任务材料', content: '请各组负责人收齐今日材料交到办公室。', icon: '📋' },
  { phraseTitle: '稍后场地集合', title: '稍后场地集合', content: '下一环节请前往指定场地集中集合。', icon: '🏃' },
  { phraseTitle: '离场关门窗电闸', title: '离场关门窗电闸', content: '离开前请检查关闭门窗、电灯与屏幕电源。', icon: '🔌' },
  { phraseTitle: '负责人前往沟通', title: '负责人前往沟通', content: '活动结束后请各组负责人前往办公室对接事项。', icon: '📢' }
]

const phraseList = ref<any[]>([])
const isCustomPhrases = computed(() => phraseList.value.length > 0)
const phraseDisplayList = computed(() => {
  return isCustomPhrases.value ? phraseList.value : defaultPhrases
})

const fetchPhrases = async () => {
  try {
    const res: any = await api.getTeacherPhrases(props.currentUser?.userId, props.currentUser?.schoolId)
    phraseList.value = res || []
  } catch (e: any) {
    console.error('获取快捷短语失败，已自动回退系统默认短语', e)
  }
}

const form = ref({
  schoolId: 1,
  teacherId: 3,
  teacherName: '协同成员',
  noticeType: '协同通知',
  displayMode: 'FULLSCREEN',
  classIds: [] as number[],
  content: '',
  ttsEnabled: true,
  durationSec: 15
})

const fetchClasses = async () => {
  loadingClasses.value = true
  try {
    const res: any = await api.getClasses(props.currentUser?.userId || 3, props.currentUser?.schoolId || 1)
    classList.value = res || []
    if (classList.value.length > 0 && form.value.classIds.length === 0) {
      form.value.classIds = [classList.value[0].classId]
    }
  } catch (e: any) {
    console.error(e)
  } finally {
    loadingClasses.value = false
  }
}

const isClassSelected = (cid: number) => {
  return form.value.classIds.includes(cid)
}

const toggleClass = (cid: number) => {
  const idx = form.value.classIds.indexOf(cid)
  if (idx > -1) {
    if (form.value.classIds.length === 1) {
      alert('请至少保留一个接收班组')
      return
    }
    form.value.classIds.splice(idx, 1)
  } else {
    form.value.classIds.push(cid)
  }
}

const fillPhrase = (p: any) => {
  form.value.noticeType = p.phraseTitle || p.title || '协同通知'
  form.value.content = p.content
}

const clearContent = () => {
  form.value.content = ''
  form.value.noticeType = '协同通知'
}

const handleSend = async () => {
  if (form.value.classIds.length === 0) {
    alert('请选择至少一个目标班组')
    return
  }
  if (!form.value.content.trim()) {
    alert('请输入通知正文内容')
    return
  }

  sending.value = true
  try {
    const payload = {
      schoolId: props.currentUser?.schoolId || 1,
      teacherId: props.currentUser?.userId || 3,
      teacherName: props.currentUser?.realName || '协同成员',
      noticeType: form.value.noticeType,
      displayMode: form.value.displayMode,
      classIds: form.value.classIds,
      content: form.value.content.trim(),
      ttsEnabled: form.value.ttsEnabled ? 1 : 0,
      durationSec: form.value.durationSec
    }
    await api.sendNotice(payload)
    alert('🎉 通知已成功投送至目标大屏！')
    form.value.content = ''
    form.value.noticeType = '协同通知'
    emit('sent-success')
  } catch (e: any) {
    alert(e.message || '投送失败')
  } finally {
    sending.value = false
  }
}

onMounted(() => {
  if (props.currentUser) {
    form.value.teacherId = props.currentUser.userId
    form.value.teacherName = props.currentUser.realName
    form.value.schoolId = props.currentUser.schoolId || 1
  }
  fetchClasses()
  fetchPhrases()
})
</script>

<style scoped>
.send-view {
  padding-bottom: 20px;
}

.teacher-banner {
  background: linear-gradient(135deg, #1e3a8a 0%, #2563eb 100%);
  border-radius: 14px;
  padding: 12px 16px;
  display: flex;
  align-items: center;
  color: #ffffff;
  margin-bottom: 12px;
  box-shadow: 0 4px 10px rgba(37, 99, 235, 0.2);
}

.banner-avatar {
  font-size: 30px;
  margin-right: 12px;
}

.banner-content {
  flex: 1;
}

.banner-name {
  font-size: 15px;
  font-weight: 700;
}

.banner-school {
  font-size: 11px;
  color: #bfdbfe;
  margin-top: 2px;
}

.banner-badge {
  font-size: 10px;
  background: rgba(255, 255, 255, 0.2);
  padding: 3px 8px;
  border-radius: 20px;
  font-weight: 600;
}

.title-action {
  font-size: 12px;
  color: #2563eb;
  font-weight: normal;
  cursor: pointer;
}

.class-grid {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.class-chip {
  display: flex;
  align-items: center;
  padding: 10px 12px;
  border-radius: 10px;
  border: 1.5px solid #e2e8f0;
  background: #f8fafc;
  cursor: pointer;
  transition: all 0.2s;
}

.class-chip.selected {
  border-color: #2563eb;
  background: #eff6ff;
}

.chip-check {
  width: 20px;
  height: 20px;
  border-radius: 50%;
  border: 1.5px solid #cbd5e1;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #ffffff;
  margin-right: 10px;
  background: #ffffff;
}

.class-chip.selected .chip-check {
  background: #2563eb;
  border-color: #2563eb;
}

.chip-info {
  flex: 1;
}

.chip-name {
  font-size: 14px;
  font-weight: 700;
  color: #1e293b;
}

.chip-room {
  font-size: 11px;
  color: #64748b;
  display: flex;
  align-items: center;
  margin-top: 2px;
}

.room-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: #94a3b8;
  margin-right: 4px;
}

.room-dot.online {
  background: #10b981;
  box-shadow: 0 0 6px #10b981;
}

.chip-role {
  font-size: 10px;
  padding: 2px 6px;
  background: #e2e8f0;
  border-radius: 4px;
  color: #475569;
}

.phrase-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
}

.phrase-card {
  background: #f8fafc;
  border: 1.5px solid #e2e8f0;
  border-radius: 10px;
  padding: 10px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  justify-content: flex-start;
  transition: all 0.2s ease;
  min-height: 72px;
}

.phrase-card:hover {
  border-color: #93c5fd;
  background: #f0f7ff;
}

.phrase-card.active {
  border-color: #2563eb;
  background: #eff6ff;
  box-shadow: 0 2px 6px rgba(37, 99, 235, 0.12);
}

.phrase-header {
  display: flex;
  align-items: center;
  gap: 5px;
  margin-bottom: 4px;
}

.phrase-icon {
  font-size: 14px;
  flex-shrink: 0;
}

.phrase-title {
  font-size: 13px;
  font-weight: 700;
  color: #1e293b;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.phrase-card.active .phrase-title {
  color: #2563eb;
}

.phrase-desc {
  font-size: 11px;
  color: #64748b;
  line-height: 1.35;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  text-overflow: ellipsis;
}

.phrase-card.active .phrase-desc {
  color: #3b82f6;
}

.title-left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.type-badge {
  font-size: 11px;
  font-weight: 600;
  color: #2563eb;
  background: #eff6ff;
  border: 1px solid #bfdbfe;
  padding: 1px 7px;
  border-radius: 12px;
}

.char-count {
  font-size: 11px;
  color: #94a3b8;
  font-weight: normal;
}

.textarea-box {
  position: relative;
}

.m-textarea {
  width: 100%;
  border: 1px solid #cbd5e1;
  border-radius: 10px;
  padding: 10px 12px;
  font-size: 14px;
  font-family: inherit;
  outline: none;
  resize: none;
  box-sizing: border-box;
}

.m-textarea:focus {
  border-color: #2563eb;
}

.clear-btn {
  position: absolute;
  right: 8px;
  bottom: 8px;
  background: #e2e8f0;
  border: none;
  font-size: 11px;
  padding: 3px 8px;
  border-radius: 4px;
  color: #64748b;
  cursor: pointer;
}

.mode-selector {
  display: flex;
  gap: 10px;
  margin-bottom: 14px;
}

.mode-item {
  flex: 1;
  display: flex;
  align-items: center;
  padding: 10px 8px;
  border: 1.5px solid #e2e8f0;
  border-radius: 12px;
  background: #f8fafc;
  cursor: pointer;
  transition: all 0.2s;
}

.mode-item.active {
  border-color: #2563eb;
  background: #eff6ff;
}

.mode-icon {
  font-size: 22px;
  margin-right: 8px;
}

.mode-name {
  font-size: 13px;
  font-weight: 700;
  color: #1e293b;
}

.mode-sub {
  font-size: 10px;
  color: #64748b;
  margin-top: 1px;
}

.config-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 0;
  border-top: 1px solid #f1f5f9;
}

.config-label {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  display: flex;
  align-items: center;
}

.config-label .icon {
  margin-right: 6px;
}

.duration-capsules {
  display: flex;
  gap: 6px;
}

.duration-capsule {
  font-size: 12px;
  padding: 4px 10px;
  border-radius: 14px;
  border: 1px solid #cbd5e1;
  color: #475569;
  cursor: pointer;
}

.duration-capsule.active {
  background: #2563eb;
  border-color: #2563eb;
  color: #ffffff;
}

/* 开关样式 */
.switch {
  position: relative;
  display: inline-block;
  width: 44px;
  height: 24px;
}

.switch input {
  opacity: 0;
  width: 0;
  height: 0;
}

.slider {
  position: absolute;
  cursor: pointer;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: #cbd5e1;
  transition: 0.3s;
  border-radius: 24px;
}

.slider:before {
  position: absolute;
  content: "";
  height: 18px;
  width: 18px;
  left: 3px;
  bottom: 3px;
  background-color: white;
  transition: 0.3s;
  border-radius: 50%;
}

input:checked + .slider {
  background-color: #2563eb;
}

input:checked + .slider:before {
  transform: translateX(20px);
}

.submit-bar {
  margin-top: 16px;
}

.send-btn {
  width: 100%;
  padding: 14px;
  border-radius: 14px;
  background: linear-gradient(135deg, #2563eb 0%, #1d4ed8 100%);
  color: #ffffff;
  font-size: 16px;
  font-weight: 800;
  border: none;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 4px 12px rgba(37, 99, 235, 0.35);
}

.btn-icon {
  margin-right: 6px;
  font-size: 18px;
}
</style>
