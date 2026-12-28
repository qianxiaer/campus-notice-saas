<template>
  <div class="archive-page">
    <!-- 顶部控制台与宏观统计卡片 -->
    <el-card shadow="never" class="hero-card">
      <div class="hero-content">
        <div class="hero-left">
          <div class="hero-tag">🗂 历史校史馆 · 归档档案查阅中心</div>
          <h2 class="hero-title">校园历史档案与历任任课追溯</h2>
          <p class="hero-desc">
            全生命周期记录历届毕业班级与教师历史任教档案。
            每年秋季开学执行学年轮转后，毕业班级与历史任教关系自动封存至此，供学校教务长久回溯与留痕审计。
          </p>
        </div>
        <div class="hero-right">
          <!-- 超级管理员切换学校 -->
          <div v-if="isSuperAdmin" class="school-selector-box mb-3">
            <span class="selector-label">当前查阅学校：</span>
            <el-select
              v-model="currentSchoolId"
              placeholder="选择学校"
              style="width: 200px"
              @change="handleSchoolChange"
            >
              <el-option
                v-for="s in schoolList"
                :key="s.id"
                :label="s.schoolName"
                :value="s.id"
              />
            </el-select>
          </div>

          <!-- 4 个微缩指标卡片 -->
          <div class="stat-pills">
            <div class="stat-pill">
              <span class="pill-num text-blue">{{ stats.graduatedClassCount || 0 }}</span>
              <span class="pill-label">累计毕业班级</span>
            </div>
            <div class="stat-pill">
              <span class="pill-num text-orange">{{ stats.expiredTeacherRelationCount || 0 }}</span>
              <span class="pill-label">封存任教档案</span>
            </div>
            <div class="stat-pill">
              <span class="pill-num text-green">{{ stats.academicYearCount || 1 }}</span>
              <span class="pill-label">涵盖历史学年</span>
            </div>
            <div class="stat-pill">
              <span class="pill-num text-purple">{{ stats.archivedNoticeCount || 0 }}</span>
              <span class="pill-label">历史发信留痕</span>
            </div>
          </div>
        </div>
      </div>
    </el-card>

    <!-- 档案主体 Tabs 卡片 -->
    <el-card shadow="never" class="archive-card">
      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <!-- Tab 1: 历届毕业班级档案 -->
        <el-tab-pane name="classes">
          <template #label>
            <span class="tab-label">🎓 历届毕业班级档案 ({{ graduatedClasses.length }})</span>
          </template>

          <div class="filter-bar">
            <div class="filter-left">
              <span class="filter-label">入学年份：</span>
              <el-select
                v-model="classFilterYear"
                placeholder="全部年份"
                clearable
                style="width: 140px"
                @change="fetchGraduatedClasses"
              >
                <el-option :value="undefined" label="全部年份" />
                <el-option
                  v-for="y in enrollmentYearOptions"
                  :key="y"
                  :label="`${y} 年入读`"
                  :value="y"
                />
              </el-select>
              <el-input
                v-model="classSearchKeyword"
                placeholder="搜索班级名称..."
                clearable
                style="width: 200px"
                class="ml-2"
                @keyup.enter="fetchGraduatedClasses"
                @clear="fetchGraduatedClasses"
              />
              <el-button type="primary" plain class="ml-2" @click="fetchGraduatedClasses">查询</el-button>
            </div>
            <div class="filter-right">
              <el-button :icon="Refresh" link @click="fetchGraduatedClasses">刷新名录</el-button>
            </div>
          </div>

          <el-table :data="graduatedClasses" v-loading="loadingClasses" stripe style="width: 100%">
            <el-table-column prop="displayName" label="毕业班级全称" min-width="250">
              <template #default="{ row }">
                <div class="flex items-center gap-2">
                  <span class="font-bold text-slate-800">{{ row.displayName }}</span>
                  <el-tag type="info" size="small" effect="plain">已归档</el-tag>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="enrollmentYear" label="入学年份" width="130" align="center">
              <template #default="{ row }">
                <el-tag type="primary" effect="plain">{{ row.enrollmentYear }} 年</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="graduatedYear" label="毕业年份" width="130" align="center">
              <template #default="{ row }">
                <el-tag type="warning" effect="plain">{{ row.graduatedYear }} 年</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="classNum" label="原班号" width="100" align="center">
              <template #default="{ row }">
                <span>{{ row.classNum }} 班</span>
              </template>
            </el-table-column>
            <el-table-column prop="archivedAt" label="归档时间" min-width="180">
              <template #default="{ row }">
                <span class="text-slate-500 text-xs">{{ formatDateTime(row.archivedAt) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="设备状态" width="140" align="center">
              <template #default>
                <el-tag type="success" size="small" effect="light">大屏已释放入池</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="130" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openClassNotices(row)">
                  📜 班级发信记录
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-empty
            v-if="!loadingClasses && graduatedClasses.length === 0"
            description="当前暂无毕业班级档案。每年秋季执行学年升学时，达到最高年级（如六年级）的班级将自动归档至此！"
          />
        </el-tab-pane>

        <!-- Tab 2: 历任教师任教档案 -->
        <el-tab-pane name="teachers">
          <template #label>
            <span class="tab-label">👨‍🏫 历任教师任教档案 ({{ expiredTeachers.length }})</span>
          </template>

          <div class="filter-bar">
            <div class="filter-left">
              <span class="filter-label">历史学年：</span>
              <el-select
                v-model="teacherFilterYear"
                placeholder="全部学年"
                clearable
                style="width: 160px"
                @change="fetchExpiredTeachers"
              >
                <el-option value="" label="全部学年" />
                <el-option
                  v-for="y in academicYearOptions"
                  :key="y"
                  :label="`${y} 学年`"
                  :value="y"
                />
              </el-select>
              <el-input
                v-model="teacherSearchKeyword"
                placeholder="搜索教师姓名 / 任教班级..."
                clearable
                style="width: 220px"
                class="ml-2"
                @keyup.enter="fetchExpiredTeachers"
                @clear="fetchExpiredTeachers"
              />
              <el-button type="primary" plain class="ml-2" @click="fetchExpiredTeachers">查询</el-button>
            </div>
            <div class="filter-right">
              <el-button :icon="Refresh" link @click="fetchExpiredTeachers">刷新档案</el-button>
            </div>
          </div>

          <el-table :data="expiredTeachers" v-loading="loadingTeachers" stripe style="width: 100%">
            <el-table-column prop="academicYear" label="任教历史学年" width="150" align="center">
              <template #default="{ row }">
                <el-tag type="info" effect="dark" round>
                  {{ row.academicYear }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="teacherName" label="教师姓名" min-width="150">
              <template #default="{ row }">
                <div class="flex items-center gap-2">
                  <span class="text-base">👨‍🏫</span>
                  <span class="font-bold text-slate-800">{{ row.teacherName }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="teacherMobile" label="联系手机" width="140">
              <template #default="{ row }">
                <span class="text-slate-600 font-mono">{{ row.teacherMobile || '-' }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="className" label="当时任教班级" min-width="170">
              <template #default="{ row }">
                <el-tag type="primary" size="large" effect="plain">{{ row.className }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="roleType" label="任职岗位" width="120" align="center">
              <template #default="{ row }">
                <el-tag :type="row.roleType === 'HEAD' ? 'danger' : 'success'" size="small">
                  {{ row.roleType === 'HEAD' ? '班主任' : '科任教师' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="status" label="档案状态" width="130" align="center">
              <template #default>
                <el-tag type="info" size="small">EXPIRED 封存</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="140" align="center" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="openTeacherNotices(row)">
                  📜 查看当期发信
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-empty
            v-if="!loadingTeachers && expiredTeachers.length === 0"
            description="暂无历任教师归档记录。当执行学年升学轮转时，旧学年的任教关系将自动完整封存至此，新学年全新开始！"
          />
        </el-tab-pane>

        <!-- Tab 3: 历年发信留痕档案中心 -->
        <el-tab-pane name="notices">
          <template #label>
            <span class="tab-label">📜 历年发信留痕档案中心 ({{ archivedNotices.length }})</span>
          </template>

          <div class="filter-bar">
            <div class="filter-left">
              <span class="filter-label">历史学年：</span>
              <el-select
                v-model="noticeFilterYear"
                placeholder="全部学年"
                clearable
                style="width: 160px"
                @change="fetchArchivedNotices"
              >
                <el-option value="" label="全部学年" />
                <el-option
                  v-for="y in academicYearOptions"
                  :key="y"
                  :label="`${y} 学年`"
                  :value="y"
                />
              </el-select>
              <el-input
                v-model="noticeSearchKeyword"
                placeholder="搜索发信教师 / 目标班级 / 通知内容..."
                clearable
                style="width: 260px"
                class="ml-2"
                @keyup.enter="fetchArchivedNotices"
                @clear="fetchArchivedNotices"
              />
              <el-button type="primary" plain class="ml-2" @click="fetchArchivedNotices">查询</el-button>
            </div>
            <div class="filter-right">
              <el-button :icon="Refresh" link @click="fetchArchivedNotices">刷新留痕</el-button>
            </div>
          </div>

          <el-table :data="archivedNotices" v-loading="loadingNotices" stripe style="width: 100%">
            <el-table-column prop="createdAt" label="发信时间" width="160">
              <template #default="{ row }">
                <span class="text-slate-600 text-xs">{{ formatDateTime(row.createdAt) }}</span>
              </template>
            </el-table-column>
            <el-table-column prop="senderName" label="发信教师" width="120">
              <template #default="{ row }">
                <div class="flex items-center gap-1">
                  <span>👨‍🏫</span>
                  <span class="font-bold text-slate-800">{{ row.senderName || '任课教师' }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="目标班级" min-width="190">
              <template #default="{ row }">
                <div class="flex flex-wrap gap-1">
                  <el-tag
                    v-for="c in (row.targetClassNames || [])"
                    :key="c"
                    size="small"
                    :type="c.includes('归档') ? 'warning' : 'success'"
                  >
                    {{ c }}
                  </el-tag>
                  <span v-if="!row.targetClassNames || row.targetClassNames.length === 0" class="text-slate-400 text-xs">
                    全校广播
                  </span>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="content" label="通知内容与模式" min-width="240">
              <template #default="{ row }">
                <div class="flex items-center gap-2">
                  <el-tag size="small" type="info">{{ row.noticeType }}</el-tag>
                  <el-tag
                    size="small"
                    :type="row.displayMode === 'BANNER' ? 'warning' : 'primary'"
                  >
                    {{ row.displayMode === 'BANNER' ? '📌 横幅' : '🖥️ 全屏' }}
                  </el-tag>
                  <span class="text-slate-700 text-sm truncate" :title="row.content">{{ row.content }}</span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="大屏送达率" width="140" align="center">
              <template #default="{ row }">
                <el-tag
                  size="small"
                  :type="row.displayedCount === row.totalAckCount && row.totalAckCount > 0 ? 'success' : 'warning'"
                >
                  {{ row.displayedCount }} / {{ row.totalAckCount }} 间已展示
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" align="center" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" size="small" @click="openAckModal(row)">
                  回执详情 ›
                </el-button>
              </template>
            </el-table-column>
          </el-table>

          <el-empty
            v-if="!loadingNotices && archivedNotices.length === 0"
            description="当前暂无历史发信留痕。教师通过大屏协同系统投送的班级通知将永久留痕归档于此！"
          />
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <!-- 教师/班级专属历史发信留痕抽屉 -->
    <el-drawer
      v-model="drawerVisible"
      :title="drawerTitle"
      size="620px"
      destroy-on-close
    >
      <div v-loading="loadingDrawer">
        <div v-if="drawerNotices.length === 0" class="py-12 text-center text-slate-400">
          该档案暂无历史发信记录
        </div>
        <div v-else class="space-y-4">
          <div
            v-for="item in drawerNotices"
            :key="item.id"
            class="p-4 rounded-xl border border-slate-200 bg-white shadow-sm hover:shadow-md transition-shadow"
          >
            <div class="flex items-center justify-between mb-2">
              <span class="text-xs text-slate-400 font-mono">{{ formatDateTime(item.createdAt) }}</span>
              <div class="flex gap-1">
                <el-tag size="small" type="info">{{ item.noticeType }}</el-tag>
                <el-tag size="small" :type="item.displayMode === 'BANNER' ? 'warning' : 'primary'">
                  {{ item.displayMode === 'BANNER' ? '📌 顶部横幅' : '🖥️ 全屏强提醒' }}
                </el-tag>
              </div>
            </div>
            <div class="mb-2 text-sm text-slate-800 font-medium leading-relaxed">
              {{ item.content }}
            </div>
            <div class="flex items-center justify-between pt-2 border-t border-slate-100 text-xs">
              <div class="flex items-center gap-1">
                <span class="text-slate-500">投送班级:</span>
                <el-tag
                  v-for="c in (item.targetClassNames || [])"
                  :key="c"
                  size="small"
                  :type="c.includes('归档') ? 'warning' : 'success'"
                >
                  {{ c }}
                </el-tag>
              </div>
              <el-button link type="primary" size="small" @click="openAckModal(item)">
                大屏展示回执 ({{ item.displayedCount }}/{{ item.totalAckCount }}) ›
              </el-button>
            </div>
          </div>
        </div>
      </div>
    </el-drawer>

    <!-- ACK 明细回执弹窗 -->
    <el-dialog v-model="ackDialogVisible" title="🖥️ 大屏展示回执审计明细" width="600px" destroy-on-close>
      <div v-if="currentNotice">
        <div class="p-3 bg-slate-50 rounded-lg mb-4 text-sm space-y-1">
          <div><b>通知内容：</b> {{ currentNotice.content }}</div>
          <div><b>发信人：</b> {{ currentNotice.senderName }} ({{ formatDateTime(currentNotice.createdAt) }})</div>
          <div v-if="currentNotice.targetClassNames?.length">
            <b>目标班级：</b> {{ currentNotice.targetClassNames.join('、') }}
          </div>
        </div>
        <el-table :data="currentNotice.ackList || []" stripe size="small">
          <el-table-column prop="roomName" label="物理教室 / 大屏" min-width="140" />
          <el-table-column label="状态" width="110" align="center">
            <template #default="{ row }">
              <el-tag :type="row.status === 'DISPLAYED' ? 'success' : 'warning'" size="small">
                {{ row.status === 'DISPLAYED' ? '已展示' : '待开机' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="displayedAt" label="大屏弹出时间" width="160">
            <template #default="{ row }">
              <span class="text-xs text-slate-500">{{ row.displayedAt ? formatDateTime(row.displayedAt) : '-' }}</span>
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { api } from '../../api'

const currentUser = ref<any>(null)
const isSuperAdmin = computed(() => currentUser.value?.role === 'SUPER_ADMIN')
const currentSchoolId = ref<number>(1)
const schoolList = ref<any[]>([])

const activeTab = ref('classes')
const stats = ref<any>({
  graduatedClassCount: 0,
  expiredTeacherRelationCount: 0,
  academicYearCount: 0
})

// Tab 1: 毕业班级
const graduatedClasses = ref<any[]>([])
const loadingClasses = ref(false)
const classFilterYear = ref<number | undefined>(undefined)
const classSearchKeyword = ref('')
const enrollmentYearOptions = ref<number[]>([2023, 2024, 2025, 2026, 2027])

// Tab 2: 历任教师
const expiredTeachers = ref<any[]>([])
const loadingTeachers = ref(false)
const teacherFilterYear = ref<string>('')
const teacherSearchKeyword = ref('')
const academicYearOptions = ref<string[]>([])

// Tab 3: 历年发信留痕
const archivedNotices = ref<any[]>([])
const loadingNotices = ref(false)
const noticeFilterYear = ref<string>('')
const noticeSearchKeyword = ref('')

// 定向发信留痕抽屉状态 (针对单教师/单班级)
const drawerVisible = ref(false)
const drawerTitle = ref('')
const drawerNotices = ref<any[]>([])
const loadingDrawer = ref(false)

// 大屏 ACK 明细弹窗
const ackDialogVisible = ref(false)
const currentNotice = ref<any>(null)

const formatDateTime = (val: string) => {
  if (!val) return '-'
  return val.replace('T', ' ').substring(0, 19)
}

const fetchStats = async () => {
  try {
    const res: any = await api.getArchiveStats(currentSchoolId.value)
    stats.value = res || {}
  } catch (e: any) {
    console.error('获取归档统计失败:', e)
  }
}

const fetchGraduatedClasses = async () => {
  loadingClasses.value = true
  try {
    const res: any = await api.getArchivedClasses({
      schoolId: currentSchoolId.value,
      enrollmentYear: classFilterYear.value,
      keyword: classSearchKeyword.value
    })
    graduatedClasses.value = res || []
  } catch (e: any) {
    ElMessage.error(e.message || '获取毕业班级档案失败')
  } finally {
    loadingClasses.value = false
  }
}

const fetchExpiredTeachers = async () => {
  loadingTeachers.value = true
  try {
    const res: any = await api.getArchivedTeachers({
      schoolId: currentSchoolId.value,
      academicYear: teacherFilterYear.value,
      keyword: teacherSearchKeyword.value
    })
    expiredTeachers.value = res || []
  } catch (e: any) {
    ElMessage.error(e.message || '获取历任教师档案失败')
  } finally {
    loadingTeachers.value = false
  }
}

const fetchAcademicYears = async () => {
  try {
    const res: any = await api.getArchivedAcademicYears(currentSchoolId.value)
    academicYearOptions.value = res || []
  } catch (e: any) {
    console.error('获取历史学年失败:', e)
  }
}

const fetchArchivedNotices = async () => {
  loadingNotices.value = true
  try {
    const res: any = await api.getArchivedNotices({
      schoolId: currentSchoolId.value,
      academicYear: noticeFilterYear.value,
      keyword: noticeSearchKeyword.value
    })
    archivedNotices.value = res || []
  } catch (e: any) {
    ElMessage.error(e.message || '获取历史发信留痕失败')
  } finally {
    loadingNotices.value = false
  }
}

const openTeacherNotices = async (row: any) => {
  drawerTitle.value = `👨‍🏫 ${row.teacherName} · ${row.academicYear}学年 (${row.className}) 当期发信留痕`
  drawerNotices.value = []
  drawerVisible.value = true
  loadingDrawer.value = true
  try {
    const res: any = await api.getArchivedNotices({
      schoolId: currentSchoolId.value,
      teacherId: row.teacherId,
      academicYear: row.academicYear
    })
    drawerNotices.value = res || []
  } catch (e: any) {
    ElMessage.error(e.message || '查询教师当期发信失败')
  } finally {
    loadingDrawer.value = false
  }
}

const openClassNotices = async (row: any) => {
  drawerTitle.value = `🎓 ${row.displayName} · 班级历史接收通知留痕`
  drawerNotices.value = []
  drawerVisible.value = true
  loadingDrawer.value = true
  try {
    const res: any = await api.getArchivedNotices({
      schoolId: currentSchoolId.value,
      classId: row.id
    })
    drawerNotices.value = res || []
  } catch (e: any) {
    ElMessage.error(e.message || '查询班级历史发信失败')
  } finally {
    loadingDrawer.value = false
  }
}

const openAckModal = (item: any) => {
  currentNotice.value = item
  ackDialogVisible.value = true
}

const handleSchoolChange = () => {
  fetchStats()
  fetchGraduatedClasses()
  fetchExpiredTeachers()
  fetchAcademicYears()
  if (activeTab.value === 'notices') {
    fetchArchivedNotices()
  }
}

const handleTabChange = (tab: any) => {
  if (tab === 'classes') {
    fetchGraduatedClasses()
  } else if (tab === 'teachers') {
    fetchExpiredTeachers()
  } else if (tab === 'notices') {
    fetchArchivedNotices()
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

  // 若为超管，加载学校列表
  if (isSuperAdmin.value) {
    try {
      const schools: any = await api.getPublicSchools()
      schoolList.value = schools || []
      if (schoolList.value.length > 0 && (!currentSchoolId.value || currentSchoolId.value === 0)) {
        currentSchoolId.value = schoolList.value[0].id
      }
    } catch (e) {
      console.error(e)
    }
  }

  fetchStats()
  fetchGraduatedClasses()
  fetchExpiredTeachers()
  fetchAcademicYears()
})
</script>

<style scoped>
.archive-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.hero-card {
  background: linear-gradient(135deg, #1e293b 0%, #0f172a 100%);
  border: 1px solid #334155;
  border-radius: 12px;
  color: #ffffff;
}

.hero-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 24px;
  flex-wrap: wrap;
}

.hero-left {
  max-width: 600px;
}

.hero-tag {
  display: inline-block;
  padding: 4px 10px;
  background: rgba(56, 189, 248, 0.15);
  color: #38bdf8;
  border-radius: 20px;
  font-size: 12px;
  font-weight: 700;
  margin-bottom: 8px;
}

.hero-title {
  font-size: 22px;
  font-weight: 800;
  color: #f8fafc;
  margin: 0 0 8px 0;
}

.hero-desc {
  font-size: 13px;
  color: #94a3b8;
  line-height: 1.6;
  margin: 0;
}

.hero-right {
  display: flex;
  flex-direction: column;
  align-items: flex-end;
}

.school-selector-box {
  display: flex;
  align-items: center;
  gap: 8px;
  background: rgba(255, 255, 255, 0.08);
  padding: 6px 12px;
  border-radius: 8px;
}

.selector-label {
  font-size: 13px;
  color: #cbd5e1;
}

.stat-pills {
  display: flex;
  gap: 16px;
}

.stat-pill {
  background: rgba(255, 255, 255, 0.06);
  border: 1px solid rgba(255, 255, 255, 0.1);
  border-radius: 10px;
  padding: 10px 18px;
  display: flex;
  flex-direction: column;
  align-items: center;
  min-width: 100px;
}

.pill-num {
  font-size: 24px;
  font-weight: 800;
  line-height: 1.2;
}

.pill-label {
  font-size: 12px;
  color: #94a3b8;
  margin-top: 4px;
}

.text-blue {
  color: #38bdf8;
}

.text-orange {
  color: #fb923c;
}

.text-green {
  color: #34d399;
}

.text-purple {
  color: #c084fc;
}

.archive-card {
  border-radius: 12px;
  border: 1px solid #e2e8f0;
}

.tab-label {
  font-size: 14px;
  font-weight: 700;
}

.filter-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 16px;
}

.filter-left,
.filter-right {
  display: flex;
  align-items: center;
}

.filter-label {
  font-size: 13px;
  color: #64748b;
}
</style>
