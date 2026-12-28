<template>
  <div class="phrase-manage-page">
    <!-- 顶部状态与统计面板 -->
    <el-card shadow="never" class="header-card mb-4">
      <div class="header-content">
        <div class="title-area">
          <div class="main-title">
            <span class="icon">💬</span>
            <span>发信常用快捷短语管理</span>
          </div>
          <p class="subtitle">
            您在此维护的个性化短语将自动同步到 <b>管理端【通知投送审计】</b> 与 <b>UniApp 教师端【发信台】</b>，实现轻触即填、免重复输入。
          </p>
        </div>
        <div class="action-area">
          <el-button :icon="Refresh" @click="fetchPhrases">刷新列表</el-button>
          <el-button
            type="warning"
            plain
            :icon="Download"
            :loading="importing"
            @click="handleImportDefault"
          >
            一键导入推荐模板
          </el-button>
          <el-button type="primary" :icon="Plus" @click="openCreateDialog">
            新增快捷短语
          </el-button>
        </div>
      </div>
    </el-card>

    <!-- 短语卡片网格列表 -->
    <div v-loading="loading" class="phrase-grid">
      <!-- 空状态 -->
      <el-empty
        v-if="phraseList.length === 0 && !loading"
        description="您当前尚未创建任何专属快捷短语，通知投送时将默认展示系统预设短语"
      >
        <el-button type="primary" :icon="Plus" @click="openCreateDialog">
          立即添加第一条短语
        </el-button>
        <el-button type="warning" plain :icon="Download" @click="handleImportDefault">
          一键导入系统推荐模板
        </el-button>
      </el-empty>

      <!-- 卡片渲染 -->
      <el-card
        v-for="item in phraseList"
        :key="item.id"
        shadow="hover"
        class="phrase-card"
      >
        <div class="card-inner">
          <div class="card-top">
            <div class="card-title-box">
              <span class="phrase-emoji">{{ item.icon || '⚡' }}</span>
              <span class="phrase-title-text">{{ item.phraseTitle }}</span>
            </div>
            <div class="card-actions">
              <el-button link type="primary" :icon="Edit" @click="openEditDialog(item)">
                编辑
              </el-button>
              <el-button link type="danger" :icon="Delete" @click="handleDelete(item)">
                删除
              </el-button>
            </div>
          </div>

          <div class="card-body">
            <div class="phrase-text">{{ item.content }}</div>
          </div>

          <div class="card-bottom">
            <el-tag size="small" type="info" effect="plain">
              排序: {{ item.sortOrder ?? 0 }}
            </el-tag>
            <span class="preview-hint">轻触即可填入大屏通知</span>
          </div>
        </div>
      </el-card>
    </div>

    <!-- 新增 / 编辑短语弹窗框 -->
    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑快捷短语' : '新增专属快捷短语'"
      width="520px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="formData" :rules="rules" label-position="top">
        <el-row :gutter="16">
          <el-col :span="6">
            <el-form-item label="标识图标">
              <el-select v-model="formData.icon" placeholder="图标">
                <el-option
                  v-for="emo in emojiOptions"
                  :key="emo"
                  :label="emo"
                  :value="emo"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="短语标题/分类" prop="phraseTitle">
              <el-input
                v-model="formData.phraseTitle"
                placeholder="如: 收作业、操场集合、离校通知"
                maxlength="20"
                show-word-limit
              />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="排序序号">
              <el-input-number
                v-model="formData.sortOrder"
                :min="0"
                :max="999"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>

        <el-form-item label="通知正文内容 (投送大屏时自动填入)" prop="content">
          <el-input
            v-model="formData.content"
            type="textarea"
            :rows="4"
            placeholder="请输入点击该短语时自动填入的完整通知正文..."
            maxlength="200"
            show-word-limit
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <span class="dialog-footer">
          <el-button @click="dialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="submitting" @click="handleSubmit">
            {{ isEdit ? '保存修改' : '确认创建' }}
          </el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { Plus, Edit, Delete, Refresh, Download } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { FormInstance, FormRules } from 'element-plus'
import { api } from '../../api'

const currentUser = ref<any>(JSON.parse(localStorage.getItem('campus_user') || '{}'))

const phraseList = ref<any[]>([])
const loading = ref(false)
const importing = ref(false)
const dialogVisible = ref(false)
const submitting = ref(false)
const isEdit = ref(false)

const emojiOptions = ['⚡', '📚', '🏃', '🔌', '📋', '📢', '⚠️', '🔔', '💡', '📝', '⭐', '🏀', '🚌', '🎒']

const formRef = ref<FormInstance>()
const formData = ref({
  id: undefined as number | undefined,
  phraseTitle: '',
  content: '',
  icon: '⚡',
  sortOrder: 0
})

const rules: FormRules = {
  phraseTitle: [{ required: true, message: '请输入短语标题分类', trigger: 'blur' }],
  content: [{ required: true, message: '请输入短语正文内容', trigger: 'blur' }]
}

const fetchPhrases = async () => {
  loading.value = true
  try {
    const res: any = await api.getTeacherPhrases(currentUser.value.userId, currentUser.value.schoolId)
    phraseList.value = res || []
  } catch (e: any) {
    ElMessage.error(e.message || '获取快捷短语失败')
  } finally {
    loading.value = false
  }
}

const openCreateDialog = () => {
  isEdit.value = false
  formData.value = {
    id: undefined,
    phraseTitle: '',
    content: '',
    icon: '⚡',
    sortOrder: phraseList.value.length + 1
  }
  dialogVisible.value = true
}

const openEditDialog = (item: any) => {
  isEdit.value = true
  formData.value = {
    id: item.id,
    phraseTitle: item.phraseTitle,
    content: item.content,
    icon: item.icon || '⚡',
    sortOrder: item.sortOrder ?? 0
  }
  dialogVisible.value = true
}

const handleSubmit = async () => {
  if (!formRef.value) return
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    submitting.value = true
    try {
      if (isEdit.value && formData.value.id) {
        await api.updatePhrase({
          id: formData.value.id,
          phraseTitle: formData.value.phraseTitle,
          content: formData.value.content,
          icon: formData.value.icon,
          sortOrder: formData.value.sortOrder
        })
        ElMessage.success('快捷短语修改成功！')
      } else {
        await api.createPhrase({
          phraseTitle: formData.value.phraseTitle,
          content: formData.value.content,
          icon: formData.value.icon,
          sortOrder: formData.value.sortOrder
        })
        ElMessage.success('快捷短语新增成功！已自动联动大屏发信台')
      }
      dialogVisible.value = false
      fetchPhrases()
    } catch (e: any) {
      ElMessage.error(e.message || '保存失败')
    } finally {
      submitting.value = false
    }
  })
}

const handleDelete = async (item: any) => {
  try {
    await ElMessageBox.confirm(`确定要删除快捷短语【${item.phraseTitle}】吗？删除后将无法恢复。`, '删除确认', {
      type: 'warning'
    })
    await api.deletePhrase(item.id)
    ElMessage.success('快捷短语已成功删除！')
    fetchPhrases()
  } catch {}
}

const handleImportDefault = async () => {
  try {
    await ElMessageBox.confirm(
      '一键导入将为您预置 4 条经典的校园常用短语模板（收作业、操场集合、离校关电、调换课室），您可以在其基础上自由编辑，是否继续？',
      '导入模板确认',
      { type: 'info' }
    )
    importing.value = true
    await api.initDefaultPhrases(currentUser.value.userId, currentUser.value.schoolId)
    ElMessage.success('🎉 系统推荐短语模板导入成功！')
    fetchPhrases()
  } catch {} finally {
    importing.value = false
  }
}

onMounted(() => {
  fetchPhrases()
})
</script>

<style scoped>
.phrase-manage-page {
  padding-bottom: 24px;
}

.header-card {
  border-radius: 12px;
  border: 1px solid #e2e8f0;
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 16px;
}

.title-area .main-title {
  font-size: 18px;
  font-weight: 700;
  color: #0f172a;
  display: flex;
  align-items: center;
  gap: 8px;
}

.title-area .subtitle {
  margin: 6px 0 0;
  font-size: 13px;
  color: #64748b;
}

.action-area {
  display: flex;
  gap: 10px;
}

.phrase-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: 16px;
}

.phrase-card {
  border-radius: 12px;
  border: 1px solid #e2e8f0;
  transition: all 0.2s ease;
}

.phrase-card:hover {
  transform: translateY(-2px);
  border-color: #10b981;
}

.card-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.card-title-box {
  display: flex;
  align-items: center;
  gap: 8px;
}

.phrase-emoji {
  font-size: 20px;
}

.phrase-title-text {
  font-size: 15px;
  font-weight: 700;
  color: #1e293b;
}

.card-body {
  background: #f8fafc;
  border-radius: 8px;
  padding: 12px;
  margin-bottom: 12px;
  border: 1px solid #f1f5f9;
  min-height: 72px;
}

.phrase-text {
  font-size: 13px;
  color: #334155;
  line-height: 1.6;
}

.card-bottom {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.preview-hint {
  font-size: 12px;
  color: #94a3b8;
}
</style>
