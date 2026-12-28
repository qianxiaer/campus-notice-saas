<template>
  <div class="dict-page">
    <el-row :gutter="20">
      <!-- 左侧：字典类型 -->
      <el-col :span="8">
        <el-card shadow="never" class="dict-card">
          <template #header>
            <div class="card-header">
              <span class="card-title">📖 业务字典分类</span>
            </div>
          </template>
          <el-menu :default-active="activeDictType" @select="handleSelectType">
            <el-menu-item
              v-for="t in dictTypes"
              :key="t.dictType"
              :index="t.dictType"
            >
              <div class="dict-type-item">
                <span class="font-bold">{{ t.dictName }}</span>
                <span class="type-code font-mono">{{ t.dictType }}</span>
              </div>
            </el-menu-item>
          </el-menu>
        </el-card>
      </el-col>

      <!-- 右侧：字典数据项 -->
      <el-col :span="16">
        <el-card shadow="never" class="dict-card">
          <template #header>
            <div class="card-header">
              <span class="card-title">📌 【{{ currentDictName }}】字典项明细</span>
              <el-button type="primary" :icon="Plus" size="small" @click="openAddDialog">
                添加字典项
              </el-button>
            </div>
          </template>

          <el-table :data="dictDataList" v-loading="loadingData" stripe style="width: 100%">
            <el-table-column prop="dictLabel" label="标签展示名" min-width="140">
              <template #default="{ row }">
                <el-tag :type="row.cssTag || 'primary'" effect="light">
                  {{ row.dictLabel }}
                </el-tag>
              </template>
            </el-table-column>

            <el-table-column prop="dictValue" label="字典键值" min-width="140">
              <template #default="{ row }">
                <span class="font-mono font-bold">{{ row.dictValue }}</span>
              </template>
            </el-table-column>

            <el-table-column prop="sortOrder" label="排序权重" width="90" />

            <el-table-column label="操作" width="90" fixed="right">
              <template #default="{ row }">
                <el-button type="danger" link size="small" @click="handleDeleteData(row)">
                  删除
                </el-button>
              </template>
            </el-table-column>
          </el-table>
        </el-card>
      </el-col>
    </el-row>

    <!-- 新增字典项弹窗 -->
    <el-dialog v-model="dialogVisible" title="新增业务字典数据项" width="440px">
      <el-form :model="addForm" label-width="90px">
        <el-form-item label="所属字典">
          <el-input :value="currentDictName + ' (' + activeDictType + ')'" disabled />
        </el-form-item>
        <el-form-item label="标签展示名" required>
          <el-input v-model="addForm.dictLabel" placeholder="如 放学叮嘱、地理" />
        </el-form-item>
        <el-form-item label="字典键值" required>
          <el-input v-model="addForm.dictValue" placeholder="如 DISMISSAL、GEO" />
        </el-form-item>
        <el-form-item label="显示样式">
          <el-select v-model="addForm.cssTag" style="width: 100%">
            <el-option label="默认蓝色 (primary)" value="primary" />
            <el-option label="健康绿色 (success)" value="success" />
            <el-option label="预警黄色 (warning)" value="warning" />
            <el-option label="紧急红色 (danger)" value="danger" />
            <el-option label="中性灰色 (info)" value="info" />
          </el-select>
        </el-form-item>
        <el-form-item label="排序权重">
          <el-input-number v-model="addForm.sortOrder" :min="0" :max="999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitAdd">确认添加</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../../api'

const dictTypes = ref<any[]>([])
const dictDataList = ref<any[]>([])
const activeDictType = ref('notice_type')
const loadingData = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)

const addForm = ref({
  dictType: '',
  dictLabel: '',
  dictValue: '',
  sortOrder: 1,
  cssTag: 'primary',
  status: 1
})

const currentDictName = computed(() => {
  const t = dictTypes.value.find((item) => item.dictType === activeDictType.value)
  return t ? t.dictName : activeDictType.value
})

const fetchDictTypes = async () => {
  try {
    const res: any = await api.getDictTypes()
    dictTypes.value = res || []
    if (dictTypes.value.length > 0) {
      activeDictType.value = dictTypes.value[0].dictType
      fetchDictData(activeDictType.value)
    }
  } catch (e: any) {
    ElMessage.error(e.message || '获取字典类型失败')
  }
}

const fetchDictData = async (type: string) => {
  loadingData.value = true
  try {
    const res: any = await api.getDictData(type)
    dictDataList.value = res || []
  } catch (e: any) {
    ElMessage.error(e.message || '获取字典数据失败')
  } finally {
    loadingData.value = false
  }
}

const handleSelectType = (key: string) => {
  activeDictType.value = key
  fetchDictData(key)
}

const openAddDialog = () => {
  addForm.value = {
    dictType: activeDictType.value,
    dictLabel: '',
    dictValue: '',
    sortOrder: dictDataList.value.length + 1,
    cssTag: 'primary',
    status: 1
  }
  dialogVisible.value = true
}

const submitAdd = async () => {
  if (!addForm.value.dictLabel || !addForm.value.dictValue) {
    ElMessage.warning('请填写字典标签名和键值')
    return
  }

  saving.value = true
  try {
    await api.addDictData(addForm.value)
    ElMessage.success('字典项添加成功！')
    dialogVisible.value = false
    fetchDictData(activeDictType.value)
  } catch (e: any) {
    ElMessage.error(e.message || '添加失败')
  } finally {
    saving.value = false
  }
}

const handleDeleteData = async (row: any) => {
  try {
    await ElMessageBox.confirm(`确定要删除字典项【${row.dictLabel}】吗？`, '删除确认', {
      type: 'warning'
    })
    await api.deleteDictData(row.id)
    ElMessage.success('字典项已删除')
    fetchDictData(activeDictType.value)
  } catch {}
}

onMounted(() => {
  fetchDictTypes()
})
</script>

<style scoped>
.dict-page {
  display: flex;
  flex-direction: column;
}

.dict-card {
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

.dict-type-item {
  display: flex;
  justify-content: space-between;
  width: 100%;
}

.type-code {
  font-size: 11px;
  color: #94a3b8;
}

.font-mono {
  font-family: monospace;
}
</style>
