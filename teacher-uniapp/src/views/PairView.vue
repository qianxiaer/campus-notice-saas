<template>
  <div class="pair-view">
    <div class="view-header">
      <div class="header-title">📱 6位配对码免配置认领大屏</div>
    </div>

    <!-- 流程说明卡片 -->
    <div class="m-card tip-card">
      <div class="tip-icon">💡</div>
      <div class="tip-content">
        <div class="tip-title">如何激活认领终端大屏？</div>
        <div class="tip-desc">
          查看目标大屏右下角或激活向导中的 <b>6位动态配对码</b>，在此输入即可将该大屏与您的班组完成绑定。
        </div>
      </div>
    </div>

    <!-- 配对操作卡片 -->
    <div class="m-card">
      <div class="form-group">
        <label class="form-label">大屏 6 位动态配对码</label>
        <div class="code-input-box">
          <input
            v-model="form.pairCode"
            type="text"
            maxlength="6"
            class="code-input"
            placeholder="例如 839210"
          />
        </div>
      </div>

      <div class="form-group">
        <label class="form-label">认领绑定至班组</label>
        <select v-model="form.classId" class="form-select">
          <option :value="0" disabled>-- 请选择您的协同班组 --</option>
          <option v-for="c in classOptions" :key="c.classId || c.id" :value="c.classId || c.id">
            {{ c.displayName || (c.gradeLevel + '年级' + c.classNum + '班') }} {{ c.roleType === 'HEAD' ? '(主理)' : (c.roleType === 'SUBJECT' ? '(协同)' : '') }}
          </option>
        </select>
        <div v-if="classOptions.length === 0" style="color: #ef4444; font-size: 12px; margin-top: 4px;">
          * 您当前暂无可用班组，请联系管理员分配
        </div>
      </div>

      <div class="form-group">
        <label class="form-label">安装空间位置</label>
        <input
          v-model="form.roomName"
          type="text"
          class="form-input"
          placeholder="例如 301空间 / 一号展示屏"
        />
      </div>

      <button
        class="pair-btn touch-active"
        :disabled="submitting || classOptions.length === 0"
        @click="handlePair"
      >
        {{ submitting ? '正在联调配对中...' : '🔗 立即认领绑定大屏' }}
      </button>
    </div>

  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { api } from '../api'

const props = defineProps<{
  currentUser: any
}>()

const emit = defineEmits(['paired-success'])

const classOptions = ref<any[]>([])
const submitting = ref(false)

const form = ref({
  schoolId: 1,
  pairCode: '',
  classId: 0,
  roomName: ''
})

const fetchClasses = async () => {
  try {
    const teacherId = props.currentUser?.userId || 3
    const schoolId = props.currentUser?.schoolId || 1
    const res: any = await api.getClasses(teacherId, schoolId)
    classOptions.value = res || []
    if (classOptions.value.length > 0) {
      form.value.classId = classOptions.value[0].classId || classOptions.value[0].id
    }
  } catch (e: any) {
    console.error('获取协同班组列表失败', e)
  }
}

const handlePair = async () => {
  if (!form.value.pairCode || form.value.pairCode.length < 6) {
    alert('请输入 6 位有效设备配对码')
    return
  }
  if (!form.value.classId) {
    alert('请选择目标绑定班组')
    return
  }

  submitting.value = true
  try {
    const payload = {
      schoolId: props.currentUser?.schoolId || 1,
      pairCode: form.value.pairCode.trim(),
      roomName: form.value.roomName.trim() || '主展示大屏',
      classId: form.value.classId,
      teacherId: props.currentUser?.userId
    }
    const res: any = await api.pairDevice(payload)
    const selectedClass = classOptions.value.find((c: any) => (c.classId || c.id) === form.value.classId)
    const boundClassName = res?.className || res?.currentClassName || selectedClass?.displayName || '所选班组'
    alert(`🎉 大屏认领绑定成功！\n设备 [${res.deviceUuid || '大屏'}] 已成功绑定至 ${boundClassName}`)
    emit('paired-success')
  } catch (e: any) {
    alert(e.message || '配对认领失败，请核实配对码')
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  form.value.schoolId = props.currentUser?.schoolId || 1
  fetchClasses()
})
</script>

<style scoped>
.pair-view {
  padding-bottom: 20px;
}

.view-header {
  margin-bottom: 12px;
}

.header-title {
  font-size: 16px;
  font-weight: 700;
  color: #1e293b;
}

.tip-card {
  display: flex;
  align-items: flex-start;
  background: #f0fdf4;
  border-color: #bbf7d0;
}

.tip-icon {
  font-size: 24px;
  margin-right: 10px;
}

.tip-content {
  flex: 1;
}

.tip-title {
  font-size: 13px;
  font-weight: 700;
  color: #15803d;
  margin-bottom: 4px;
}

.tip-desc {
  font-size: 12px;
  color: #166534;
  line-height: 1.5;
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

.code-input-box {
  display: flex;
  justify-content: center;
}

.code-input {
  width: 100%;
  padding: 12px;
  font-size: 24px;
  font-family: Consolas, monospace;
  font-weight: 800;
  text-align: center;
  letter-spacing: 6px;
  border: 2px dashed #3b82f6;
  border-radius: 12px;
  background: #eff6ff;
  color: #1d4ed8;
  outline: none;
}

.form-select,
.form-input {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid #cbd5e1;
  border-radius: 10px;
  font-size: 14px;
  outline: none;
  background: #ffffff;
  box-sizing: border-box;
}

.pair-btn {
  width: 100%;
  padding: 13px;
  border-radius: 12px;
  background: #10b981;
  color: #ffffff;
  font-size: 15px;
  font-weight: 700;
  border: none;
  cursor: pointer;
  margin-top: 8px;
  box-shadow: 0 4px 6px -1px rgba(16, 185, 129, 0.3);
}
</style>
