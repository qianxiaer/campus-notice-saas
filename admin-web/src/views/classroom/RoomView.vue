<template>
  <div class="room-page">
    <el-card shadow="never" class="main-card">
      <template #header>
        <div class="card-header">
          <div>
            <span class="card-title">🏢 校园物理空间与教室场地建模</span>
            <el-tag type="success" effect="plain" class="ml-2">三层解耦空间物理层</el-tag>
          </div>
          <div class="header-right">
            <el-button type="primary" :icon="Plus" @click="openCreateDialog">
              新建物理教室
            </el-button>
            <el-button :icon="Refresh" link @click="fetchRooms">刷新</el-button>
          </div>
        </div>
      </template>

      <el-table :data="rooms" v-loading="loading" stripe style="width: 100%">
        <el-table-column prop="buildingName" label="所属教学楼" width="140">
          <template #default="{ row }">
            <el-tag type="info" size="large" effect="plain">
              🏛️ {{ row.buildingName }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="floorNum" label="楼层" width="100">
          <template #default="{ row }">
            <span>{{ row.floorNum }} 层</span>
          </template>
        </el-table-column>

        <el-table-column prop="roomName" label="教室名称 / 门牌" min-width="160">
          <template #default="{ row }">
            <span class="font-bold text-base">{{ row.roomName }}</span>
          </template>
        </el-table-column>

        <el-table-column prop="roomType" label="场地功能类型" width="150">
          <template #default="{ row }">
            <el-tag :type="getRoomTypeTag(row.roomType)">
              {{ formatRoomType(row.roomType) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="挂载大屏硬件" min-width="180">
          <template #default="{ row }">
            <div v-if="row.hasDevice" class="device-cell">
              <span class="pulse-dot" :class="row.isOnline === 1 ? 'online' : 'offline'"></span>
              <span class="font-mono text-xs">{{ row.deviceUuid }}</span>
            </div>
            <span v-else class="text-sub">未挂载硬件</span>
          </template>
        </el-table-column>

        <el-table-column label="当前入驻班级" min-width="140">
          <template #default="{ row }">
            <el-tag v-if="row.className && row.className !== '未安装大屏' && row.className !== '空置未入驻'" type="primary">
              {{ row.className }}
            </el-tag>
            <span v-else class="text-sub">{{ row.className }}</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="100" fixed="right">
          <template #default="{ row }">
            <el-button type="danger" link size="small" @click="handleDelete(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 新建物理教室弹窗 -->
    <el-dialog v-model="createDialogVisible" title="新建物理教室空间" width="460px">
      <el-form :model="createForm" label-width="90px">
        <el-form-item label="教学楼名" required>
          <el-input v-model="createForm.buildingName" placeholder="如 逸夫楼、知行楼" />
        </el-form-item>
        <el-form-item label="所在楼层" required>
          <el-input-number v-model="createForm.floorNum" :min="1" :max="30" />
        </el-form-item>
        <el-form-item label="教室门牌" required>
          <el-input v-model="createForm.roomName" placeholder="如 302教室、计算机二室" />
        </el-form-item>
        <el-form-item label="场地类型">
          <el-select v-model="createForm.roomType" style="width: 100%">
            <el-option label="标准多媒体教室" value="STANDARD" />
            <el-option label="计算机信息机房" value="COMPUTER" />
            <el-option label="音乐/美术功能室" value="ART" />
            <el-option label="阶梯报告厅" value="LECTURE" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="submitCreate">确认创建</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { Plus, Refresh } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../../api'

const rooms = ref<any[]>([])
const loading = ref(false)
const creating = ref(false)
const createDialogVisible = ref(false)

const createForm = ref({
  buildingName: '逸夫楼',
  floorNum: 3,
  roomName: '',
  roomType: 'STANDARD'
})

const fetchRooms = async () => {
  loading.value = true
  try {
    const res: any = await api.getRooms()
    rooms.value = res || []
  } catch (e: any) {
    ElMessage.error(e.message || '获取教室空间列表失败')
  } finally {
    loading.value = false
  }
}

const openCreateDialog = () => {
  createForm.value = {
    buildingName: '逸夫楼',
    floorNum: 3,
    roomName: '',
    roomType: 'STANDARD'
  }
  createDialogVisible.value = true
}

const submitCreate = async () => {
  if (!createForm.value.buildingName || !createForm.value.roomName) {
    ElMessage.warning('请填写教学楼和教室门牌号')
    return
  }

  creating.value = true
  try {
    await api.createRoom(createForm.value)
    ElMessage.success('物理教室空间创建成功！')
    createDialogVisible.value = false
    fetchRooms()
  } catch (e: any) {
    ElMessage.error(e.message || '创建失败')
  } finally {
    creating.value = false
  }
}

const handleDelete = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确定要删除物理教室【${row.roomName}】吗？`, '删除确认', {
      type: 'warning'
    })
    await api.deleteRoom(row.id)
    ElMessage.success('物理教室已成功删除')
    fetchRooms()
  } catch (e: any) {
    if (e !== 'cancel') {
      ElMessage.error(e.message || '删除失败')
    }
  }
}

const formatRoomType = (type: string) => {
  const map: Record<string, string> = {
    STANDARD: '标准普通教室',
    COMPUTER: '计算机机房',
    ART: '艺体功能室',
    LECTURE: '阶梯报告厅'
  }
  return map[type] || type
}

const getRoomTypeTag = (type: string) => {
  const map: Record<string, any> = {
    STANDARD: 'primary',
    COMPUTER: 'warning',
    ART: 'success',
    LECTURE: 'info'
  }
  return map[type] || 'info'
}

onMounted(() => {
  fetchRooms()
})
</script>

<style scoped>
.room-page {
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

.device-cell {
  display: flex;
  align-items: center;
}

.font-mono {
  font-family: monospace;
}

.text-sub {
  color: #94a3b8;
  font-size: 13px;
}
</style>
