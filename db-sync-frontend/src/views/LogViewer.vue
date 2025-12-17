<template>
  <div class="log-viewer">
    <div class="page-header">
      <h1>日志查看</h1>
      <p>查看系统操作日志和同步记录</p>
    </div>

    <el-card>
      <template #header>
        <div class="card-header">
          <span>系统日志</span>
          <div class="header-actions">
            <el-button :icon="Refresh" circle @click="refreshLogs" :loading="loading" title="刷新日志" />
            
            <el-button type="primary" @click="exportLogs" :disabled="syncLogs.length === 0">
              <el-icon class="el-icon--left"><Download /></el-icon>
              导出日志
            </el-button>
          </div>
        </div>
      </template>

      <el-table 
        :data="syncLogs" 
        style="width: 100%" 
        v-loading="loading"
        :default-sort="{ prop: 'operationTime', order: 'descending' }"
        stripe
        border
        fit 
      >
        <el-table-column 
          prop="operationTime" 
          label="时间" 
          width="180" 
          sortable 
          header-align="center"
          align="center"
        >
          <template #default="scope">
            {{ formatTime(scope.row.operationTime) }}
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
              {{ scope.row.status }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column 
          prop="sourceDatabase" 
          label="源数据库" 
          width="120" 
          header-align="center"
          align="center"
        >
          <template #default="scope">
            <el-tag type="info" size="small">{{ scope.row.sourceDatabase }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column 
          prop="operationType" 
          label="操作" 
          min-width="100" 
          header-align="center"
        />

        <el-table-column 
          label="实体信息" 
          min-width="180" 
          header-align="center"
        >
          <template #default="scope">
            <span class="entity-info">{{ scope.row.entityType }} #{{ scope.row.entityId }}</span>
          </template>
        </el-table-column>

        <el-table-column 
          prop="description" 
          label="日志描述" 
          min-width="300" 
          show-overflow-tooltip 
          header-align="center"
        >
          <template #default="scope">
            <span>{{ scope.row.description }}</span>
            <span v-if="scope.row.errorMessage" class="error-text">
              (错误: {{ scope.row.errorMessage }})
            </span>
          </template>
        </el-table-column>

        <el-table-column 
          prop="syncDuration" 
          label="耗时" 
          align="right" 
          header-align="center"
          class-name="last-column" >
          <template #default="scope">
            <span :class="{ 'slow-op': (scope.row.syncDuration || 0) > 1000 }">
              {{ scope.row.syncDuration ? scope.row.syncDuration + ' ms' : '-' }}
            </span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { storeToRefs } from 'pinia'
import { useQuestionStore } from '../stores/questionStore'
import { ElMessage } from 'element-plus'
import { Download, Refresh } from '@element-plus/icons-vue'
// 确保引用的 SyncLog 接口中的 entityId 已在 api/syncApi.ts 中改为 string
import type { SyncLog } from '../api/syncApi' 

// 1. 接入 Pinia Store
const store = useQuestionStore()
const { syncLogs, loading } = storeToRefs(store)

// 2. 初始化加载数据
onMounted(() => {
  refreshLogs()
})

const refreshLogs = async () => {
  try {
    await store.fetchSyncLogs()
  } catch (error) {
    console.error('日志加载失败', error)
  }
}

// 3. 状态映射 
const getStatusType = (status: string) => {
  const types: { [key: string]: string } = {
    'SUCCESS': 'success',
    'FAILED': 'danger',
    'CONFLICT': 'warning'
  }
  return types[status] || 'info'
}

// 4. 时间格式化
const formatTime = (timeStr: string) => {
  if (!timeStr) return '-'
  return new Date(timeStr).toLocaleString()
}

// 5. 导出 CSV 功能 (针对 String ID 优化)
const exportLogs = () => {
  if (syncLogs.value.length === 0) {
    ElMessage.warning('暂无日志可导出')
    return
  }

  try {
    const headers = ['ID', '时间', '状态', '源数据库', '操作', '实体类型', '实体ID', '描述', '错误信息', '耗时(ms)']
    
    const rows = syncLogs.value.map(log => [
      log.id,
      log.operationTime,
      log.status,
      log.sourceDatabase,
      log.operationType,
      log.entityType,
      // 【修改点】添加 \t 前缀，强制 Excel 将其识别为文本，防止长编号被转为科学计数法
      `"\t${log.entityId}"`, 
      `"${(log.description || '').replace(/"/g, '""')}"`,
      `"${(log.errorMessage || '').replace(/"/g, '""')}"`,
      log.syncDuration
    ])

    const csvContent = '\uFEFF' + [headers.join(','), ...rows.map(r => r.join(','))].join('\n')
    
    const blob = new Blob([csvContent], { type: 'text/csv;charset=utf-8;' })
    const link = document.createElement('a')
    const url = URL.createObjectURL(blob)
    
    link.setAttribute('href', url)
    link.setAttribute('download', `sync_logs_${new Date().toISOString().slice(0,10)}.csv`)
    link.style.visibility = 'hidden'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    
    ElMessage.success('日志导出成功')
  } catch (e) {
    ElMessage.error('导出失败')
    console.error(e)
  }
}
</script>

<style scoped>
.log-viewer {
  max-width: 1200px;
  margin: 0 auto;
}

.page-header {
  margin-bottom: 24px;
}

/* ... 保持其他样式不变 ... */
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

.header-actions {
  display: flex;
  gap: 10px;
}

.entity-info {
  font-family: monospace;
  color: #606266;
}

.error-text {
  color: #f56c6c;
  margin-left: 8px;
  font-size: 12px;
}

.slow-op {
  color: #e6a23c;
  font-weight: bold;
}
</style>