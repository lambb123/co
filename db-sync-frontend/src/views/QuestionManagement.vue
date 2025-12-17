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
          <el-button type="primary" @click="openAddDialog">
            <el-icon><Plus /></el-icon>
            新增试题
          </el-button>
        </div>
      </template>
      
      <el-table 
        :data="questions" 
        style="width: 100%" 
        v-loading="loading"
        row-key="questionNo"
      >
        <el-table-column prop="questionNo" label="题目编号" width="150" />
        <el-table-column prop="content" label="试题内容" min-width="200" />
        <el-table-column prop="type" label="类型" width="120">
          <template #default="scope">
            <el-tag>{{ scope.row.type }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="difficulty" label="难度" width="120">
          <template #default="scope">
            <el-tag :type="getDifficultyType(scope.row.difficulty)">{{ scope.row.difficulty }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="250">
          <template #default="scope">
            <el-button size="small" @click="editQuestion(scope.row)">编辑</el-button>
            <el-button size="small" type="warning" @click="checkConsistency(scope.row)">一致性检查</el-button>
            <el-button size="small" type="danger" @click="handleDelete(scope.row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog 
      v-model="showAddDialog" 
      :title="isEditing ? '编辑试题' : '新增试题'" 
      width="500px"
      @closed="resetForm"
    >
      <el-form :model="questionForm" label-width="100px" :rules="rules" ref="formRef">
        <el-form-item label="题目编号" prop="questionNo">
          <el-input 
            v-model="questionForm.questionNo" 
            placeholder="请输入题目编号 (如 Q2025001)" 
            :disabled="isEditing" 
            maxlength="50"
            show-word-limit
          />
        </el-form-item>

        <el-form-item label="试题内容" prop="content">
          <el-input v-model="questionForm.content" type="textarea" :rows="3" placeholder="请输入题目内容" />
        </el-form-item>
        <el-form-item label="试题类型" prop="type">
          <el-select v-model="questionForm.type" placeholder="请选择类型" style="width: 100%">
            <el-option label="单选" value="单选" />
            <el-option label="多选" value="多选" />
            <el-option label="问答" value="问答" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度" prop="difficulty">
          <el-select v-model="questionForm.difficulty" placeholder="请选择难度" style="width: 100%">
            <el-option label="简单" value="简单" />
            <el-option label="中等" value="中等" />
            <el-option label="困难" value="困难" />
          </el-select>
        </el-form-item>
        
        <el-form-item label="源数据库" prop="sourceDb">
          <el-radio-group v-model="questionForm.sourceDb">
            <el-radio label="mysql">MySQL</el-radio>
            <el-radio label="oracle">Oracle</el-radio>
            <el-radio label="sqlserver">SQL Server</el-radio>
          </el-radio-group>
          <div class="form-tip">系统将自动同步至其他数据库</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showAddDialog = false">取消</el-button>
        <el-button type="primary" :loading="loading" @click="saveQuestion">
          {{ isEditing ? '更新并同步' : '保存并同步' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { storeToRefs } from 'pinia'
import { useQuestionStore } from '../stores/questionStore'
import { ElMessage, ElMessageBox, type FormInstance } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import type { Question } from '../api/questionApi'

// 1. 初始化 Pinia Store
const store = useQuestionStore()
const { questions, loading } = storeToRefs(store)

// 2. 页面加载时获取真实数据
onMounted(() => {
  loadData()
})

const loadData = async () => {
  try {
    await store.fetchQuestions()
  } catch (error) {
    console.error('加载数据失败', error)
  }
}

// --- 表单与对话框逻辑 ---

const showAddDialog = ref(false)
const isEditing = ref(false)
const formRef = ref<FormInstance>()

// 表单数据模型 (id 已移除，新增 questionNo)
const questionForm = reactive({
  questionNo: '',
  content: '',
  type: '',
  difficulty: '',
  sourceDb: 'mysql' 
})

// 表单校验规则
const rules = {
  questionNo: [
    { required: true, message: '请输入题目编号', trigger: 'blur' },
    { min: 3, message: '编号长度至少3位', trigger: 'blur' }
  ],
  content: [{ required: true, message: '请输入试题内容', trigger: 'blur' }],
  type: [{ required: true, message: '请选择试题类型', trigger: 'change' }],
  difficulty: [{ required: true, message: '请选择难度', trigger: 'change' }],
  sourceDb: [{ required: true, message: '请选择源数据库', trigger: 'change' }]
}

const openAddDialog = () => {
  isEditing.value = false
  resetForm()
  showAddDialog.value = true
}

const editQuestion = (row: Question) => {
  isEditing.value = true
  // 填充表单
  questionForm.questionNo = row.questionNo
  questionForm.content = row.content
  questionForm.type = row.type
  questionForm.difficulty = row.difficulty
  questionForm.sourceDb = 'mysql' 
  showAddDialog.value = true
}

const resetForm = () => {
  questionForm.questionNo = ''
  questionForm.content = ''
  questionForm.type = ''
  questionForm.difficulty = ''
  questionForm.sourceDb = 'mysql'
  formRef.value?.resetFields()
}

// --- 核心操作：保存（新增/更新） ---

const saveQuestion = async () => {
  if (!formRef.value) return
  
  await formRef.value.validate(async (valid) => {
    if (valid) {
      // 构建符合 API 要求的 Question 对象
      const questionData: Question = {
        questionNo: questionForm.questionNo, // 必填
        content: questionForm.content,
        type: questionForm.type,
        difficulty: questionForm.difficulty
      }

      try {
        if (isEditing.value) {
          // 修改点: 使用 questionNo
          await store.updateQuestion(questionForm.questionNo, questionData, questionForm.sourceDb)
        } else {
          // 修改点: 传入包含 questionNo 的数据
          await store.createQuestion(questionData, questionForm.sourceDb)
        }
        
        showAddDialog.value = false
        loadData() 
      } catch (error) {
        // 保持弹窗开启
      }
    }
  })
}

// --- 核心操作：删除 ---

const handleDelete = async (row: Question) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除试题 "${row.content}" (编号: ${row.questionNo}) 吗？这将同时从所有数据库中删除。`,
      '删除确认',
      {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning',
      }
    )
    
    // 修改点: 使用 questionNo
    await store.deleteQuestion(row.questionNo, 'mysql')
    
  } catch (error) {
    if (error !== 'cancel') {
      console.error(error)
    }
  }
}

// --- 核心操作：一致性检查 ---

const checkConsistency = async (row: Question) => {
  if (!row.questionNo) return
  try {
    // 修改点: 使用 questionNo
    const result = await store.checkConsistency(row.questionNo)
    ElMessageBox.alert(result, '一致性检查报告', {
      confirmButtonText: '确定',
      customStyle: { whiteSpace: 'pre-wrap' }
    })
  } catch (error) {
    console.error(error)
  }
}

// --- UI 辅助方法 ---

const getDifficultyType = (difficulty: string) => {
  const map: Record<string, string> = {
    '简单': 'success',
    '中等': 'warning',
    '困难': 'danger'
  }
  return map[difficulty] || 'info'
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

.form-tip {
  font-size: 12px;
  color: #909399;
  line-height: 1.5;
  margin-top: 5px;
}
</style>