<template>
  <div class="notice-page">
    <el-row :gutter="20">
      <!-- 左侧：发信与投送测试控制台 -->
      <el-col :span="10">
        <el-card shadow="never" class="send-card">
          <template #header>
            <div class="card-header">
              <span class="card-title">🚀 教师通知投送控制台</span>
              <el-tag type="info" size="small">实时直达教室大屏</el-tag>
            </div>
          </template>

          <el-form :model="sendForm" label-position="top">
            <!-- 目标班级 -->
            <el-form-item label="投送目标班级">
              <el-select
                v-model="sendForm.classIds"
                multiple
                :placeholder="isTeacher ? (classOptions.length === 0 ? '暂无任教班级' : '请选择任教班级 (可多选)') : '请选择目标班级 (可多选)'"
                style="width: 100%"
                :disabled="isTeacher && classOptions.length === 0"
              >
                <el-option
                  v-for="c in classOptions"
                  :key="c.id"
                  :label="c.optionLabel || c.displayName"
                  :value="c.id"
                />
              </el-select>
              <div v-if="isTeacher && classOptions.length === 0" class="no-class-tip mt-2" style="width: 100%">
                <el-alert
                  title="您当前暂未被分配任教班级，无法投送通知。请联系学校管理员在【教师团队管理】中分配任教班级。"
                  type="warning"
                  :closable="false"
                  show-icon
                />
              </div>
            </el-form-item>

            <!-- 常用快捷短语轻触即填 -->
            <el-form-item>
              <template #label>
                <div class="phrase-label-header">
                  <span>常用快捷短语 (点击快速填充)</span>
                  <el-tag v-if="isCustomPhrases" type="success" size="small" effect="plain" style="margin-left: 8px">
                    已加载个人短语 ({{ customPhrases.length }}条)
                  </el-tag>
                  <el-tag v-else type="info" size="small" effect="plain" style="margin-left: 8px">
                    系统默认推荐
                  </el-tag>
                </div>
              </template>
              <div class="quick-phrases">
                <el-tag
                  v-for="(p, idx) in phraseDisplayList"
                  :key="idx"
                  class="phrase-tag"
                  :effect="sendForm.content === p.content ? 'dark' : 'plain'"
                  :type="sendForm.content === p.content ? 'success' : 'info'"
                  @click="fillPhrase(p)"
                >
                  <span style="margin-right: 4px">{{ p.icon || '⚡' }}</span>
                  <span v-if="p.phraseTitle" style="font-weight: 700; margin-right: 4px">{{ p.phraseTitle }}:</span>
                  <span>{{ p.content }}</span>
                </el-tag>
              </div>
            </el-form-item>

            <!-- 正文内容 -->
            <el-form-item label="通知正文内容">
              <el-input
                v-model="sendForm.content"
                type="textarea"
                :rows="4"
                placeholder="请输入通知正文（系统内置 830+ 校园敏感词库实时检测）..."
                maxlength="200"
                show-word-limit
              />
            </el-form-item>

            <!-- 展示形态：双模式 -->
            <el-form-item label="大屏呈现形态">
              <el-radio-group v-model="sendForm.displayMode" style="width: 100%">
                <el-radio-button value="FULLSCREEN" label="FULLSCREEN">
                  🖥️ 全屏置顶强提醒
                </el-radio-button>
                <el-radio-button value="BANNER" label="BANNER">
                  📌 屏幕顶部静止横幅 (免打扰)
                </el-radio-button>
              </el-radio-group>
            </el-form-item>

            <!-- 选项 -->
            <el-row :gutter="10">
              <el-col :span="12">
                <el-form-item label="大屏语音朗读 (TTS)">
                  <el-switch
                    v-model="sendForm.ttsEnabled"
                    :active-value="1"
                    :inactive-value="0"
                    active-text="开启普通话播报"
                  />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="大屏弹窗停留秒数">
                  <el-input-number v-model="sendForm.durationSec" :min="5" :max="60" />
                </el-form-item>
              </el-col>
            </el-row>

            <!-- 投送按钮 -->
            <el-button
              type="primary"
              size="large"
              class="submit-btn"
              :loading="sending"
              :disabled="isTeacher && classOptions.length === 0"
              @click="submitNotice"
            >
              {{ isTeacher && classOptions.length === 0 ? '暂无任教班级，无法投送' : '立即投送大屏' }}
            </el-button>
          </el-form>
        </el-card>
      </el-col>

      <!-- 右侧：发信流水与 ACK 闭环监控 -->
      <el-col :span="14">
        <el-card shadow="never" class="history-card">
          <template #header>
            <div class="card-header">
              <div>
                <span class="card-title">
                  {{ isTeacher ? '📋 我的任教班级通知投送流水与大屏回执' : '📋 全校通知投送与大屏展示回执审计 (管理员全局视角)' }}
                </span>
                <el-tag :type="isTeacher ? 'success' : 'danger'" size="small" class="ml-2">
                  {{ isTeacher ? '个人发信' : '全校审计' }}
                </el-tag>
              </div>
              <el-button link :icon="Refresh" @click="fetchHistory">刷新历史</el-button>
            </div>
          </template>

          <!-- 管理员全局检索过滤栏 -->
          <div v-if="!isTeacher" class="filter-bar mb-3">
            <el-input
              v-model="searchTeacher"
              placeholder="按发信教师姓名搜索"
              clearable
              size="small"
              style="width: 170px"
            />
            <el-input
              v-model="searchClass"
              placeholder="按目标班级搜索 (支持历史/已归档)"
              clearable
              size="small"
              style="width: 220px"
            />
          </div>
          <!-- 教师任教班级流水筛选栏 -->
          <div v-else class="filter-bar mb-3">
            <el-input
              v-model="searchClass"
              placeholder="按目标班级搜索 (支持历史/已归档)"
              clearable
              size="small"
              style="width: 220px"
            />
          </div>

          <el-table :data="filteredHistoryList" v-loading="loadingHistory" stripe style="width: 100%">
            <el-table-column prop="createdAt" label="发信时间" width="145">
              <template #default="{ row }">
                <span class="time-text">{{ formatTime(row.createdAt) }}</span>
              </template>
            </el-table-column>

            <el-table-column v-if="!isTeacher" prop="senderName" label="发送教师" width="110">
              <template #default="{ row }">
                <el-tag type="info" size="small" effect="plain">
                  👨‍🏫 {{ row.senderName || '未知' }}
                </el-tag>
              </template>
            </el-table-column>

            <el-table-column label="目标班级" min-width="170">
              <template #default="{ row }">
                <div class="class-tags-cell">
                  <el-tag
                    v-for="c in (row.targetClassNames || [])"
                    :key="c"
                    size="small"
                    :type="c.includes('归档') ? 'warning' : 'success'"
                    class="mr-1 mb-1"
                  >
                    {{ c }}
                  </el-tag>
                  <span v-if="!row.targetClassNames || row.targetClassNames.length === 0" class="text-sub">
                    全校/未知
                  </span>
                </div>
              </template>
            </el-table-column>

            <el-table-column prop="content" label="通知内容" min-width="180">
              <template #default="{ row }">
                <div class="content-cell">
                  <span class="notice-tag">{{ row.noticeType }}</span>
                  <el-tag
                    size="small"
                    :type="row.displayMode === 'BANNER' ? 'warning' : 'primary'"
                    style="margin-right: 6px"
                  >
                    {{ row.displayMode === 'BANNER' ? '📌 顶部横幅' : '🖥️ 全屏弹窗' }}
                  </el-tag>
                  <span class="content-text">{{ row.content }}</span>
                </div>
              </template>
            </el-table-column>

            <el-table-column label="送达率" width="120">
              <template #default="{ row }">
                <div class="ack-stat">
                  <el-tag
                    :type="row.displayedCount === row.totalAckCount ? 'success' : 'warning'"
                    size="small"
                  >
                    {{ row.displayedCount }} / {{ row.totalAckCount }} 间
                  </el-tag>
                </div>
              </template>
            </el-table-column>

            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button type="primary" link size="small" @click="viewAckDetail(row)">
                  回执
                </el-button>
                <el-button
                  v-if="row.isRecalled === 0"
                  type="danger"
                  link
                  size="small"
                  @click="handleRecall(row)"
                >
                  撤回
                </el-button>
                <el-tag v-else type="info" size="small">已撤回</el-tag>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <!-- ACK 回执详情弹窗 -->
    <el-dialog v-model="ackDialogVisible" title="大屏展示回执 (ACK) 端到端审计明细" width="560px">
      <div v-if="currentNotice">
        <div class="notice-summary-box mb-4">
          <div class="summary-line"><b>发信人：</b> {{ currentNotice.senderName }}</div>
          <div class="summary-line"><b>正文：</b> {{ currentNotice.content }}</div>
        </div>

        <el-table :data="currentNotice.ackList" border>
          <el-table-column prop="roomName" label="物理教室位置" />
          <el-table-column prop="className" label="目标班级" />
          <el-table-column prop="status" label="展示状态">
            <template #default="{ row }">
              <el-tag v-if="row.status === 'DISPLAYED'" type="success">🟢 大屏已展示已播报</el-tag>
              <el-tag v-else-if="row.status === 'PENDING'" type="info">🔌 未开机</el-tag>
              <el-tag v-else type="danger">❌ 失败</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="displayedAt" label="大屏实际弹出时间">
            <template #default="{ row }">
              {{ row.displayedAt ? formatTime(row.displayedAt) : '-' }}
            </template>
          </el-table-column>
        </el-table>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api'

const currentUser = ref<any>(JSON.parse(localStorage.getItem('campus_user') || '{}'))
const isTeacher = computed(() => currentUser.value?.role === 'TEACHER')
const currentSchoolId = computed(() => currentUser.value?.schoolId || 1)
const currentUserId = computed(() => currentUser.value?.userId || 1)

const searchTeacher = ref('')
const searchClass = ref('')

const classOptions = ref<any[]>([])
const historyList = ref<any[]>([])
const loadingHistory = ref(false)
const sending = ref(false)
const ackDialogVisible = ref(false)
const currentNotice = ref<any>(null)

const filteredHistoryList = computed(() => {
  return historyList.value.filter((item: any) => {
    const matchTeacher =
      !searchTeacher.value ||
      (item.senderName && item.senderName.toLowerCase().includes(searchTeacher.value.trim().toLowerCase()))
    const matchClass =
      !searchClass.value ||
      (item.targetClassNames &&
        item.targetClassNames.some((c: string) =>
          c.toLowerCase().includes(searchClass.value.trim().toLowerCase())
        ))
    return matchTeacher && matchClass
  })
})

const defaultPhrases = [
  { phraseTitle: '操场集合', content: '下节体育课在操场集合，请大家带好水杯！', icon: '🏃' },
  { phraseTitle: '收作业本', content: '请各组组长放学前将作业本收齐送至办公室。', icon: '📚' },
  { phraseTitle: '广播操赛', content: '明天全校举行广播操比赛，请穿整齐校服！', icon: '📢' },
  { phraseTitle: '课室调换', content: '第三节课改在逸夫楼计算机一室上课。', icon: '📋' }
]

const customPhrases = ref<any[]>([])
const isCustomPhrases = computed(() => customPhrases.value.length > 0)
const phraseDisplayList = computed(() => {
  return isCustomPhrases.value ? customPhrases.value : defaultPhrases
})

const fetchPhrases = async () => {
  try {
    const res: any = await api.getTeacherPhrases(currentUserId.value, currentSchoolId.value)
    customPhrases.value = res || []
  } catch (e: any) {
    console.error('获取快捷短语失败，已自动回退默认短语', e)
  }
}

const sendForm = ref({
  schoolId: 1,
  teacherId: 1,
  teacherName: '',
  noticeType: '班级通知',
  displayMode: 'FULLSCREEN',
  targetType: 'CLASS',
  classIds: [] as number[],
  content: '',
  ttsEnabled: 1,
  durationSec: 15
})

const fetchClasses = async () => {
  try {
    if (isTeacher.value) {
      // 教师端：只获取当前教师名下任教且在读的班级
      const res: any = await api.getMyTeacherClasses(currentUserId.value, currentSchoolId.value)
      classOptions.value = (res || []).map((c: any) => ({
        id: c.classId || c.id,
        displayName: c.displayName,
        roomName: c.roomName,
        isDeviceOnline: c.isDeviceOnline,
        roleType: c.roleType,
        optionLabel: `${c.displayName}${c.roomName ? ' (' + c.roomName + ')' : ''}`
      }))
    } else {
      // 管理员端：获取全校所有班级
      const res: any = await api.getClasses(currentSchoolId.value)
      classOptions.value = (res || []).map((c: any) => ({
        ...c,
        optionLabel: c.displayName
      }))
    }

    if (classOptions.value.length > 0 && sendForm.value.classIds.length === 0) {
      sendForm.value.classIds = [classOptions.value[0].id]
    } else if (classOptions.value.length === 0) {
      sendForm.value.classIds = []
    }
  } catch (e: any) {
    console.error(e)
  }
}

const fetchHistory = async () => {
  loadingHistory.value = true
  try {
    // 教师只查本人，管理员查全校
    const tId = isTeacher.value ? currentUserId.value : undefined
    const res: any = await api.getNoticeHistory(tId, currentSchoolId.value)
    historyList.value = res || []
  } catch (e: any) {
    ElMessage.error(e.message || '获取通知历史失败')
  } finally {
    loadingHistory.value = false
  }
}

const fillPhrase = (p: any) => {
  sendForm.value.content = p.content
  if (p.phraseTitle) {
    sendForm.value.noticeType = p.phraseTitle
  }
}

const submitNotice = async () => {
  if (isTeacher.value && classOptions.value.length === 0) {
    ElMessage.warning('您当前暂无任教班级，无法投送通知')
    return
  }
  if (sendForm.value.classIds.length === 0) {
    ElMessage.warning('请选择至少一个目标班级')
    return
  }
  if (!sendForm.value.content.trim()) {
    ElMessage.warning('请输入通知正文内容')
    return
  }

  sending.value = true
  try {
    await api.sendNotice(sendForm.value)
    ElMessage.success('🎉 通知投送成功！大屏端已触发毫秒级展示！')
    sendForm.value.content = ''
    fetchHistory()
  } catch (e: any) {
    ElMessage.error(e.message || '投送失败')
  } finally {
    sending.value = false
  }
}

const viewAckDetail = (row: any) => {
  currentNotice.value = row
  ackDialogVisible.value = true
}

const handleRecall = async (row: any) => {
  try {
    await ElMessageBox.confirm('确定要撤回该通知吗？已展示的大屏将立即自动关闭弹窗并中断播报。', '撤回确认', {
      type: 'warning'
    })
    await api.recallNotice(row.id, currentUserId.value)
    ElMessage.success('通知已成功撤回！')
    fetchHistory()
  } catch {}
}

const formatTime = (timeStr: string) => {
  if (!timeStr) return '-'
  return timeStr.replace('T', ' ').substring(0, 19)
}

onMounted(() => {
  sendForm.value.schoolId = currentSchoolId.value
  sendForm.value.teacherId = currentUserId.value
  sendForm.value.teacherName = currentUser.value?.realName || '当前用户'
  fetchClasses()
  fetchPhrases()
  fetchHistory()
})
</script>

<style scoped>
.notice-page {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.send-card,
.history-card {
  border-radius: 12px;
  border: 1px solid #e2e8f0;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-title {
  font-weight: 700;
  font-size: 16px;
}

.quick-phrases {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.phrase-tag {
  cursor: pointer;
  border-radius: 6px;
  transition: all 0.2s;
}

.phrase-tag:hover {
  background: #ecfdf5;
  border-color: #10b981;
  color: #059669;
}

.submit-btn {
  width: 100%;
  margin-top: 10px;
  font-weight: 700;
  border-radius: 8px;
  background-color: #10b981;
  border-color: #10b981;
}

.submit-btn:hover {
  background-color: #059669;
  border-color: #059669;
}

.time-text {
  font-size: 12px;
  color: #64748b;
  font-family: monospace;
}

.content-cell {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.notice-tag {
  font-size: 11px;
  color: #0284c7;
  font-weight: 600;
}

.content-text {
  font-size: 13px;
  color: #1e293b;
}

.notice-summary-box {
  background: #f8fafc;
  padding: 12px;
  border-radius: 8px;
  border: 1px solid #e2e8f0;
  font-size: 13px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 8px;
}

.class-tags-cell {
  display: flex;
  flex-wrap: wrap;
}
</style>
