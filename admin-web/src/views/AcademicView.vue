<template>
  <div class="academic-page">
    <!-- 顶部控制台卡片 -->
    <el-card shadow="never" class="upgrade-hero-card">
      <div class="hero-content">
        <div class="hero-left">
          <div class="hero-tag">🏫 校园组织中枢 · 当前运行：{{ currentAcademicYearText }}学年</div>
          <h2 class="hero-title">学年班级档案与升学轮转</h2>
          <p class="hero-desc">
            大屏硬件设备挂载『物理空间位置』，按学期映射『逻辑班级』。在此维护全校在读班级档案，
            或在每年秋季开学时使用<b>一键升学引擎</b>，实现全校班级平滑升入高年级、毕业归档与大屏自动释放！
          </p>
        </div>
        <div class="hero-right">
          <!-- 超管切换学校 -->
          <div v-if="isSuperAdmin" class="school-selector-box">
            <span class="selector-label">当前维护学校：</span>
            <el-select
              v-model="currentSchoolId"
              placeholder="请选择学校"
              style="width: 220px"
              @change="fetchClasses"
            >
              <el-option
                v-for="s in schoolList"
                :key="s.id"
                :label="s.schoolName"
                :value="s.id"
              />
            </el-select>
          </div>

          <div class="action-buttons">
            <el-button
              type="primary"
              size="large"
              round
              :icon="Plus"
              @click="openCreateDialog"
            >
              录入单个班级
            </el-button>
            <el-button
              type="success"
              size="large"
              round
              :icon="MagicStick"
              @click="openBatchInitDialog"
            >
              ⚡ 批量快速生成班级
            </el-button>
            <el-button
              type="warning"
              size="large"
              round
              :icon="Promotion"
              @click="openUpgradeDialog"
            >
              执行新学年升学
            </el-button>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 在读班级列表卡片 -->
    <el-card shadow="never" class="class-card">
      <template #header>
        <div class="card-header">
          <div class="header-left-title">
            <span class="card-title">📚 全校在读逻辑班级名录</span>
            <el-tag type="info" round class="ml-2">共 {{ classes.length }} 个在读班级</el-tag>
          </div>
          <div class="header-actions">
            <el-input
              v-model="searchKeyword"
              placeholder="搜索班级名称..."
              clearable
              style="width: 200px"
              class="mr-2"
            />
            <el-button :icon="Refresh" link @click="fetchClasses">刷新列表</el-button>
          </div>
        </div>
      </template>

      <el-table :data="filteredClasses" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="gradeNum" label="当前年级" width="120" sortable>
          <template #default="{ row }">
            <el-tag effect="dark" :type="getGradeTagType(row.gradeNum)">
              {{ formatGradeName(row.gradeNum) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="classNum" label="班号" width="90" align="center">
          <template #default="{ row }">
            <el-tag type="info" effect="plain">{{ row.classNum }} 班</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="displayName" label="班级名称" min-width="180">
          <template #default="{ row }">
            <span class="font-bold text-base">{{ row.displayName }}</span>
          </template>
        </el-table-column>
        <el-table-column label="所属学年" width="140" align="center">
          <template #default>
            <el-tag type="info" effect="plain">{{ currentAcademicYearText }}学年</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="isGraduated" label="班级状态" width="130" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.isGraduated === 0" type="success">正常在读</el-tag>
            <el-tag v-else type="info">已归档</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEditDialog(row)">编辑</el-button>
            <el-popconfirm
              title="确定要删除该班级吗？若已被大屏绑定需先解绑。"
              confirm-button-text="删除"
              cancel-button-text="取消"
              confirm-button-type="danger"
              @confirm="handleDeleteClass(row.id)"
            >
              <template #reference>
                <el-button link type="danger" size="small">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>

      <el-empty
        v-if="!loading && classes.length === 0"
        description="当前学校暂无班级档案，点击上方【录入单个班级】或【⚡ 批量快速生成班级】即可一键创建！"
      >
        <el-button type="success" :icon="MagicStick" @click="openBatchInitDialog">
          立即一键生成班级
        </el-button>
      </el-empty>
    </el-card>

    <!-- 弹窗 1：新增 / 编辑班级 -->
    <el-dialog
      v-model="classDialogVisible"
      :title="isEditing ? '✏️ 编辑班级档案' : '➕ 录入新班级'"
      width="480px"
    >
      <el-form :model="classForm" label-width="100px">
        <el-form-item label="所属年级" required>
          <el-select v-model="classForm.gradeNum" placeholder="请选择年级" style="width: 100%" @change="autoFillDisplayName">
            <el-option :value="1" label="一年级" />
            <el-option :value="2" label="二年级" />
            <el-option :value="3" label="三年级" />
            <el-option :value="4" label="四年级" />
            <el-option :value="5" label="五年级" />
            <el-option :value="6" label="六年级" />
            <el-option :value="7" label="七年级 (初一)" />
            <el-option :value="8" label="八年级 (初二)" />
            <el-option :value="9" label="九年级 (初三)" />
            <el-option :value="10" label="高一年级" />
            <el-option :value="11" label="高二年级" />
            <el-option :value="12" label="高三年级" />
          </el-select>
        </el-form-item>

        <el-form-item label="班级序号" required>
          <el-input-number
            v-model="classForm.classNum"
            :min="1"
            :max="30"
            style="width: 100%"
            @change="autoFillDisplayName"
          />
        </el-form-item>

        <el-form-item label="班级全称">
          <el-input
            v-model="classForm.displayName"
            placeholder="如 六年级4班 / 实验创新班"
          />
          <span class="help-text">留空将自动根据年级与班号生成</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="classDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingClass" @click="handleSaveClass">
          {{ isEditing ? '保存修改' : '立即创建' }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 弹窗 2：批量快速初始化全校班级（支持按年级个性化配置） -->
    <el-dialog
      v-model="batchDialogVisible"
      title="⚡ 批量快速生成全校班级体系"
      width="640px"
      destroy-on-close
    >
      <div class="batch-body">
        <el-alert
          title="专为学校设计！支持根据不同年级分别配置班级数量（填 0 则跳过该年级，不会覆盖已有在读班级）。"
          type="info"
          show-icon
          :closable="false"
          class="mb-3"
        />

        <div class="batch-controls mb-3">
          <div class="controls-row">
            <div class="control-left">
              <span class="label-text">学制类型：</span>
              <el-radio-group v-model="batchForm.schoolType" size="small" @change="handleSchoolTypeChange">
                <el-radio-button value="PRIMARY">小学制 (1~6年级)</el-radio-button>
                <el-radio-button value="JUNIOR">初中制 (7~9年级)</el-radio-button>
                <el-radio-button value="SENIOR">高中制 (10~12年级)</el-radio-button>
              </el-radio-group>
            </div>
            <div class="control-right">
              <span class="label-tip">快捷统一填为：</span>
              <el-input-number v-model="batchForm.quickCount" :min="1" :max="20" size="small" style="width: 85px" />
              <el-button size="small" type="primary" plain @click="applyQuickCount">一键填充</el-button>
            </div>
          </div>
        </div>

        <el-table :data="batchForm.gradeConfigs" border size="small" max-height="320" style="width: 100%">
          <el-table-column prop="gradeName" label="目标年级" width="160" align="center">
            <template #default="{ row }">
              <span class="font-bold text-slate-800">{{ row.gradeName }}</span>
            </template>
          </el-table-column>
          <el-table-column label="该年级生成班级数 (填 0 跳过)" min-width="220" align="center">
            <template #default="{ row }">
              <div class="flex items-center justify-center gap-2">
                <el-input-number
                  v-model="row.classCount"
                  :min="0"
                  :max="30"
                  size="small"
                  style="width: 110px"
                />
                <span :class="row.classCount > 0 ? 'text-xs text-emerald-600 font-bold' : 'text-xs text-slate-400'">
                  {{ row.classCount > 0 ? `生成 1 ~ ${row.classCount} 班` : '默认不生成 (跳过)' }}
                </span>
              </div>
            </template>
          </el-table-column>
        </el-table>

        <div class="batch-summary mt-3">
          <el-tag type="success" size="large" effect="plain" class="w-full text-center">
            💡 预计共生成 / 校准 <strong>{{ totalBatchClassCount }}</strong> 个在读班级
          </el-tag>
        </div>
      </div>
      <template #footer>
        <el-button @click="batchDialogVisible = false">取消</el-button>
        <el-button
          type="success"
          :loading="batchIniting"
          :disabled="totalBatchClassCount <= 0"
          @click="handleConfirmBatchInit"
        >
          确认按明细批量生成
        </el-button>
      </template>
    </el-dialog>

    <!-- 弹窗 3：一键升学与学年归档弹窗（双重防误触） -->
    <el-dialog v-model="upgradeDialogVisible" title="🚨 新学年归档与轮转开启" width="560px" destroy-on-close>
      <div class="confirm-body">
        <el-alert
          title="严重高危提示：此操作将全校班级递增升年级、最高毕业年级自动归档释放大屏，并将全校教师历史任教关系归档封存！"
          type="error"
          show-icon
          :closable="false"
          class="mb-3"
        />
        <el-form :model="upgradeForm" label-width="110px">
          <el-form-item label="升入新学年" required>
            <el-input v-model="upgradeForm.newAcademicYear" placeholder="如 2027-2028" />
          </el-form-item>
          <el-form-item label="最高毕业年级" required>
            <el-input-number v-model="upgradeForm.graduationGrade" :min="1" :max="12" />
            <span class="help-text ml-2">小学通常为 6，初中 9，高中 12</span>
          </el-form-item>
        </el-form>

        <div class="safety-box">
          <el-checkbox v-model="upgradeRiskAccepted" class="safety-checkbox">
            我已知晓本操作将对全校班级升级、毕业班级归档并封存教师任教关系，操作不可逆。
          </el-checkbox>
        </div>
      </div>
      <template #footer>
        <el-button @click="upgradeDialogVisible = false">取消</el-button>
        <el-button
          type="danger"
          :loading="upgrading"
          :disabled="!upgradeRiskAccepted"
          @click="confirmUpgrade"
        >
          确认执行学年归档与轮转
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { Promotion, Refresh, Plus, MagicStick } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api'

// 用户与租户状态
const currentUser = ref<any>(null)
const isSuperAdmin = computed(() => currentUser.value?.role === 'SUPER_ADMIN')
const schoolList = ref<any[]>([])
const currentSchoolId = ref<number>(1)

const currentSchool = computed(() => {
  return schoolList.value.find((s) => s.id === currentSchoolId.value)
})

const currentAcademicYearText = computed(() => {
  return currentSchool.value?.currentAcademicYear || '2026-2027'
})

// 列表与搜索
const classes = ref<any[]>([])
const loading = ref(false)
const searchKeyword = ref('')

const filteredClasses = computed(() => {
  if (!searchKeyword.value.trim()) return classes.value
  const kw = searchKeyword.value.trim().toLowerCase()
  return classes.value.filter(
    (c) =>
      c.displayName.toLowerCase().includes(kw) ||
      String(c.gradeNum).includes(kw)
  )
})

// 单个班级录入与编辑
const classDialogVisible = ref(false)
const isEditing = ref(false)
const savingClass = ref(false)
const classForm = ref<{
  id?: number
  schoolId: number
  gradeNum: number
  classNum: number
  displayName: string
  enrollmentYear?: number
}>({
  schoolId: 1,
  gradeNum: 1,
  classNum: 1,
  displayName: '',
  enrollmentYear: new Date().getFullYear()
})

// 批量快速生成班级（按年级明细独立配置）
const batchDialogVisible = ref(false)
const batchIniting = ref(false)

interface GradeConfigItem {
  gradeNum: number
  gradeName: string
  classCount: number
}

const batchForm = ref({
  schoolId: 1,
  schoolType: 'PRIMARY',
  baseYear: new Date().getFullYear(),
  quickCount: 4,
  gradeConfigs: [] as GradeConfigItem[]
})

const initGradeConfigsByType = (type: string) => {
  let list: GradeConfigItem[] = []
  if (type === 'PRIMARY') {
    list = [
      { gradeNum: 1, gradeName: '一年级', classCount: 0 },
      { gradeNum: 2, gradeName: '二年级', classCount: 0 },
      { gradeNum: 3, gradeName: '三年级', classCount: 0 },
      { gradeNum: 4, gradeName: '四年级', classCount: 0 },
      { gradeNum: 5, gradeName: '五年级', classCount: 0 },
      { gradeNum: 6, gradeName: '六年级', classCount: 0 }
    ]
  } else if (type === 'JUNIOR') {
    list = [
      { gradeNum: 7, gradeName: '七年级 (初一)', classCount: 0 },
      { gradeNum: 8, gradeName: '八年级 (初二)', classCount: 0 },
      { gradeNum: 9, gradeName: '九年级 (初三)', classCount: 0 }
    ]
  } else if (type === 'SENIOR') {
    list = [
      { gradeNum: 10, gradeName: '高一年级', classCount: 0 },
      { gradeNum: 11, gradeName: '高二年级', classCount: 0 },
      { gradeNum: 12, gradeName: '高三年级', classCount: 0 }
    ]
  }
  batchForm.value.gradeConfigs = list
}

const handleSchoolTypeChange = (type: any) => {
  initGradeConfigsByType(String(type))
}

const applyQuickCount = () => {
  const count = batchForm.value.quickCount ?? 4
  batchForm.value.gradeConfigs.forEach((item) => {
    item.classCount = count
  })
}

const totalBatchClassCount = computed(() => {
  return batchForm.value.gradeConfigs.reduce((sum, item) => sum + (item.classCount || 0), 0)
})

// 一键升学与学年归档
const upgradeDialogVisible = ref(false)
const upgrading = ref(false)
const upgradeRiskAccepted = ref(false)
const upgradeForm = ref({
  schoolId: 1,
  newAcademicYear: '2028-2029',
  graduationGrade: 6
})

const formatGradeName = (grade: number) => {
  const map: Record<number, string> = {
    1: '一年级',
    2: '二年级',
    3: '三年级',
    4: '四年级',
    5: '五年级',
    6: '六年级',
    7: '七年级',
    8: '八年级',
    9: '九年级',
    10: '高一',
    11: '高二',
    12: '高三'
  }
  return map[grade] || `${grade}年级`
}

const getGradeTagType = (grade: number) => {
  if (grade === 6 || grade === 9 || grade === 12) return 'danger'
  if (grade === 1 || grade === 7 || grade === 10) return 'success'
  return 'primary'
}

const autoFillDisplayName = () => {
  if (!isEditing.value) {
    classForm.value.displayName = `${formatGradeName(classForm.value.gradeNum)}${classForm.value.classNum}班`
  }
}

const fetchClasses = async () => {
  loading.value = true
  try {
    const res: any = await api.getClasses(currentSchoolId.value)
    classes.value = res || []
  } catch (e: any) {
    ElMessage.error(e.message || '获取班级列表失败')
  } finally {
    loading.value = false
  }
}

// 打开单个新建
const openCreateDialog = () => {
  isEditing.value = false
  classForm.value = {
    schoolId: currentSchoolId.value,
    gradeNum: 1,
    classNum: 1,
    displayName: '一年级1班',
    enrollmentYear: new Date().getFullYear()
  }
  classDialogVisible.value = true
}

// 打开单个编辑
const openEditDialog = (row: any) => {
  isEditing.value = true
  classForm.value = {
    id: row.id,
    schoolId: row.schoolId,
    gradeNum: row.gradeNum,
    classNum: row.classNum,
    displayName: row.displayName,
    enrollmentYear: row.enrollmentYear
  }
  classDialogVisible.value = true
}

// 保存班级
const handleSaveClass = async () => {
  if (!classForm.value.displayName.trim()) {
    autoFillDisplayName()
  }
  savingClass.value = true
  try {
    if (isEditing.value) {
      await api.updateClass(classForm.value)
      ElMessage.success('班级更新成功')
    } else {
      await api.createClass(classForm.value)
      ElMessage.success('班级创建成功')
    }
    classDialogVisible.value = false
    fetchClasses()
  } catch (e: any) {
    ElMessage.error(e.message || '保存班级失败')
  } finally {
    savingClass.value = false
  }
}

// 删除班级
const handleDeleteClass = async (id: number) => {
  try {
    await api.deleteClass(id)
    ElMessage.success('班级已成功删除')
    fetchClasses()
  } catch (e: any) {
    ElMessage.error(e.message || '删除班级失败')
  }
}

// 打开批量初始化
const openBatchInitDialog = () => {
  batchForm.value.schoolId = currentSchoolId.value
  initGradeConfigsByType(batchForm.value.schoolType)
  batchDialogVisible.value = true
}

// 执行批量初始化
const handleConfirmBatchInit = async () => {
  if (totalBatchClassCount.value <= 0) {
    ElMessage.warning('请至少为一个年级配置大于 0 的班级数量')
    return
  }
  batchIniting.value = true
  try {
    const payload = {
      schoolId: currentSchoolId.value,
      schoolType: batchForm.value.schoolType,
      baseYear: batchForm.value.baseYear,
      gradeConfigs: batchForm.value.gradeConfigs.map((item) => ({
        gradeNum: item.gradeNum,
        classCount: item.classCount
      }))
    }
    await api.batchInitClasses(payload)
    ElMessage.success('🎉 批量班级生成与校准成功！')
    batchDialogVisible.value = false
    fetchClasses()
  } catch (e: any) {
    ElMessage.error(e.message || '批量初始化班级失败')
  } finally {
    batchIniting.value = false
  }
}

// 打开升学轮转
const openUpgradeDialog = () => {
  upgradeForm.value.schoolId = currentSchoolId.value
  // 计算下一学年推荐值
  const currentYearStr = currentAcademicYearText.value
  const parts = currentYearStr.split('-')
  if (parts.length === 2 && !isNaN(Number(parts[0])) && !isNaN(Number(parts[1]))) {
    upgradeForm.value.newAcademicYear = `${Number(parts[0]) + 1}-${Number(parts[1]) + 1}`
  } else {
    upgradeForm.value.newAcademicYear = '2028-2029'
  }
  upgradeRiskAccepted.value = false
  upgradeDialogVisible.value = true
}

// 刷新学校列表
const fetchSchools = async () => {
  try {
    const schools: any = await api.getPublicSchools()
    schoolList.value = schools || []
    if (schoolList.value.length > 0 && (!currentSchoolId.value || currentSchoolId.value === 0)) {
      currentSchoolId.value = schoolList.value[0].id
    }
  } catch (e) {
    console.error('加载学校列表失败:', e)
  }
}

// 确认升学（带二次口令核验防误触）
const confirmUpgrade = async () => {
  if (!upgradeRiskAccepted.value) {
    ElMessage.warning('请先阅读并勾选安全警示确认项')
    return
  }

  try {
    const targetSchoolName = currentSchool.value?.schoolName || '当前学校'
    const promptRes = await ElMessageBox.prompt(
      `即将为【${targetSchoolName}】开启新学年轮转！升学后全校将进入【${upgradeForm.value.newAcademicYear} 学年】。\n\n⚠️ 为防止鼠标手滑误触，请输入安全确认口令：“确认升学”`,
      '⚠️ 终极安全确认（防误触）',
      {
        confirmButtonText: '立即执行升学',
        cancelButtonText: '取消并返回',
        inputPattern: /^确认升学$/,
        inputErrorMessage: '安全口令输入错误，请输入精确口令：“确认升学”',
        type: 'warning'
      }
    )
    if (promptRes.action !== 'confirm') {
      return
    }
  } catch {
    ElMessage.info('已取消升学操作')
    return
  }

  upgrading.value = true
  try {
    upgradeForm.value.schoolId = currentSchoolId.value
    await api.upgradeAcademicYear(upgradeForm.value)
    ElMessage.success('🎉 新学年全校一键升学与逻辑班级轮转执行成功！')
    upgradeDialogVisible.value = false
    upgradeRiskAccepted.value = false

    // 1. 同步更新当前会话在 localStorage 中的学年缓存
    if (currentUser.value) {
      currentUser.value.currentAcademicYear = upgradeForm.value.newAcademicYear
      localStorage.setItem('campus_user', JSON.stringify(currentUser.value))
    }

    // 2. 发送全局事件通知 Header 顶部及其他模块即刻响应
    window.dispatchEvent(
      new CustomEvent('academic_year_changed', {
        detail: upgradeForm.value.newAcademicYear
      })
    )

    // 3. 重新拉取最新的学校档案与班级名录
    await fetchSchools()
    await fetchClasses()
  } catch (e: any) {
    ElMessage.error(e.message || '执行升学失败')
  } finally {
    upgrading.value = false
  }
}

onMounted(async () => {
  const userJson = localStorage.getItem('campus_user')
  if (userJson) {
    try {
      currentUser.value = JSON.parse(userJson)
      if (currentUser.value.schoolId && currentUser.value.schoolId > 0) {
        currentSchoolId.value = currentUser.value.schoolId
      }
    } catch (e) {
      console.error(e)
    }
  }

  // 加载学校列表与班级名录
  await fetchSchools()
  await fetchClasses()
})
</script>

<style scoped>
.academic-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.upgrade-hero-card {
  border-radius: 12px;
  background: linear-gradient(135deg, #0f172a 0%, #1e293b 100%);
  color: #fff;
  border: none;
}

.hero-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px;
  gap: 20px;
  flex-wrap: wrap;
}

.hero-tag {
  display: inline-block;
  background: rgba(16, 185, 129, 0.2);
  color: #34d399;
  padding: 4px 10px;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 600;
  margin-bottom: 10px;
}

.hero-title {
  font-size: 24px;
  font-weight: 800;
  margin-bottom: 10px;
  color: #f8fafc;
}

.hero-desc {
  max-width: 620px;
  font-size: 14px;
  line-height: 1.6;
  color: #cbd5e1;
}

.hero-desc b {
  color: #fcd34d;
}

.hero-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 16px;
}

.school-selector-box {
  display: flex;
  align-items: center;
  gap: 8px;
  background: rgba(255, 255, 255, 0.1);
  padding: 6px 12px;
  border-radius: 8px;
}

.selector-label {
  font-size: 13px;
  color: #94a3b8;
}

.action-buttons {
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
}

.class-card {
  border-radius: 12px;
  border: 1px solid #e2e8f0;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.header-left-title {
  display: flex;
  align-items: center;
}

.card-title {
  font-size: 16px;
  font-weight: 700;
}

.header-actions {
  display: flex;
  align-items: center;
}

.color-green {
  color: #10b981;
}

.color-red {
  color: #ef4444;
}

.help-text {
  font-size: 12px;
  color: #94a3b8;
  margin-top: 4px;
}

.batch-body,
.confirm-body {
  padding: 10px 0;
}

.controls-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
  background: #f8fafc;
  padding: 8px 12px;
  border-radius: 8px;
}

.control-left,
.control-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.label-text {
  font-size: 13px;
  font-weight: 700;
  color: #334155;
}

.label-tip {
  font-size: 12px;
  color: #64748b;
}

.safety-box {
  background: #fef2f2;
  border: 1px solid #fecaca;
  padding: 12px 14px;
  border-radius: 8px;
  margin-top: 14px;
}

.safety-checkbox {
  color: #dc2626 !important;
  font-weight: 600;
  white-space: normal;
  line-height: 1.4;
}
</style>
