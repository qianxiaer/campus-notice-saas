<template>
  <div class="history-view">
    <div class="view-header">
      <div class="header-title">📋 发信流水与大屏回执</div>
      <button class="refresh-btn touch-active" @click="fetchHistory">
        🔄 刷新
      </button>
    </div>

    <div v-if="loading" class="empty-tip">正在加载发信流水...</div>
    <div v-else-if="list.length === 0" class="empty-tip">暂无发信记录，快去发一条通知吧！</div>
    <div v-else class="notice-list">
      <div
        v-for="item in list"
        :key="item.id"
        class="notice-card"
      >
        <!-- 头部时间与撤回状态 -->
        <div class="card-top">
          <span class="time-text">{{ formatTime(item.createdAt) }}</span>
          <span v-if="item.isRecalled === 1" class="recalled-tag">已撤回</span>
          <button
            v-else
            class="recall-btn touch-active"
            @click="handleRecall(item.id)"
          >
            撤回
          </button>
        </div>

        <!-- 模式与内容 -->
        <div class="card-body">
          <div class="body-tags">
            <span class="type-tag">{{ item.noticeType }}</span>
            <span
              class="mode-tag"
              :class="{ banner: item.displayMode === 'BANNER' }"
            >
              {{ item.displayMode === 'BANNER' ? '📌 顶部静止横幅' : '🖥️ 全屏置顶强提醒' }}
            </span>
          </div>

          <!-- 投送目标班组直观呈现 -->
          <div v-if="item.targetClassNames && item.targetClassNames.length" class="target-classes-bar">
            <span class="target-label">🎯 目标班组:</span>
            <span
              v-for="cName in item.targetClassNames"
              :key="cName"
              class="target-class-pill"
              :class="{ 'is-archived': cName.includes('归档') }"
            >
              {{ cName }}
            </span>
          </div>

          <div class="content-text">{{ item.content }}</div>
        </div>

        <!-- 底部大屏 ACK 状态 -->
        <div class="card-footer">
          <div class="ack-badge" :class="{ success: item.displayedCount === item.totalAckCount && item.totalAckCount > 0 }">
            <span class="ack-dot"></span>
            <span>大屏送达率：{{ item.displayedCount }} / {{ item.totalAckCount }} 台已展示</span>
          </div>
          <button class="detail-link touch-active" @click="openAckDetail(item)">
            查看明细 ›
          </button>
        </div>
      </div>
    </div>

    <!-- ACK 明细底部弹窗 -->
    <div v-if="selectedNotice" class="modal-mask" @click.self="selectedNotice = null">
      <div class="modal-card">
        <div class="modal-header">
          <div class="modal-title">大屏 ACK 回执审计明细</div>
          <button class="close-x" @click="selectedNotice = null">✕</button>
        </div>
        <div class="modal-content">
          <div class="info-block">
            <div class="info-line"><b>通知正文：</b> {{ selectedNotice.content }}</div>
            <div class="info-line"><b>发信人：</b> {{ selectedNotice.senderName }}</div>
            <div v-if="selectedNotice.targetClassNames && selectedNotice.targetClassNames.length" class="info-line">
              <b>目标班组：</b>
              <span class="modal-target-class">{{ selectedNotice.targetClassNames.join('、') }}</span>
            </div>
          </div>
          <div class="ack-table">
            <div class="ack-row header">
              <span>安装空间</span>
              <span>状态</span>
              <span>弹出时间</span>
            </div>
            <div
              v-for="(ack, i) in selectedNotice.ackList"
              :key="i"
              class="ack-row"
            >
              <span class="room-name">{{ ack.roomName || '大屏终端' }}</span>
              <span>
                <span
                  class="status-pill"
                  :class="ack.status === 'DISPLAYED' ? 'success' : 'pending'"
                >
                  {{ ack.status === 'DISPLAYED' ? '🟢 已展示' : '⏳ 待开机' }}
                </span>
              </span>
              <span class="ack-time">{{ ack.displayedAt ? formatTime(ack.displayedAt) : '-' }}</span>
            </div>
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

const list = ref<any[]>([])
const loading = ref(false)
const selectedNotice = ref<any>(null)

const fetchHistory = async () => {
  loading.value = true
  try {
    const res: any = await api.getHistory(props.currentUser?.userId || 3, props.currentUser?.schoolId || 1)
    list.value = res || []
  } catch (e: any) {
    console.error(e)
  } finally {
    loading.value = false
  }
}

const formatTime = (isoStr: string) => {
  if (!isoStr) return ''
  const d = new Date(isoStr)
  const pad = (n: number) => (n < 10 ? '0' + n : n)
  return `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

const handleRecall = async (id: number) => {
  if (!confirm('确定撤回该条通知吗？撤回后所有目标大屏将立即关闭弹窗并静音。')) {
    return
  }
  try {
    await api.recallNotice(id, props.currentUser?.userId || 3)
    alert('通知已成功撤回！')
    fetchHistory()
  } catch (e: any) {
    alert(e.message || '撤回失败')
  }
}

const openAckDetail = (item: any) => {
  selectedNotice.value = item
}

onMounted(() => {
  fetchHistory()
})
</script>

<style scoped>
.history-view {
  padding-bottom: 20px;
}

.view-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.header-title {
  font-size: 16px;
  font-weight: 700;
  color: #1e293b;
}

.refresh-btn {
  background: #ffffff;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  font-size: 12px;
  padding: 4px 10px;
  color: #475569;
  cursor: pointer;
}

.empty-tip {
  text-align: center;
  color: #94a3b8;
  font-size: 13px;
  padding: 40px 0;
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.notice-card {
  background: #ffffff;
  border-radius: 12px;
  border: 1px solid #e2e8f0;
  padding: 12px 14px;
  box-shadow: 0 2px 6px rgba(0, 0, 0, 0.03);
}

.card-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.time-text {
  font-size: 12px;
  color: #94a3b8;
}

.recall-btn {
  font-size: 11px;
  color: #ef4444;
  background: #fee2e2;
  border: none;
  padding: 2px 8px;
  border-radius: 4px;
  cursor: pointer;
}

.recalled-tag {
  font-size: 11px;
  color: #94a3b8;
  background: #f1f5f9;
  padding: 2px 6px;
  border-radius: 4px;
}

.body-tags {
  display: flex;
  gap: 6px;
  margin-bottom: 6px;
}

.type-tag {
  font-size: 11px;
  font-weight: 600;
  background: #eff6ff;
  color: #2563eb;
  padding: 2px 6px;
  border-radius: 4px;
}

.mode-tag {
  font-size: 11px;
  font-weight: 600;
  background: #f0fdf4;
  color: #16a34a;
  padding: 2px 6px;
  border-radius: 4px;
}

.mode-tag.banner {
  background: #fffbeb;
  color: #d97706;
}

.target-classes-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-bottom: 8px;
  background: #f8fafc;
  padding: 4px 8px;
  border-radius: 6px;
  border: 1px dashed #cbd5e1;
}

.target-label {
  font-size: 11px;
  color: #64748b;
  font-weight: 600;
}

.target-class-pill {
  font-size: 11px;
  font-weight: 600;
  color: #0284c7;
  background: #f0f9ff;
  padding: 1px 7px;
  border-radius: 4px;
  border: 1px solid #bae6fd;
}

.target-class-pill.is-archived {
  color: #b45309;
  background: #fffbeb;
  border-color: #fde68a;
}

.modal-target-class {
  color: #0284c7;
  font-weight: 600;
}

.content-text {
  font-size: 14px;
  color: #1e293b;
  line-height: 1.5;
  margin-bottom: 10px;
  word-break: break-all;
}

.card-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 8px;
  border-top: 1px solid #f1f5f9;
}

.ack-badge {
  display: flex;
  align-items: center;
  font-size: 12px;
  font-weight: 600;
  color: #d97706;
}

.ack-badge.success {
  color: #16a34a;
}

.ack-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: currentColor;
  margin-right: 5px;
}

.detail-link {
  background: none;
  border: none;
  font-size: 12px;
  color: #2563eb;
  cursor: pointer;
}

/* 模态弹窗 */
.modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: flex-end;
  justify-content: center;
  z-index: 200;
}

.modal-card {
  width: 100%;
  max-width: 100%;
  background: #ffffff;
  border-top-left-radius: 20px;
  border-top-right-radius: 20px;
  padding: 16px;
  max-height: 75vh;
  overflow-y: auto;
}

@media (min-width: 768px) {
  .modal-card {
    max-width: 720px;
  }
}

.modal-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.modal-title {
  font-size: 15px;
  font-weight: 700;
  color: #1e293b;
}

.close-x {
  border: none;
  background: none;
  font-size: 16px;
  color: #94a3b8;
  cursor: pointer;
}

.info-block {
  background: #f8fafc;
  padding: 10px;
  border-radius: 8px;
  font-size: 12px;
  color: #475569;
  margin-bottom: 12px;
}

.info-line {
  margin-bottom: 4px;
}

.ack-table {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.ack-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
  padding: 8px 10px;
  background: #f8fafc;
  border-radius: 6px;
}

.ack-row.header {
  font-weight: 700;
  color: #64748b;
  background: #f1f5f9;
}

.room-name {
  font-weight: 600;
  color: #1e293b;
}

.status-pill {
  font-size: 11px;
  padding: 2px 6px;
  border-radius: 4px;
}

.status-pill.success {
  background: #dcfce7;
  color: #15803d;
}

.status-pill.pending {
  background: #fef3c7;
  color: #b45309;
}

.ack-time {
  color: #94a3b8;
  font-size: 11px;
}
</style>
