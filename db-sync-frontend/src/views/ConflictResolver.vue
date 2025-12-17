<template>
  <div class="conflict-resolver">
    <div class="page-header">
      <h1>冲突解决中心</h1>
      <p>处理多数据库同步过程中发现的主键冲突（数据不一致）及孤儿数据（单边缺失）</p>
    </div>

    <el-card>
      <template #header>
        <div class="card-header">
          <span>待解决列表 ({{ storeConflicts.length }})</span>
          <el-button type="danger" plain @click="clearAll" :disabled="storeConflicts.length === 0">清空列表</el-button>
        </div>
      </template>

      <el-table :data="enhancedConflicts" style="width: 100%" stripe border>
        <el-table-column type="index" label="#" width="50" />
        
        <el-table-column prop="tableName" label="表名" width="120">
          <template #default="scope">
            <el-tag effect="light">{{ scope.row.tableName }}</el-tag>
          </template>
        </el-table-column>
        
        <el-table-column label="类型" width="120">
          <template #default="scope">
            <el-tag :type="scope.row.isOrphan ? 'warning' : 'danger'" effect="dark">
              {{ scope.row.isOrphan ? '数据缺失' : '内容冲突' }}
            </el-tag>
          </template>
        </el-table-column>
        
        <el-table-column label="主键标识" min-width="180">
          <template #default="scope">
            <div class="id-cell">ID: <strong>{{ scope.row.id1 }}</strong></div>
            <div v-if="scope.row.id2" class="id-cell">ID2: <strong>{{ scope.row.id2 }}</strong></div>
          </template>
        </el-table-column>
        
        <el-table-column label="数据源状态" min-width="250">
          <template #default="scope">
            <div class="db-status-tags">
              <el-tag 
                v-for="db in ['mysql', 'oracle', 'sqlserver']" 
                :key="db"
                size="small"
                :type="getDbTagType(scope.row, db)"
                :effect="scope.row.dbData[db] ? 'plain' : 'light'"
                style="margin-right: 5px"
              >
                {{ formatDbNameSimple(db) }}: {{ scope.row.dbData[db] ? '存在' : '缺失' }}
              </el-tag>
            </div>
          </template>
        </el-table-column>
        
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="scope">
            <el-button type="primary" size="small" @click="openResolveDialog(scope.row)">
              解决{{ scope.row.isOrphan ? '缺失' : '冲突' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog 
      v-model="showResolveDialog" 
      :title="dialogTitle" 
      width="90%" 
      top="5vh"
    >
      <div v-if="currentConflict" class="resolve-container">
        
        <div class="conflict-meta">
          <el-alert 
            :title="guideText.title"
            :type="guideText.type"
            :description="guideText.desc"
            show-icon 
            :closable="false"
          />
        </div>

        <el-row :gutter="20" class="comparison-row">
          <el-col :span="8" v-for="dbName in ['mysql', 'oracle', 'sqlserver']" :key="dbName">
            
            <div 
              class="db-card" 
              :class="{ 
                'is-selected': chosenDb === dbName, 
                'is-empty': !currentConflict.dbData[dbName],
                'is-source-candidate': !!currentConflict.dbData[dbName]
              }"
              @click="selectDb(dbName)"
            >
              <div class="db-header">
                <span class="db-title">
                  <el-icon v-if="currentConflict.dbData[dbName]" color="#67C23A"><Check /></el-icon>
                  <el-icon v-else color="#909399"><Close /></el-icon>
                  {{ formatDbName(dbName) }}
                </span>
                
                <el-radio 
                  v-model="chosenDb" 
                  :label="dbName" 
                  :disabled="!currentConflict.dbData[dbName]"
                >
                  {{ chosenDb === dbName ? '以此为准' : '选择' }}
                </el-radio>
              </div>

              <div class="db-content">
                <template v-if="currentConflict.dbData[dbName]">
                  <div class="data-scroll-area">
                    <div v-for="(value, key) in filterDisplayData(currentConflict.dbData[dbName])" :key="key" class="data-row">
                      <span class="data-key">{{ key }}:</span>
                      <span class="data-value" :title="String(value)">{{ formatValue(value) }}</span>
                    </div>
                  </div>
                  <div class="action-hint" v-if="chosenDb === dbName">
                    <el-tag type="success" size="small">将以此数据覆盖其他库</el-tag>
                  </div>
                </template>
                <template v-else>
                  <div class="empty-state">
                    <el-empty description="该库缺失此记录" :image-size="60"></el-empty>
                    <div class="action-hint" v-if="chosenDb !== dbName && chosenDb">
                      <el-tag type="warning" size="small">将从 {{ formatDbNameSimple(chosenDb) }} 同步补全到这里</el-tag>
                    </div>
                  </div>
                </template>
              </div>
            </div>

          </el-col>
        </el-row>

      </div>
      
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="showResolveDialog = false">取消</el-button>
          <el-button type="primary" @click="confirmResolve" :loading="resolving" :disabled="!chosenDb">
            确认操作
          </el-button>
        </span>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Check, Close } from '@element-plus/icons-vue'
import { conflictStore } from '../stores/conflictStore'
import { syncApi, type ConflictReportDTO } from '../api/sync'

// --- 类型定义 ---

// 定义一个扩展类型，用于前端展示（增加 isOrphan 字段）
interface EnhancedConflict extends ConflictReportDTO {
  isOrphan: boolean;
}

// 提示信息的类型
interface GuideText {
  title: string;
  type: 'success' | 'warning' | 'info' | 'error';
  desc: string;
}

// --- 数据源 ---
const storeConflicts = computed(() => conflictStore.conflicts)

// 增强的数据列表：自动判断每条记录是“孤儿”还是“冲突”
const enhancedConflicts = computed<EnhancedConflict[]>(() => {
  return storeConflicts.value.map(item => {
    // 判断逻辑：如果 dbData 中有任何一个是 null，那就是孤儿/缺失数据
    const dbs = ['mysql', 'oracle', 'sqlserver']
    // 使用 Object.values 或者指定的 key 检查
    const hasNull = dbs.some(db => !item.dbData[db])
    return {
      ...item,
      isOrphan: hasNull
    }
  })
})

// --- 弹窗状态 ---
const showResolveDialog = ref(false)
// 【修改】将 any 替换为具体的扩展类型
const currentConflict = ref<EnhancedConflict | null>(null)
const chosenDb = ref('mysql')
const resolving = ref(false)

// --- 计算属性 ---

const dialogTitle = computed(() => {
  return currentConflict.value?.isOrphan ? '数据补全/同步' : '数据冲突解决'
})

// 动态生成操作指引文案
const guideText = computed<GuideText>(() => {
  if (!currentConflict.value) return { title: '', type: 'info', desc: '' }
  
  if (currentConflict.value.isOrphan) {
    return {
      title: '发现数据缺失（孤儿数据）',
      type: 'warning',
      desc: '请选择一个【存在数据】的数据库作为源。系统将把这条数据复制到缺失的数据库中。'
    }
  } else {
    return {
      title: '发现数据内容不一致',
      type: 'error',
      desc: '请选择一个【正确】的数据库作为基准。系统将用选中的数据强制覆盖其他所有数据库（慎重操作）。'
    }
  }
})

// --- 方法 ---

const clearAll = () => {
  ElMessageBox.confirm('确定要清空列表吗？这不会解决冲突，只是清除显示。', '警告', { type: 'warning' })
    .then(() => conflictStore.clearAll())
    .catch(() => {})
}

// 打开解决弹窗
// 【修改】参数 row 的类型改为 EnhancedConflict
const openResolveDialog = (row: EnhancedConflict) => {
  currentConflict.value = row
  
  // 智能选择默认库：
  if (row.dbData['mysql']) {
    chosenDb.value = 'mysql'
  } else if (row.dbData['oracle']) {
    chosenDb.value = 'oracle'
  } else if (row.dbData['sqlserver']) {
    chosenDb.value = 'sqlserver'
  }
  
  showResolveDialog.value = true
}

// 选择数据库 (点击卡片)
const selectDb = (dbName: string) => {
  if (currentConflict.value?.dbData[dbName]) {
    chosenDb.value = dbName
  }
}

// 确认解决
const confirmResolve = async () => {
  if (!currentConflict.value) return
  
  resolving.value = true
  try {
    const { tableName, id1, id2 } = currentConflict.value
    
    await syncApi.resolveConflict(tableName, {
      id1: id1,
      id2: id2,
      chosenDb: chosenDb.value
    })

    ElMessage.success('操作成功，数据已同步！')
    // 注意：这里需要移除对应的原始冲突对象，因为 EnhancedConflict 继承自 DTO，ID 是一样的
    conflictStore.removeConflict(currentConflict.value)
    showResolveDialog.value = false

  } catch (error) {
    console.error('解决冲突失败', error)
    ElMessage.error('操作失败，请检查后端服务')
  } finally {
    resolving.value = false
  }
}

// --- 辅助展示函数 ---

// 【修改】参数类型
const getDbTagType = (row: EnhancedConflict, dbName: string) => {
  if (!row.dbData[dbName]) return 'info'
  return 'success'
}

const formatDbName = (name: string) => {
  const map: Record<string, string> = {
    'mysql': 'MySQL (主库)',
    'oracle': 'Oracle',
    'sqlserver': 'SQL Server'
  }
  return map[name] || name.toUpperCase()
}

const formatDbNameSimple = (name: string) => {
  const map: Record<string, string> = { 'mysql': 'MySQL', 'oracle': 'Oracle', 'sqlserver': 'SQLServer' }
  return map[name] || name
}

// 过滤掉不需要展示的字段 (如hibernateLazyInitializer等)
// 【修改】参数类型改为 unknown，并在内部断言为 Record<string, unknown>
const filterDisplayData = (data: unknown): Record<string, unknown> => {
  if (!data || typeof data !== 'object') return {}
  
  // 安全的类型转换
  const dataObj = data as Record<string, unknown>;
  
  // 结构解构过滤
  const { hibernateLazyInitializer, handler, ...rest } = dataObj
  return rest
}

// 【修改】参数类型改为 unknown
const formatValue = (val: unknown) => {
  if (val === null || val === undefined) return 'null'
  if (typeof val === 'object') return JSON.stringify(val)
  return String(val)
}
</script>

<style scoped>
/* 完全使用您原始上传的 CSS 样式 
  未做任何修改
*/
.conflict-resolver {
  max-width: 1400px; /* 加宽页面以容纳三列对比 */
  margin: 0 auto;
  padding: 20px;
}

.page-header { margin-bottom: 24px; }
.card-header { display: flex; justify-content: space-between; align-items: center; }

/* 弹窗内部样式 */
.resolve-container {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.conflict-meta {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.meta-tags {
  display: flex;
  gap: 10px;
  margin-top: 5px;
}

/* 对比卡片样式 */
.db-card {
  border: 1px solid #dcdfe6;
  border-radius: 8px;
  padding: 15px;
  height: 100%; /* 让三列等高 */
  cursor: pointer;
  transition: all 0.3s;
  background-color: #fff;
  display: flex;
  flex-direction: column;
}

.db-card:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

.db-card.is-selected {
  border-color: #409eff;
  background-color: #ecf5ff;
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.2);
}

.db-card.is-empty {
  cursor: not-allowed;
  opacity: 0.7;
  background-color: #f5f7fa;
}

.db-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-bottom: 10px;
  border-bottom: 1px solid #ebeef5;
  margin-bottom: 10px;
  font-weight: bold;
  font-size: 16px;
}

.db-content {
  flex: 1;
  overflow-y: auto;
  max-height: 400px; /* 防止内容过长 */
  font-family: monospace; /* 代码风格字体，对齐数字 */
  font-size: 13px;
}

.data-row {
  display: flex;
  margin-bottom: 6px;
  padding: 4px;
  border-radius: 4px;
}
.data-row:hover {
  background-color: rgba(0,0,0,0.05);
}

.data-key {
  color: #909399;
  margin-right: 10px;
  min-width: 80px;
  text-align: right;
  font-weight: bold;
}

.data-value {
  color: #303133;
  word-break: break-all;
  flex: 1;
}

/* 强调主要属性 (可选优化) */
.data-row:first-child .data-value {
  color: #409eff;
  font-weight: bold;
}
</style>