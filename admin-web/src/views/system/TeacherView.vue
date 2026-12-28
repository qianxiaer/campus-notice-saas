<template>
  <div class="teacher-page">
    <el-card shadow="never" class="main-card">
      <template #header>
        <div class="card-header">
          <div>
            <span class="card-title">👨‍🏫 教师团队管理与发信准入审计</span>
            <el-tag type="info" class="ml-2">严格准入机制 · 实名责任可追溯</el-tag>
          </div>
          <div class="header-right">
            <el-button type="primary" :icon="Plus" @click="openCreateDialog">
              开通新教师账号
            </el-button>
            <el-button :icon="Refresh" link @click="fetchTeachers">刷新</el-button>
          </div>
        </div>
      </template>

      <el-table :data="teachers" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="teacherNo" label="教师工号" width="130">
          <template #default="{ row }">
            <span class="font-mono font-bold">{{ row.teacherNo || '未分配' }}</span>
          </template>
        </el-table-column>

        <el-table-column prop="realName" label="教师姓名" min-width="120">
          <template #default="{ row }">
            <span class="font-bold text-base">{{ row.realName }}</span>
          </template>
        </el-table-column>

        <el-table-column prop="username" label="登录账号" min-width="130">
          <template #default="{ row }">
            <span class="text-sub">{{ row.username }}</span>
          </template>
        </el-table-column>

        <el-table-column prop="mobile" label="手机号码" width="140">
          <template #default="{ row }">
            <span>{{ row.mobile }}</span>
          </template>
        </el-table-column>

        <el-table-column prop="subject" label="任教学科" width="120">
          <template #default="{ row }">
            <el-tag effect="light">{{ row.subject || '通用学科' }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="任教班级" min-width="180">
          <template #default="{ row }">
            <div v-if="row.assignedClassNames && row.assignedClassNames.length > 0">
              <el-tag
                v-for="name in row.assignedClassNames"
                :key="name"
                size="small"
                type="success"
                effect="plain"
                style="margin-right: 4px; margin-bottom: 4px;"
              >
                {{ name }}
              </el-tag>
            </div>
            <span v-else style="color: #94a3b8; font-size: 12px;">暂未分配班级</span>
          </template>
        </el-table-column>

        <el-table-column prop="status" label="账号状态" width="130">
          <template #default="{ row }">
            <el-switch
              v-model="row.status"
              :active-value="1"
              :inactive-value="0"
              active-text="正常"
              inactive-text="冻结"
              @change="handleStatusChange(row)"
            />
          </template>
        </el-table-column>

        <el-table-column label="操作" width="280" fixed="right">
          <template #default="{ row }">
            <el-button type="success" link size="small" @click="openAssignDialog(row)">
              分配班级
            </el-button>
            <el-button type="primary" link size="small" @click="viewTeacherHistory(row)">
              发信追溯
            </el-button>
            <el-button type="warning" link size="small" @click="handleResetPassword(row)">
              重置密码
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 开通教师账号弹窗 -->
    <el-dialog v-model="createDialogVisible" title="开通新教师实名教学账号" width="480px">
      <el-form :model="createForm" label-width="90px">
        <el-form-item label="教师工号" required>
          <el-input v-model="createForm.teacherNo" placeholder="如 T202609" />
        </el-form-item>
        <el-form-item label="真实姓名" required>
          <el-input v-model="createForm.realName" placeholder="如 王晓明" />
        </el-form-item>
        <el-form-item label="登录账号" required>
          <el-input v-model="createForm.username" placeholder="如 tea_wangxm (用于PC与小程序登录)" />
        </el-form-item>
        <el-form-item label="手机号码" required>
          <el-input v-model="createForm.mobile" placeholder="如 13800000008" />
        </el-form-item>
        <el-form-item label="任教学科">
          <el-select v-model="createForm.subject" placeholder="选择任教学科" style="width: 100%">
            <el-option
              v-for="s in subjectOptions"
              :key="s.dictValue"
              :label="s.dictLabel"
              :value="s.dictLabel"
            />
          </el-select>
        </el-form-item>
        <el-alert
          title="新建账号初始密码统一为 123456，开户后即可通过微信小程序扫码发信。"
          type="info"
          :closable="false"
        />
      </el-form>
      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="submitCreate">确认开通</el-button>
      </template>
    </el-dialog>

    <!-- 教师任教班级分配弹窗 -->
    <el-dialog v-model="assignDialogVisible" :title="`为【${currentTeacher?.realName || ''}】分配任教班级`" width="560px">
      <div v-loading="assignLoading">
        <el-alert
          title="勾选分配后，教师可在教师端/移动端针对所选班级定向投送信件与通知。"
          type="info"
          :closable="false"
          style="margin-bottom: 12px;"
        />
        <div v-if="allClasses.length > 0" style="max-height: 360px; overflow-y: auto; padding: 4px 0;">
          <el-checkbox-group v-model="selectedClassIds">
            <el-row :gutter="12">
              <el-col :span="12" v-for="cls in allClasses" :key="cls.id" style="margin-bottom: 8px;">
                <el-checkbox :label="cls.id" border style="width: 100%; margin-right: 0;">
                  {{ cls.displayName || (cls.gradeLevel + '年级' + cls.classNum + '班') }}
                </el-checkbox>
              </el-col>
            </el-row>
          </el-checkbox-group>
        </div>
        <el-empty v-else description="本校暂未录入学年班级，请先前往【学年班级管理】添加班级" />
      </div>
      <template #footer>
        <el-button @click="assignDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingAssign" :disabled="allClasses.length === 0" @click="submitAssignClasses">
          保存分配
        </el-button>
      </template>
    </el-dialog>

    <!-- 教师发信流水穿透追溯抽屉 -->
    <el-drawer v-model="historyDrawerVisible" :title="currentTeacherTitle" size="550px">
      <el-timeline v-if="teacherHistory.length > 0">
        <el-timeline-item
          v-for="item in teacherHistory"
          :key="item.id"
          :timestamp="item.createdAt"
          placement="top"
        >
          <el-card shadow="hover">
            <div class="history-item-header">
              <el-tag size="small">{{ item.noticeType }}</el-tag>
              <el-tag size="small" type="success">
                {{ item.displayedCount }} / {{ item.totalAckCount }} 间已展示
              </el-tag>
            </div>
            <p class="history-content mt-2">{{ item.content }}</p>
          </el-card>
        </el-timeline-item>
      </el-timeline>
      <el-empty v-else description="该教师暂无历史发信记录" />
    </el-drawer>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { Plus, Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../../api'

const currentUser = ref<any>(JSON.parse(localStorage.getItem('campus_user') || '{}'))
const teachers = ref<any[]>([])
const loading = ref(false)
const creating = ref(false)
const createDialogVisible = ref(false)
const historyDrawerVisible = ref(false)
const subjectOptions = ref<any[]>([])
const teacherHistory = ref<any[]>([])
const currentTeacherTitle = ref('')

// 分配班级相关状态
const assignDialogVisible = ref(false)
const assignLoading = ref(false)
const savingAssign = ref(false)
const currentTeacher = ref<any>(null)
const selectedClassIds = ref<number[]>([])
const allClasses = ref<any[]>([])

const createForm = ref({
  teacherNo: '',
  realName: '',
  username: '',
  mobile: '',
  subject: '语文'
})

const fetchTeachers = async () => {
  loading.value = true
  try {
    const schoolId = currentUser.value?.schoolId
    const res: any = await api.getTeachers(schoolId)
    teachers.value = res || []
  } catch (e: any) {
    ElMessage.error(e.message || '获取教师列表失败')
  } finally {
    loading.value = false
  }
}

const fetchSubjects = async () => {
  try {
    const res: any = await api.getDictData('teacher_subject')
    subjectOptions.value = res || []
  } catch {}
}

const fetchAllClasses = async () => {
  try {
    const schoolId = currentUser.value?.schoolId || 1
    const res: any = await api.getClasses(schoolId)
    allClasses.value = res || []
  } catch (e: any) {
    console.error('获取班级列表失败', e)
  }
}

const openCreateDialog = () => {
  createForm.value = {
    teacherNo: 'T' + Math.floor(Math.random() * 90000 + 10000),
    realName: '',
    username: '',
    mobile: '',
    subject: '语文'
  }
  createDialogVisible.value = true
}

const submitCreate = async () => {
  if (!createForm.value.realName || !createForm.value.username || !createForm.value.mobile) {
    ElMessage.warning('请补全教师姓名、登录账号与手机号')
    return
  }

  creating.value = true
  try {
    await api.createTeacher({
      ...createForm.value,
      schoolId: currentUser.value?.schoolId
    })
    ElMessage.success('🎉 教师账号开通成功！初始密码 123456')
    createDialogVisible.value = false
    fetchTeachers()
  } catch (e: any) {
    ElMessage.error(e.message || '开户失败')
  } finally {
    creating.value = false
  }
}

const openAssignDialog = async (row: any) => {
  currentTeacher.value = row
  selectedClassIds.value = []
  assignDialogVisible.value = true
  assignLoading.value = true
  try {
    await fetchAllClasses()
    const assignedIds: any = await api.getTeacherClasses(row.id)
    selectedClassIds.value = assignedIds || []
  } catch (e: any) {
    ElMessage.error(e.message || '加载教师已分配班级失败')
  } finally {
    assignLoading.value = false
  }
}

const submitAssignClasses = async () => {
  if (!currentTeacher.value) return
  savingAssign.value = true
  try {
    await api.assignTeacherClasses(currentTeacher.value.id, selectedClassIds.value)
    ElMessage.success(`✅ 已成功更新【${currentTeacher.value.realName}】的任教班级`)
    assignDialogVisible.value = false
    fetchTeachers()
  } catch (e: any) {
    ElMessage.error(e.message || '保存任教班级失败')
  } finally {
    savingAssign.value = false
  }
}

const handleStatusChange = async (row: any) => {
  try {
    await api.toggleUserStatus(row.id, row.status)
    ElMessage.success(row.status === 1 ? '已启用该教师账号' : '已冻结该教师发信权限')
  } catch (e: any) {
    row.status = row.status === 1 ? 0 : 1
    ElMessage.error(e.message || '操作失败')
  }
}

const handleResetPassword = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确定要将【${row.realName}】的密码重置为 123456 吗？`, '重置密码', {
      type: 'warning'
    })
    await api.resetPassword(row.id)
    ElMessage.success('密码已成功重置为 123456')
  } catch {}
}

const viewTeacherHistory = async (row: any) => {
  currentTeacherTitle.value = `【${row.realName} · ${row.teacherNo}】历史发信审计流水`
  try {
    const schoolId = currentUser.value?.schoolId || 1
    const res: any = await api.getNoticeHistory(row.id, schoolId)
    teacherHistory.value = res || []
    historyDrawerVisible.value = true
  } catch (e: any) {
    ElMessage.error(e.message || '获取发信记录失败')
  }
}

onMounted(() => {
  fetchTeachers()
  fetchSubjects()
})
</script>

<style scoped>
.teacher-page {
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

.font-mono {
  font-family: monospace;
}

.text-sub {
  color: #64748b;
  font-size: 13px;
}

.history-item-header {
  display: flex;
  justify-content: space-between;
  margin-bottom: 6px;
}

.history-content {
  font-size: 13px;
  color: #334155;
  line-height: 1.5;
}
</style>
