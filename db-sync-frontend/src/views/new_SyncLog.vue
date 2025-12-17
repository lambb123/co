<template>
  <div class="new-log-viewer">
    <div class="page-header">
      <h1>同步日志监控</h1>
      <p>查看五表同步操作日志和监控记录</p>
    </div>

    <el-card class="filter-card" shadow="never">
      <el-form :model="queryParams" inline>
        <el-form-item label="表名">
          <el-select 
            v-model="queryParams.tableName" 
            placeholder="选择数据表" 
            clearable
            @change="handleFilter"
            style="width: 190px"
          >
            <el-option label="全部" value="" />
            <el-option v-for="table in tableNames" :key="table" :label="table" :value="table" />
          </el-select>
        </el-form-item>

        <el-form-item label="操作类型">
          <el-select 
            v-model="queryParams.operation" 
            placeholder="选择操作类型" 
            clearable
            @change="handleFilter"
            style="width: 190px"
          >
            <el-option label="全部" value="" />
            <el-option v-for="op in operationTypes" :key="op" :label="op" :value="op" />
          </el-select>
        </el-form-item>

        <el-form-item label="状态">
          <el-select 
            v-model="queryParams.status" 
            placeholder="选择状态" 
            clearable
            @change="handleFilter"
            style="width: 190px"
          >
            <el-option label="全部" value="" />
            <el-option label="成功" value="SUCCESS" />
            <el-option label="失败" value="FAILED" />
            <el-option label="冲突" value="CONFLICT" />
          </el-select>
        </el-form-item>

        <el-form-item label="源数据库">
          <el-select 
            v-model="queryParams.sourceDb" 
            placeholder="选择源数据库" 
            clearable
            @change="handleFilter"
            style="width: 190px"
          >
            <el-option label="全部" value="" />
            <el-option label="MySQL" value="mysql" />
            <el-option label="Oracle" value="oracle" />
            <el-option label="SQL Server" value="sqlserver" />
          </el-select>
        </el-form-item>

        <el-form-item>
          <el-button type="primary" @click="handleFilter">查询</el-button>
          <el-button @click="resetFilter">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>同步日志记录</span>
          <div class="header-actions">
            <el-button :icon="Refresh" circle @click="refreshLogs" :loading="loading" title="刷新日志" />
            
            <el-button type="primary" @click="exportLogs" :disabled="logData.length === 0">
              <el-icon class="el-icon--left"><Download /></el-icon>
              导出日志
            </el-button>
          </div>
        </div>
      </template>

      <el-table 
        :data="displayedLogs" 
        style="width: 100%" 
        v-loading="loading"
        :default-sort="{ prop: 'syncTime', order: 'descending' }"
        stripe
        border
        fit 
      >
        <el-table-column 
          prop="syncTime" 
          label="同步时间" 
          width="180" 
          sortable 
          header-align="center"
          align="center"
        >
          <template #default="scope">
            {{ formatTime(scope.row.syncTime) }}
          </template>
        </el-table-column>
        
        <el-table-column 
          prop="status" 
          label="状态" 
          width="100" 
          header-align="center"
          align="center"
        >
          <template #default="scope">
            <el-tag :type="getStatusType(scope.row.status)" effect="light">
              {{ getStatusText(scope.row.status) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column 
          prop="tableName" 
          label="数据表" 
          width="120" 
          header-align="center"
          align="center"
        >
          <template #default="scope">
            <el-tag type="info" size="small">{{ scope.row.tableName }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column 
          prop="operation" 
          label="操作类型" 
          width="120" 
          header-align="center"
          align="center"
        >
          <template #default="scope">
            <el-tag :type="getOperationType(scope.row.operation)" size="small">
              {{ scope.row.operation }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column 
          prop="recordId" 
          label="记录ID" 
          width="150" 
          header-align="center"
          align="center"
        >
          <template #default="scope">
            <span class="record-id">#{{ scope.row.recordId }}</span>
          </template>
        </el-table-column>

        <el-table-column 
          prop="sourceDb" 
          label="源数据库" 
          width="120" 
          header-align="center"
          align="center"
        >
          <template #default="scope">
            <el-tag :type="getDatabaseType(scope.row.sourceDb)" size="small">
              {{ scope.row.sourceDb ? scope.row.sourceDb.toUpperCase() : '-' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column 
          prop="targetDb" 
          label="目标数据库" 
          width="150" 
          header-align="center"
          align="center"
        >
          <template #default="scope">
            <div class="target-dbs">
              <el-tag 
                v-for="db in getTargetDatabases(scope.row.targetDb)" 
                :key="db"
                :type="getDatabaseType(db)"
                size="small"
                class="target-db-tag"
              >
                {{ db.toUpperCase() }}
              </el-tag>
            </div>
          </template>
        </el-table-column>

        <el-table-column 
          prop="message" 
          label="日志信息" 
          min-width="250" 
          show-overflow-tooltip 
          header-align="center"
        >
          <template #default="scope">
            <span>{{ scope.row.message }}</span>
          </template>
        </el-table-column>

        <el-table-column 
          prop="operator" 
          label="操作者" 
          width="120" 
          header-align="center"
          align="center"
        >
          <template #default="scope">
            <span>{{ scope.row.operator || '系统' }}</span>
          </template>
        </el-table-column>

        <el-table-column 
          prop="syncDuration" 
          label="耗时(ms)" 
          align="right" 
          width="120"
          header-align="center"
        >
          <template #default="scope">
            <span :class="{ 
              'fast-op': (scope.row.syncDuration || 0) < 500,
              'slow-op': (scope.row.syncDuration || 0) > 1000 
            }">
              {{ scope.row.syncDuration || '-' }}
            </span>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-container">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="total"
          layout="total, sizes, prev, pager, next, jumper"
          @size-change="handleSizeChange"
          @current-change="handleCurrentChange"
        />
      </div>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Download, Refresh } from '@element-plus/icons-vue'
import { newSyncLogApi, type NewSyncLog } from '@/api/newSyncLogApi'

// --- 响应式数据 ---
const loading = ref(false)
const logData = ref<NewSyncLog[]>([])
const tableNames = ref<string[]>([])
const operationTypes = ref<string[]>([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(20)

// 查询参数
const queryParams = ref({
  tableName: '',
  operation: '',
  status: '',
  sourceDb: ''
})

// --- 计算属性 ---

// ★★★ 核心修改点 2: 添加真正的前端分页逻辑 ★★★
const displayedLogs = computed(() => {
  // 如果没有数据，返回空数组
  if (!logData.value || logData.value.length === 0) {
    return []
  }
  
  // 计算开始索引和结束索引
  const startIndex = (currentPage.value - 1) * pageSize.value
  const endIndex = startIndex + pageSize.value
  
  // 对原始数据进行切片，只返回当前页的数据
  return logData.value.slice(startIndex, endIndex)
})

// --- 生命周期 ---
onMounted(() => {
  loadLogs()
  loadFilterOptions()
})

// --- 方法 ---

// 加载日志数据
const loadLogs = async () => {
  loading.value = true
  try {
    const data = await newSyncLogApi.getAllSyncLogs()
    logData.value = data || []
    total.value = logData.value.length
    // ★ 加载新数据后，重置回第一页，防止页码溢出
    currentPage.value = 1 
  } catch (error) {
    console.error('加载日志失败', error)
    ElMessage.error('加载日志失败')
  } finally {
    loading.value = false
  }
}

// 加载过滤器选项
const loadFilterOptions = async () => {
  try {
    const [tables, operations] = await Promise.all([
      newSyncLogApi.getTableNames(),
      newSyncLogApi.getOperationTypes()
    ])
    tableNames.value = tables || []
    operationTypes.value = operations || []
  } catch (error) {
    console.error('加载过滤器选项失败', error)
  }
}

// 处理过滤
const handleFilter = () => {
  currentPage.value = 1
  loadFilteredLogs()
}

// 重置过滤器
const resetFilter = () => {
  queryParams.value = {
    tableName: '',
    operation: '',
    status: '',
    sourceDb: ''
  }
  currentPage.value = 1
  loadLogs()
}

// 加载过滤后的日志
const loadFilteredLogs = async () => {
  loading.value = true
  try {
    let data
    const { tableName, operation, status, sourceDb } = queryParams.value
    
    if (tableName && status) {
      data = await newSyncLogApi.getLogsByTableAndStatus(tableName, status)
    } else if (tableName) {
      data = await newSyncLogApi.getLogsByTable(tableName)
    } else if (operation) {
      data = await newSyncLogApi.getLogsByOperation(operation)
    } else if (status) {
      data = await newSyncLogApi.getLogsByStatus(status)
    } else if (sourceDb) {
      data = await newSyncLogApi.getLogsBySourceDb(sourceDb)
    } else {
      data = await newSyncLogApi.getAllSyncLogs()
    }
    
    logData.value = data || []
    total.value = logData.value.length
    // ★ 过滤后也建议重置到第一页
    currentPage.value = 1
  } catch (error) {
    console.error('加载过滤日志失败', error)
    ElMessage.error('加载日志失败')
  } finally {
    loading.value = false
  }
}

// 刷新日志
const refreshLogs = () => {
  if (Object.values(queryParams.value).some(val => val !== '')) {
    loadFilteredLogs()
  } else {
    loadLogs()
  }
}

// 分页大小改变
const handleSizeChange = (newSize: number) => {
  pageSize.value = newSize
  currentPage.value = 1 // 改变每页大小时，通常回到第一页
}

// 当前页改变
const handleCurrentChange = (newPage: number) => {
  currentPage.value = newPage
  // 此时 displayedLogs 会自动重新计算，视图会自动更新
}

// 状态类型映射
const getStatusType = (status: string) => {
  const types: { [key: string]: string } = {
    'SUCCESS': 'success',
    'FAILED': 'danger',
    'CONFLICT': 'warning'
  }
  return types[status] || 'info'
}

// 状态文本映射
const getStatusText = (status: string) => {
  const texts: { [key: string]: string } = {
    'SUCCESS': '成功',
    'FAILED': '失败',
    'CONFLICT': '冲突'
  }
  return texts[status] || status
}

// 操作类型样式
const getOperationType = (operation: string) => {
  const types: { [key: string]: string } = {
    'CREATE': 'success',
    'UPDATE': 'warning',
    'DELETE': 'danger'
  }
  return types[operation] || 'info'
}

// 数据库类型样式
const getDatabaseType = (db: string) => {
  const types: { [key: string]: string } = {
    'mysql': 'success',
    'oracle': 'warning',
    'sqlserver': 'primary'
  }
  return types[db] || 'info'
}

// 解析目标数据库
const getTargetDatabases = (targetDb: string): string[] => {
  if (!targetDb) return []
  return targetDb.split(',').map(db => db.trim())
}

// 时间格式化
const formatTime = (timeStr: string) => {
  if (!timeStr) return '-'
  return new Date(timeStr).toLocaleString()
}

// 导出CSV功能
const exportLogs = async () => {
  if (logData.value.length === 0) {
    ElMessage.warning('暂无日志可导出')
    return
  }

  try {
    await ElMessageBox.confirm('确定要导出当前日志数据吗？', '导出确认', {
      type: 'info'
    })

    const headers = ['ID', '同步时间', '状态', '数据表', '操作类型', '记录ID', '源数据库', '目标数据库', '操作者', '日志信息', '耗时(ms)']
    
    const rows = logData.value.map(log => [
      log.id,
      log.syncTime,
      log.status,
      log.tableName,
      log.operation,
      `"\t${log.recordId}"`,
      log.sourceDb,
      `"${log.targetDb}"`,
      log.operator || '系统',
      `"${(log.message || '').replace(/"/g, '""')}"`,
      log.syncDuration || ''
    ])

    const csvContent = '\uFEFF' + [headers.join(','), ...rows.map(r => r.join(','))].join('\n')
    
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' })
    const link = document.createElement('a')
    const url = URL.createObjectURL(blob)
    
    link.setAttribute('href', url)
    link.setAttribute('download', `new_sync_logs_${new Date().toISOString().slice(0,10)}.csv`)
    link.style.visibility = 'hidden'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    
    ElMessage.success('日志导出成功')
  } catch (e) {
    if (e !== 'cancel') {
      ElMessage.error('导出失败')
      console.error(e)
    }
  }
}
</script>

<style scoped>
.new-log-viewer {
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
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

.filter-card {
  margin-bottom: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.record-id {
  font-family: monospace;
  color: #606266;
  font-size: 12px;
}

.target-dbs {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.target-db-tag {
  margin-right: 4px;
}

.fast-op {
  color: #67c23a;
  font-weight: bold;
}

.slow-op {
  color: #e6a23c;
  font-weight: bold;
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

:deep(.el-table .cell) {
  word-break: break-word;
}
</style>