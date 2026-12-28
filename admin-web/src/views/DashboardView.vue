<template>
  <div class="dashboard-page">
    <!-- 学校租户授权概览横幅（校级用户可见） -->
    <div v-if="currentUser?.schoolId" class="tenant-auth-banner">
      <div class="banner-left">
        <span class="banner-badge">🏫 租户授权状态</span>
        <span class="banner-item"><strong>所属学校：</strong>{{ currentSchoolName }}</span>
        <span class="banner-item"><strong>当前学年：</strong>{{ currentUser?.currentAcademicYear || '2026-2027' }}</span>
        <span class="banner-item"><strong>大屏配额：</strong>{{ devices.length }} / {{ currentUser?.maxDeviceQuota || 50 }} 台</span>
      </div>
      <div class="banner-right">
        <span class="expire-tip">SaaS 授权有效期：</span>
        <el-tag :type="authExpireStatus.type" effect="dark" size="large" round>
          {{ authExpireStatus.text }}
        </el-tag>
      </div>
    </div>

    <!-- 顶部数据看板卡片 -->
    <el-row :gutter="20" class="stat-cards">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-title">全校大屏总数</div>
          <div class="stat-value">{{ devices.length }} <span class="unit">间教室</span></div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card online-card">
          <div class="stat-title">实时在线大屏</div>
          <div class="stat-value color-green">{{ onlineCount }} <span class="unit">间</span></div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-title">离线设备</div>
          <div class="stat-value color-gray">{{ devices.length - onlineCount }} <span class="unit">间</span></div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-title">待配对新黑板</div>
          <div class="stat-value color-orange">{{ pendingPairCount }} <span class="unit">台</span></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 主表格卡片 -->
    <el-card shadow="never" class="table-card">
      <template #header>
        <div class="card-header">
          <div class="header-left">
            <span class="card-title">全校教室大屏实时监控矩阵</span>
            <el-tag type="success" effect="plain" round class="ml-2">{{ currentSchoolName }}</el-tag>
          </div>
          <div class="header-right">
            <el-switch
              v-model="autoRefresh"
              active-text="每10秒自动刷新"
              @change="toggleAutoRefresh"
              class="mr-4"
            />
            <el-button type="primary" :icon="Refresh" @click="fetchDevices" :loading="loading">
              刷新状态
            </el-button>
          </div>
        </div>
      </template>

      <el-table :data="devices" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="roomName" label="物理教室位置" min-width="190">
          <template #default="{ row }">
            <div class="room-cell">
              <span class="room-icon">🏫</span>
              <span class="font-bold">{{ row.roomName || '未命名位置' }}</span>
              <el-tooltip content="快速规范/修改位置名称" placement="top">
                <el-button
                  link
                  type="primary"
                  size="small"
                  :icon="EditPen"
                  @click="openRenameDialog(row)"
                  class="ml-1"
                />
              </el-tooltip>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="currentClassName" label="当前入驻班级" min-width="140">
          <template #default="{ row }">
            <el-tag v-if="row.currentClassName" type="primary" size="large">
              {{ row.currentClassName }}
            </el-tag>
            <el-tag v-else type="info" size="large" effect="plain">
              未绑定班级
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="deviceType" label="终端系统" width="120">
          <template #default="{ row }">
            <el-tag :type="row.deviceType === 'WINDOWS' ? 'primary' : 'success'" size="small">
              {{ row.deviceType }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="isOnline" label="通信长连接状态" width="160">
          <template #default="{ row }">
            <div class="status-cell">
              <span class="pulse-dot" :class="row.isOnline === 1 ? 'online' : 'offline'"></span>
              <span>{{ row.isOnline === 1 ? 'WebSocket 在线' : '离线断连' }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="pairCode" label="6位免配置配对码" width="180">
          <template #default="{ row }">
            <div v-if="row.pairCode && !row.currentClassId" class="pair-code-container">
              <span class="pair-code-badge">{{ row.pairCode }}</span>
              <el-button
                link
                type="primary"
                size="small"
                @click="handleRefreshPairCode(row.deviceUuid)"
                class="ml-2"
              >
                刷新
              </el-button>
            </div>
            <span v-else class="text-sub">已完成绑定守护</span>
          </template>
        </el-table-column>

        <el-table-column prop="deviceUuid" label="硬件 UUID" min-width="180">
          <template #default="{ row }">
            <el-tooltip :content="row.deviceUuid" placement="top">
              <span class="uuid-text">{{ row.deviceUuid }}</span>
            </el-tooltip>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="openRenameDialog(row)">
              改位置
            </el-button>
            <el-button type="warning" link size="small" @click="openPairDialog(row)">
              调迁换绑
            </el-button>
            <el-button type="danger" link size="small" @click="openUnbindDialog(row)">
              解绑闲置
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 快捷修改/规范物理教室位置弹窗 -->
    <el-dialog v-model="renameDialogVisible" title="规范 / 修改大屏物理教室位置" width="500px">
      <el-alert
        title="提示：修改后将实时通过 WebSocket 推送至大屏端，大屏配置与托盘悬浮即刻同步更新。"
        type="info"
        :closable="false"
        show-icon
        class="mb-3"
      />
      <el-form :model="renameForm" label-width="110px" class="mt-2">
        <el-form-item label="设备硬件 UUID">
          <el-input v-model="renameForm.deviceUuid" disabled />
        </el-form-item>
        <el-form-item label="当前入驻班级">
          <el-tag type="success" size="large">{{ renameForm.className || '未绑定班级' }}</el-tag>
        </el-form-item>
        <el-form-item label="物理教室位置" required>
          <el-autocomplete
            v-model="renameForm.roomName"
            :fetch-suggestions="queryRoomSuggestions"
            placeholder="输入或从联想列表中选择规范格式"
            style="width: 100%"
            clearable
          >
            <template #default="{ item }">
              <div class="suggestion-item">
                <span class="suggestion-name">{{ item.value }}</span>
                <span class="suggestion-tag">{{ item.type }}</span>
              </div>
            </template>
          </el-autocomplete>
          <div class="quick-tags mt-2">
            <span class="text-xs text-sub mr-1">快捷词条：</span>
            <el-tag
              v-for="tag in commonRoomPrefixes"
              :key="tag"
              size="small"
              class="quick-tag"
              @click="appendRoomPrefix(tag)"
            >
              + {{ tag }}
            </el-tag>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="renameDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="renaming" @click="submitRename">保存并同步大屏</el-button>
      </template>
    </el-dialog>

    <!-- 调迁/换绑弹窗 -->
    <el-dialog v-model="pairDialogVisible" title="大屏物理教室调迁与班级换绑" width="480px">
      <el-form :model="pairForm" label-width="100px">
        <el-form-item label="设备 UUID">
          <el-input v-model="pairForm.deviceUuid" disabled />
        </el-form-item>
        <el-form-item label="物理教室名">
          <el-autocomplete
            v-model="pairForm.roomName"
            :fetch-suggestions="queryRoomSuggestions"
            placeholder="如 逸夫楼-三层-302教室"
            style="width: 100%"
            clearable
          >
            <template #default="{ item }">
              <div class="suggestion-item">
                <span class="suggestion-name">{{ item.value }}</span>
                <span class="suggestion-tag">{{ item.type }}</span>
              </div>
            </template>
          </el-autocomplete>
        </el-form-item>
        <el-form-item label="目标入驻班级">
          <el-select v-model="pairForm.classId" placeholder="选择入驻班级" style="width: 100%">
            <el-option
              v-for="c in classOptions"
              :key="c.id"
              :label="c.displayName"
              :value="c.id"
            />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="pairDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="pairing" @click="submitPair">确认调迁换绑</el-button>
      </template>
    </el-dialog>

    <!-- 大屏解绑与退役闲置防呆确认弹窗 -->
    <el-dialog
      v-model="unbindDialogVisible"
      title="⚠️ 大屏设备解绑与退役闲置（防呆确认）"
      width="560px"
      :close-on-click-modal="false"
    >
      <div class="unbind-dialog-body">
        <el-alert
          title="高危警告：解绑后该设备将立即脱离本校大屏监控矩阵，不再接收任何班级通知与全校应急广播！"
          type="error"
          :closable="false"
          show-icon
          class="mb-3"
        />

        <div class="unbind-info-card">
          <div class="info-row">
            <span class="info-label">待解绑教室位置：</span>
            <span class="info-val font-bold text-danger">{{ currentUnbindDevice?.roomName || '未命名位置' }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">当前入驻班级：</span>
            <span class="info-val font-bold">{{ currentUnbindDevice?.currentClassName || '未绑定班级' }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">硬件 UUID：</span>
            <span class="info-val font-mono">{{ currentUnbindDevice?.deviceUuid }}</span>
          </div>
          <div class="info-row">
            <span class="info-label">配额释放预期：</span>
            <span class="info-val text-success font-bold">解绑后立即释放 1 台学校大屏装机配额</span>
          </div>
        </div>

        <div class="fool-proof-box mt-3">
          <div class="prompt-text">
            为防止误操作造成教室大屏失联，请在下方输入物理教室位置名称
            <strong class="target-name">【{{ currentUnbindDevice?.roomName || '未命名位置' }}】</strong> 确认：
          </div>
          <el-input
            v-model="confirmRoomNameInput"
            :placeholder="'请输入完整名称：' + (currentUnbindDevice?.roomName || '')"
            clearable
            class="mt-2"
          />
        </div>
      </div>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="unbindDialogVisible = false">取消放弃</el-button>
          <el-button
            type="danger"
            :disabled="!isUnbindInputValid"
            :loading="unbinding"
            @click="handleConfirmUnbind"
          >
            确认解绑并释放额度
          </el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, computed } from 'vue'
import { Refresh, EditPen } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { api } from '../api'

const currentUser = ref<any>(JSON.parse(localStorage.getItem('campus_user') || '{}'))
const currentSchoolId = computed(() => currentUser.value?.schoolId || 1)
const currentSchoolName = computed(() => currentUser.value?.schoolName || '当前学校')

const authExpireStatus = computed(() => {
  if (!currentUser.value?.expireAt) {
    return { type: 'info', text: '永久授权' }
  }
  const dateStr = currentUser.value.expireAt.substring(0, 10)
  const expireDate = new Date(currentUser.value.expireAt)
  const now = new Date()
  const diffDays = Math.ceil((expireDate.getTime() - now.getTime()) / (1000 * 3600 * 24))
  if (diffDays < 0) {
    return { type: 'danger', text: `${dateStr}（已到期，请联系平台续费）` }
  } else if (diffDays <= 30) {
    return { type: 'warning', text: `${dateStr}（即将到期，剩余 ${diffDays} 天）` }
  } else {
    return { type: 'success', text: `${dateStr}（正常服务中，剩余 ${diffDays} 天）` }
  }
})

const devices = ref<any[]>([])
const classOptions = ref<any[]>([])
const loading = ref(false)
const pairing = ref(false)
const renaming = ref(false)
const autoRefresh = ref(false)
let timer: any = null

const renameDialogVisible = ref(false)
const renameForm = ref({
  deviceUuid: '',
  roomName: '',
  className: '',
  classId: null as any
})

const commonRoomPrefixes = ref([
  '逸夫楼-',
  '科技楼-',
  '东教学楼-',
  '西教学楼-',
  '知行楼-',
  '-标准教室',
  '-多媒体机房',
  '-阶梯报告厅'
])

const pairDialogVisible = ref(false)
const pairForm = ref({
  deviceUuid: '',
  pairCode: '',
  roomName: '',
  classId: null as any
})

const onlineCount = computed(() => devices.value.filter((d) => d.isOnline === 1).length)
const pendingPairCount = computed(
  () => devices.value.filter((d) => d.pairCode && !d.currentClassId).length
)

const fetchDevices = async () => {
  loading.value = true
  try {
    const res: any = await api.getDevices(currentSchoolId.value)
    devices.value = res || []
  } catch (e: any) {
    ElMessage.error(e.message || '获取大屏列表失败')
  } finally {
    loading.value = false
  }
}

const fetchClasses = async () => {
  try {
    const res: any = await api.getClasses(currentSchoolId.value)
    classOptions.value = res || []
  } catch (e: any) {
    console.error(e)
  }
}

const handleRefreshPairCode = async (uuid: string) => {
  try {
    const res: any = await api.refreshPairCode(uuid)
    ElMessage.success(`新配对码生成成功: ${res.pairCode}`)
    fetchDevices()
  } catch (e: any) {
    ElMessage.error(e.message || '刷新配对码失败')
  }
}

const openPairDialog = (row: any) => {
  pairForm.value = {
    deviceUuid: row.deviceUuid,
    pairCode: '',
    roomName: row.roomName,
    classId: row.currentClassId
  }
  pairDialogVisible.value = true
}

const openRenameDialog = (row: any) => {
  renameForm.value = {
    deviceUuid: row.deviceUuid,
    roomName: row.roomName || '',
    className: row.currentClassName || row.className || '',
    classId: row.currentClassId || null
  }
  renameDialogVisible.value = true
}

const appendRoomPrefix = (text: string) => {
  if (text.startsWith('-')) {
    renameForm.value.roomName = (renameForm.value.roomName || '') + text.substring(1)
  } else {
    renameForm.value.roomName = text + (renameForm.value.roomName || '')
  }
}

const queryRoomSuggestions = (queryString: string, cb: (results: any[]) => void) => {
  const existingNames = Array.from(
    new Set(
      devices.value
        .map((d: any) => d.roomName)
        .filter((name: string) => !!name && name.trim().length > 0)
    )
  )

  const defaultTemplates = [
    '主教学楼-一层-101教室',
    '东教学楼-二层-201教室',
    '东楼-五层-南侧-504',
    '西教学楼-三层-301教室',
    '科技楼-三层-302多媒体',
    '知行楼-四层-计算机机房',
    '艺体楼-二层-合唱排练厅',
    '综合楼-一层-学术报告厅'
  ]

  const allSuggestions = Array.from(new Set([...existingNames, ...defaultTemplates])).map(
    (val: string) => ({
      value: val,
      type: existingNames.includes(val) ? '全校在用' : '规范范例'
    })
  )

  const results = queryString
    ? allSuggestions.filter((item: any) =>
        item.value.toLowerCase().includes(queryString.toLowerCase())
      )
    : allSuggestions
  cb(results)
}

const submitRename = async () => {
  if (!renameForm.value.roomName || !renameForm.value.roomName.trim()) {
    ElMessage.warning('请输入规范的物理教室位置名称')
    return
  }
  renaming.value = true
  try {
    await api.relocateDevice({
      schoolId: currentSchoolId.value,
      deviceUuid: renameForm.value.deviceUuid,
      roomName: renameForm.value.roomName.trim(),
      classId: renameForm.value.classId
    })
    ElMessage.success('🎉 物理教室位置规范修改成功，已实时同步至大屏客户端！')
    renameDialogVisible.value = false
    fetchDevices()
  } catch (e: any) {
    ElMessage.error(e.message || '修改失败')
  } finally {
    renaming.value = false
  }
}

const submitPair = async () => {
  if (!pairForm.value.roomName || !pairForm.value.classId) {
    ElMessage.warning('请填写物理教室名并选择班级')
    return
  }
  pairing.value = true
  try {
    await api.relocateDevice({
      schoolId: currentSchoolId.value,
      deviceUuid: pairForm.value.deviceUuid,
      roomName: pairForm.value.roomName,
      classId: pairForm.value.classId
    })
    ElMessage.success('🎉 大屏设备物理教室调迁与班级换绑成功！')
    pairDialogVisible.value = false
    fetchDevices()
  } catch (e: any) {
    ElMessage.error(e.message || '换绑失败')
  } finally {
    pairing.value = false
  }
}

const toggleAutoRefresh = (val: boolean) => {
  if (val) {
    timer = setInterval(fetchDevices, 10000)
  } else if (timer) {
    clearInterval(timer)
    timer = null
  }
}

// ----------------- 大屏解绑与退役闲置防呆逻辑 -----------------
const unbindDialogVisible = ref(false)
const currentUnbindDevice = ref<any>(null)
const confirmRoomNameInput = ref('')
const unbinding = ref(false)

const isUnbindInputValid = computed(() => {
  if (!currentUnbindDevice.value) return false
  const target = (currentUnbindDevice.value.roomName || '未命名位置').trim()
  return confirmRoomNameInput.value.trim() === target
})

const openUnbindDialog = (row: any) => {
  currentUnbindDevice.value = row
  confirmRoomNameInput.value = ''
  unbindDialogVisible.value = true
}

const handleConfirmUnbind = async () => {
  if (!currentUnbindDevice.value || !isUnbindInputValid.value) return
  unbinding.value = true
  try {
    await api.unbindDevice({
      schoolId: currentSchoolId.value,
      deviceUuid: currentUnbindDevice.value.deviceUuid
    })
    ElMessage.success('🎉 设备已成功从本校解绑并置为闲置，已释放 1 台学校大屏配额！')
    unbindDialogVisible.value = false
    fetchDevices()
  } catch (e: any) {
    ElMessage.error(e.message || '解绑失败')
  } finally {
    unbinding.value = false
  }
}

onMounted(() => {
  fetchDevices()
  fetchClasses()
})

onUnmounted(() => {
  if (timer) clearInterval(timer)
})
</script>

<style scoped>
.dashboard-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.stat-cards {
  margin-bottom: 5px;
}

.stat-card {
  border-radius: 12px;
  border: 1px solid #e2e8f0;
}

.stat-title {
  font-size: 13px;
  color: #64748b;
  margin-bottom: 8px;
}

.stat-value {
  font-size: 26px;
  font-weight: 800;
  color: #0f172a;
}

.stat-value .unit {
  font-size: 13px;
  font-weight: normal;
  color: #94a3b8;
}

.color-green {
  color: #10b981;
}

.color-gray {
  color: #64748b;
}

.color-orange {
  color: #f59e0b;
}

.table-card {
  border-radius: 12px;
  border: 1px solid #e2e8f0;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  font-size: 16px;
  font-weight: 700;
  color: #1e293b;
}

.room-cell {
  display: flex;
  align-items: center;
  gap: 6px;
}

.room-icon {
  font-size: 16px;
}

.status-cell {
  display: flex;
  align-items: center;
}

.uuid-text {
  font-family: monospace;
  color: #64748b;
  font-size: 12px;
}

.text-sub {
  color: #94a3b8;
  font-size: 13px;
}

.suggestion-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  width: 100%;
}

.suggestion-name {
  font-size: 13px;
  color: #1e293b;
}

.suggestion-tag {
  font-size: 11px;
  color: #64748b;
  background: #f1f5f9;
  padding: 1px 6px;
  border-radius: 4px;
}

.quick-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
}

.quick-tag {
  cursor: pointer;
  user-select: none;
  transition: all 0.2s;
}

.quick-tag:hover {
  opacity: 0.8;
  transform: translateY(-1px);
}

.tenant-auth-banner {
  background: linear-gradient(135deg, #1e293b 0%, #0f172a 100%);
  border-radius: 12px;
  padding: 14px 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: #f1f5f9;
  box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1);
  border-left: 4px solid #10b981;
}

.banner-left {
  display: flex;
  align-items: center;
  gap: 18px;
  font-size: 13px;
  flex-wrap: wrap;
}

.banner-badge {
  background: rgba(16, 185, 129, 0.2);
  color: #34d399;
  padding: 4px 10px;
  border-radius: 20px;
  font-weight: 700;
  font-size: 12px;
}

.banner-item strong {
  color: #94a3b8;
  font-weight: normal;
}

.banner-right {
  display: flex;
  align-items: center;
  gap: 10px;
}

.expire-tip {
  font-size: 13px;
  color: #94a3b8;
}

.unbind-info-card {
  background: #f8fafc;
  border-radius: 8px;
  padding: 12px 16px;
  border: 1px solid #e2e8f0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.info-row {
  display: flex;
  align-items: center;
  font-size: 13px;
}
.info-label {
  width: 130px;
  color: #64748b;
}
.info-val {
  color: #1e293b;
}
.text-danger {
  color: #ef4444;
}
.text-success {
  color: #10b981;
}
.font-bold {
  font-weight: 700;
}
.font-mono {
  font-family: monospace;
}
.fool-proof-box {
  background: #fff1f2;
  border: 1px solid #fecdd3;
  border-radius: 8px;
  padding: 14px;
}
.prompt-text {
  font-size: 13px;
  color: #9f1239;
  line-height: 1.5;
}
.target-name {
  color: #e11d48;
}
</style>
