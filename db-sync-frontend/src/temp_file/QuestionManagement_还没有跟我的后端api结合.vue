<template>
  <div class="question-management">
    <div class="page-header">
      <h1>试题管理</h1>
      <p>管理所有试题数据，支持多数据库同步</p>
    </div>
    
    <el-card>
      <template #header>
        <div class="card-header">
          <span>试题列表</span>
          <el-button type="primary" @click="showAddDialog = true">
            <el-icon><Plus /></el-icon>
            新增试题
          </el-button>
        </div>
      </template>
      
      <el-table :data="questionList" style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="content" label="试题内容" min-width="200" />
        <el-table-column prop="type" label="类型" width="120" />
        <el-table-column prop="difficulty" label="难度" width="120" />
        <el-table-column label="操作" width="200">
          <template #default="scope">
            <el-button size="small" @click="editQuestion(scope.row)">编辑</el-button>
            <el-button size="small" type="danger" @click="deleteQuestion(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 新增/编辑对话框 -->
    <el-dialog v-model="showAddDialog" :title="isEditing ? '编辑试题' : '新增试题'" width="500px">
      <el-form :model="questionForm" label-width="80px">
        <el-form-item label="试题内容">
          <el-input v-model="questionForm.content" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="试题类型">
          <el-select v-model="questionForm.type" placeholder="请选择类型">
            <el-option label="单选" value="单选" />
            <el-option label="多选" value="多选" />
            <el-option label="问答" value="问答" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度">
          <el-select v-model="questionForm.difficulty" placeholder="请选择难度">
            <el-option label="简单" value="简单" />
            <el-option label="中等" value="中等" />
            <el-option label="困难" value="困难" />
          </el-select>
        </el-form-item>
        <el-form-item label="目标数据库">
          <el-radio-group v-model="questionForm.targetDb">
            <el-radio label="mysql">MySQL</el-radio>
            <el-radio label="oracle">Oracle</el-radio>
            <el-radio label="sqlserver">SQL Server</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddDialog = false">取消</el-button>
        <el-button type="primary" @click="saveQuestion">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'

interface Question {
  id: number
  content: string
  type: string
  difficulty: string
}

const showAddDialog = ref(false)
const isEditing = ref(false)

const questionList = ref<Question[]>([
  { id: 1, content: '什么是Spring Boot?', type: '问答', difficulty: '简单' },
  { id: 2, content: 'Vue 3 有哪些新特性?', type: '问答', difficulty: '中等' }
])

const questionForm = reactive({
  id: 0,
  content: '',
  type: '',
  difficulty: '',
  targetDb: 'mysql'
})

const editQuestion = (question: Question) => {
  Object.assign(questionForm, question)
  isEditing.value = true
  showAddDialog.value = true
}

const deleteQuestion = async (question: Question) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除试题 "${question.content}" 吗？`,
      '删除确认',
      { type: 'warning' }
    )
    
    const index = questionList.value.findIndex(q => q.id === question.id)
    if (index > -1) {
      questionList.value.splice(index, 1)
      ElMessage.success('删除成功')
    }
  } catch {
    // 用户取消删除
  }
}

const saveQuestion = () => {
  if (!questionForm.content || !questionForm.type || !questionForm.difficulty) {
    ElMessage.warning('请填写完整信息')
    return
  }

  if (isEditing.value) {
    // 更新现有试题
    const index = questionList.value.findIndex(q => q.id === questionForm.id)
    if (index > -1) {
      questionList.value[index] = { ...questionForm }
    }
    ElMessage.success('更新成功')
  } else {
    // 新增试题
    const newQuestion: Question = {
      id: questionList.value.length + 1,
      content: questionForm.content,
      type: questionForm.type,
      difficulty: questionForm.difficulty
    }
    questionList.value.push(newQuestion)
    ElMessage.success('新增成功')
  }

  showAddDialog.value = false
  resetForm()
}

const resetForm = () => {
  questionForm.id = 0
  questionForm.content = ''
  questionForm.type = ''
  questionForm.difficulty = ''
  questionForm.targetDb = 'mysql'
  isEditing.value = false
}
</script>

<style scoped>
.question-management {
  max-width: 1200px;
  margin: 0 auto;
}

.page-header {
  margin-bottom: 24px;
}

.page-header h1 {
  font-size: 24px;
  color: #303133;
  margin-bottom: 8px;
}

.page-header p {
  color: #909399;
  font-size: 14px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>