<template>
  <div class="tenant-page">
    <!-- 顶部 SaaS 宏观运营指标看板 -->
    <el-row :gutter="20" class="stat-cards">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-title">合作入驻学校</div>
          <div class="stat-value color-blue">{{ tenants.length }} <span class="unit">所</span></div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-title">全网大屏装机总数</div>
          <div class="stat-value">{{ totalActiveDevices }} <span class="unit">台</span></div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card online-card">
          <div class="stat-title">全网实时在线大屏</div>
          <div class="stat-value color-green">
            {{ totalOnlineDevices }} <span class="unit">台</span>
            <span class="sub-rate">({{ onlineRate }})</span>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-title">平台总授权配额容量</div>
          <div class="stat-value color-orange">{{ totalQuota }} <span class="unit">台</span></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 租户管理主卡片 -->
    <el-card shadow="never" class="main-card">
      <template #header>
        <div class="card-header">
          <div>
            <span class="card-title">🏫 平台级学校租户与授权配额运营中台</span>
            <el-tag type="danger" effect="plain" class="ml-2">平台超级管理员专属</el-tag>
          </div>
          <div class="header-right">
            <el-button type="primary" :icon="Plus" @click="openCreateDialog">
              开通新学校租户
            </el-button>
            <el-button :icon="Refresh" link @click="fetchTenants">刷新</el-button>
          </div>
        </div>
      </template>

      <el-table :data="tenants" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="schoolName" label="学校全称" min-width="170">
          <template #default="{ row }">
            <div class="school-cell">
              <span class="school-icon">🎓</span>
              <span class="font-bold text-base">{{ row.schoolName }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="schoolCode" label="学校代码标识" width="140">
          <template #default="{ row }">
            <span class="font-mono">{{ row.schoolCode }}</span>
          </template>
        </el-table-column>

        <el-table-column prop="currentAcademicYear" label="运行学年" width="120">
          <template #default="{ row }">
            <el-tag type="info">{{ row.currentAcademicYear }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="大屏装机与配额" min-width="210">
          <template #default="{ row }">
            <div class="quota-cell">
              <div class="quota-text">
                <span>装机: <b>{{ row.activeDeviceCount || 0 }}</b> / {{ row.maxDeviceQuota }} 台</span>
                <span class="quota-percent">({{ Math.round(((row.activeDeviceCount || 0) / (row.maxDeviceQuota || 1)) * 100) }}%)</span>
              </div>
              <el-progress
                :percentage="Math.min(100, Math.round(((row.activeDeviceCount || 0) / (row.maxDeviceQuota || 1)) * 100))"
                :status="((row.activeDeviceCount || 0) >= row.maxDeviceQuota) ? 'exception' : 'primary'"
                :stroke-width="6"
                :show-text="false"
                style="margin: 4px 0"
              />
              <div class="online-status">
                <el-tag
                  size="small"
                  :type="(row.onlineDeviceCount || 0) > 0 ? 'success' : 'info'"
                  effect="light"
                >
                  {{ (row.onlineDeviceCount || 0) > 0 ? `🟢 在线 ${row.onlineDeviceCount} 台` : '⚪ 无设备在线' }}
                </el-tag>
              </div>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="expireAt" label="SaaS授权截止" width="160">
          <template #default="{ row }">
            <span class="text-sub">{{ formatTime(row.expireAt) }}</span>
          </template>
        </el-table-column>

        <el-table-column label="校管账号" min-width="150">
          <template #default="{ row }">
            <el-tag type="info" effect="plain" class="font-mono">
              {{ row.adminUsername || ('admin_' + row.schoolCode) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="status" label="租户服务状态" width="130">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              active-text="开通"
              inactive-text="冻结"
              @change="handleToggleStatus(row)"
            />
          </template>
        </el-table-column>

        <el-table-column label="操作" width="230" fixed="right">
          <template #default="{ row }">
            <el-button type="warning" link size="small" @click="handleImpersonate(row)">
              🏢 穿透管理
            </el-button>
            <el-button type="success" link size="small" @click="openRenewDialog(row)">
              续费
            </el-button>
            <el-button type="primary" link size="small" @click="openQuotaDialog(row)">
              调配额
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 开通新租户弹窗 -->
    <el-dialog v-model="createDialogVisible" title="开通新学校 SaaS 租户" width="520px">
      <el-form :model="createForm" label-width="110px">
        <el-form-item label="学校全称" required>
          <el-input v-model="createForm.schoolName" placeholder="如 育才实验中学" />
        </el-form-item>
        <el-form-item label="学校代号" required>
          <el-input v-model="createForm.schoolCode" placeholder="如 yucai_middle (英文字符)" />
        </el-form-item>
        <el-form-item label="管理员姓名" required>
          <el-input v-model="createForm.contactName" placeholder="如 李主任" />
        </el-form-item>
        <el-form-item label="管理员电话" required>
          <el-input v-model="createForm.contactPhone" placeholder="如 13911112222" />
        </el-form-item>
        <el-form-item label="大屏配额上限">
          <el-input-number v-model="createForm.maxDeviceQuota" :min="5" :max="500" />
        </el-form-item>
        <el-alert
          title="系统将自动为该学校生成校级管理员账号: admin_{学校代号}，初始密码: 123456。"
          type="info"
          :closable="false"
        />
      </el-form>
      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="submitCreate">确认开通</el-button>
      </template>
    </el-dialog>

    <!-- 调整配额弹窗 -->
    <el-dialog v-model="quotaDialogVisible" title="调整学校大屏授权配额" width="400px">
      <el-form label-width="110px">
        <el-form-item label="学校名称">
          <el-input :value="currentSchool?.schoolName" disabled />
        </el-form-item>
        <el-form-item label="大屏配额上限">
          <el-input-number v-model="newQuota" :min="1" :max="1000" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="quotaDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="updatingQuota" @click="submitUpdateQuota">保存配额</el-button>
      </template>
    </el-dialog>

    <!-- 续费授权弹窗 -->
    <el-dialog v-model="renewDialogVisible" title="⏳ 学校 SaaS 授权续费" width="460px">
      <el-form label-width="110px">
        <el-form-item label="学校名称">
          <el-input :value="currentSchool?.schoolName" disabled />
        </el-form-item>
        <el-form-item label="当前截止时间">
          <el-tag type="info" size="large">
            {{ formatTime(currentSchool?.expireAt) }}
          </el-tag>
        </el-form-item>
        <el-form-item label="快捷续费年限">
          <el-radio-group v-model="renewYears" @change="calculateRenewDate">
            <el-radio-button :value="1">+1 年</el-radio-button>
            <el-radio-button :value="2">+2 年</el-radio-button>
            <el-radio-button :value="3">+3 年</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-alert
          :title="`续费后新授权截止时间将延至：${previewRenewDate}`"
          type="success"
          :closable="false"
          show-icon
        />
      </el-form>
      <template #footer>
        <el-button @click="renewDialogVisible = false">取消</el-button>
        <el-button type="success" :loading="renewing" @click="submitRenew">确认续费</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { Plus, Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { api } from '../../api'

const tenants = ref<any[]>([])
const loading = ref(false)
const creating = ref(false)
const updatingQuota = ref(false)
const createDialogVisible = ref(false)
const quotaDialogVisible = ref(false)
const currentSchool = ref<any>(null)
const newQuota = ref(50)

const totalActiveDevices = computed(() =>
  tenants.value.reduce((acc, t) => acc + (t.activeDeviceCount || 0), 0)
)
const totalOnlineDevices = computed(() =>
  tenants.value.reduce((acc, t) => acc + (t.onlineDeviceCount || 0), 0)
)
const totalQuota = computed(() =>
  tenants.value.reduce((acc, t) => acc + (t.maxDeviceQuota || 0), 0)
)
const onlineRate = computed(() => {
  if (totalActiveDevices.value === 0) return '0.0%'
  return ((totalOnlineDevices.value / totalActiveDevices.value) * 100).toFixed(1) + '%'
})

const createForm = ref({
  schoolName: '',
  schoolCode: '',
  contactName: '',
  contactPhone: '',
  maxDeviceQuota: 50
})

const fetchTenants = async () => {
  loading.value = true
  try {
    const res: any = await api.getTenants()
    tenants.value = res || []
  } catch (e: any) {
    ElMessage.error(e.message || '获取学校租户列表失败')
  } finally {
    loading.value = false
  }
}

const openCreateDialog = () => {
  createForm.value = {
    schoolName: '',
    schoolCode: '',
    contactName: '',
    contactPhone: '',
    maxDeviceQuota: 50
  }
  createDialogVisible.value = true
}

const submitCreate = async () => {
  if (!createForm.value.schoolName || !createForm.value.schoolCode) {
    ElMessage.warning('请填写学校全称与代码')
    return
  }

  creating.value = true
  try {
    await api.createTenant(createForm.value)
    ElMessage.success('🎉 新学校租户开通成功！')
    createDialogVisible.value = false
    fetchTenants()
  } catch (e: any) {
    ElMessage.error(e.message || '开通失败')
  } finally {
    creating.value = false
  }
}

const openQuotaDialog = (row: any) => {
  currentSchool.value = row
  newQuota.value = row.maxDeviceQuota || 50
  quotaDialogVisible.value = true
}

const submitUpdateQuota = async () => {
  if (!currentSchool.value) return
  updatingQuota.value = true
  try {
    await api.updateQuota(currentSchool.value.id, newQuota.value)
    ElMessage.success('配额上限已成功调整！')
    quotaDialogVisible.value = false
    fetchTenants()
  } catch (e: any) {
    ElMessage.error(e.message || '调整失败')
  } finally {
    updatingQuota.value = false
  }
}

const handleToggleStatus = async (row: any) => {
  try {
    await api.toggleSchoolStatus(row.id, row.status)
    ElMessage.success(row.status === 1 ? '学校租户已启用' : '学校租户已停用')
  } catch (e: any) {
    row.status = row.status === 1 ? 0 : 1
    ElMessage.error(e.message || '操作失败')
  }
}

const handleImpersonate = async (row: any) => {
  try {
    const res: any = await api.impersonateTenant(row.id)
    ElMessage.success(`🎉 已成功穿透进入【${row.schoolName}】管理控制台！`)
    window.dispatchEvent(new CustomEvent('switch_impersonate', { detail: res }))
  } catch (e: any) {
    ElMessage.error(e.message || '穿透管理失败')
  }
}

// 续费相关
const renewDialogVisible = ref(false)
const renewing = ref(false)
const renewYears = ref(1)
const previewRenewDate = ref('')

const calculateRenewDate = () => {
  if (!currentSchool.value) return
  let base = currentSchool.value.expireAt ? new Date(currentSchool.value.expireAt) : new Date()
  if (base.getTime() < Date.now()) {
    base = new Date()
  }
  const targetYear = base.getFullYear() + renewYears.value
  const m = String(base.getMonth() + 1).padStart(2, '0')
  const d = String(base.getDate()).padStart(2, '0')
  previewRenewDate.value = `${targetYear}-${m}-${d}`
}

const openRenewDialog = (row: any) => {
  currentSchool.value = row
  renewYears.value = 1
  calculateRenewDate()
  renewDialogVisible.value = true
}

const submitRenew = async () => {
  if (!currentSchool.value) return
  renewing.value = true
  try {
    await api.renewTenant(currentSchool.value.id, { years: renewYears.value })
    ElMessage.success('🎉 授权续费成功！')
    renewDialogVisible.value = false
    fetchTenants()
  } catch (e: any) {
    ElMessage.error(e.message || '续费失败')
  } finally {
    renewing.value = false
  }
}

const formatTime = (timeStr: string) => {
  if (!timeStr) return '-'
  return timeStr.replace('T', ' ').substring(0, 10)
}

onMounted(() => {
  fetchTenants()
})
</script>

<style scoped>
.tenant-page {
  display: flex;
  flex-direction: column;
}

.main-card {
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

.school-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.school-icon {
  font-size: 20px;
}

.font-mono {
  font-family: monospace;
}

.text-sub {
  color: #64748b;
  font-size: 13px;
}

/* 顶部宏观运营指标看板 */
.stat-cards {
  margin-bottom: 20px;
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
  font-size: 24px;
  font-weight: 800;
  color: #0f172a;
}

.stat-value .unit {
  font-size: 13px;
  font-weight: normal;
  color: #94a3b8;
}

.sub-rate {
  font-size: 13px;
  font-weight: 600;
  margin-left: 6px;
}

.color-blue {
  color: #3b82f6;
}

.color-green {
  color: #10b981;
}

.color-orange {
  color: #f59e0b;
}

/* 表格大屏装机与配额单元格 */
.quota-cell {
  display: flex;
  flex-direction: column;
}

.quota-text {
  display: flex;
  justify-content: space-between;
  font-size: 13px;
  color: #334155;
}

.quota-percent {
  color: #64748b;
  font-size: 12px;
}

.online-status {
  margin-top: 2px;
}
</style>
