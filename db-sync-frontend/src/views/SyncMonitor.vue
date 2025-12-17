<template>
  <div class="sync-monitor">
    <div class="page-header">
      <div class="header-content">
        <div>
          <h1>同步监控中心</h1>
          <p>实时监控多数据库同步状态与性能指标</p>
        </div>
        
        <div class="header-actions">
          <el-button 
            type="primary" 
            size="large" 
            :loading="isSyncing" 
            @click="openSyncDialog"
          >
            <el-icon class="el-icon--left"><VideoPlay /></el-icon>
            {{ isSyncing ? '正在全量同步...' : '立即触发全量同步' }}
          </el-button>
        </div>
      </div>
    </div>

    <el-row :gutter="20" style="margin-bottom: 20px;">
      <el-col :span="6"><div class="stat-card"><div class="label">今日同步总数</div><div class="value">{{ todayStats.totalEntries }}</div></div></el-col>
      <el-col :span="6"><div class="stat-card"><div class="label">成功次数</div><div class="value success">{{ todayStats.successCount }}</div></div></el-col>
      <el-col :span="6"><div class="stat-card"><div class="label">失败次数</div><div class="value danger">{{ todayStats.failureCount }}</div></div></el-col>
      <el-col :span="6"><div class="stat-card"><div class="label">整体成功率</div><div class="value primary">{{ todayStats.successRate }}</div></div></el-col>
    </el-row>

    <el-card shadow="hover" class="mb-20">
      <template #header>
        <div class="card-header">
          <span>各表同步状态详情</span>
          <el-button type="primary" link @click="refreshStats" :loading="loading"><el-icon><Refresh /></el-icon> 刷新数据</el-button>
        </div>
      </template>
      <el-table :data="tableStats" style="width: 100%" v-loading="loading" stripe>
        
        <el-table-column prop="tableName" label="数据表" width="150">
          <template #default="scope">
            <el-tag effect="dark" type="info">{{ scope.row.tableName }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column label="健康状态" width="120">
          <template #default="scope">
            <el-tag :type="(scope.row.currentHealthStatus === '健康' || !scope.row.currentHealthStatus) ? 'success' : 'warning'">
              {{ scope.row.currentHealthStatus || '健康' }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="totalEntries" label="同步记录数" align="center" />
        <el-table-column prop="successCount" label="成功" align="center" class-name="text-success"/>
        <el-table-column prop="failureCount" label="失败" align="center" class-name="text-danger"/>
        
        <el-table-column prop="successRate" label="成功率" align="center">
          <template #default="scope">
            <el-progress 
              :percentage="parseFloat(scope.row.successRate)" 
              :status="parseFloat(scope.row.successRate) === 100 ? 'success' : 'exception'"
            />
          </template>
        </el-table-column>
        
        <el-table-column prop="averageDuration" label="平均耗时" align="right" />
      </el-table>
    </el-card>

    <el-card shadow="hover">
      <template #header><span>最近任务执行日志</span></template>
      <div class="log-container" v-loading="loading">
        <el-empty v-if="taskLogs.length === 0" description="暂无日志" />
        <div v-for="(log, index) in taskLogs" :key="index" class="log-item">
          <div class="log-left"><span class="log-time">{{ formatTime(log.startTime) }}</span><span class="log-name">{{ log.taskName }}</span></div>
          <div class="log-right"><span class="log-info">耗时: {{ log.averageDuration }}</span><el-tag size="small" :type="log.failureCount > 0 ? 'danger' : 'success'">{{ log.failureCount > 0 ? '失败 ' + log.failureCount : '全部成功' }}</el-tag></div>
        </div>
      </div>
    </el-card>

    <el-dialog v-model="syncDialogVisible" title="启动全量同步" width="400px">
      <div style="padding: 20px 0;">
        <p style="margin-bottom: 12px; font-weight: bold;">请选择此次同步的“正确”数据源 (Source DB)：</p>
        <p style="font-size: 12px; color: #909399; margin-bottom: 20px;">系统将以选定数据库的数据为准，覆盖其他数据库中缺失的数据。</p>
        
        <el-radio-group v-model="selectedSourceDb" style="display: flex; flex-direction: column; gap: 10px;">
          <el-radio label="mysql" size="large" border>MySQL</el-radio>
          <el-radio label="sqlserver" size="large" border>SQL Server</el-radio>
          <el-radio label="oracle" size="large" border>Oracle</el-radio>
        </el-radio-group>
      </div>
      <template #footer>
        <span class="dialog-footer">
          <el-button @click="syncDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleConfirmSync" :loading="isSyncing">
            确认开始同步
          </el-button>
        </span>
      </template>
    </el-dialog>

  </div>
</template>

<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { ElMessage, ElNotification } from 'element-plus'
import { Refresh, VideoPlay } from '@element-plus/icons-vue'
import { syncApi, type TableStat, type TaskExecution, type TodayStats, type ConflictReportDTO } from '../api/sync'
import { conflictStore } from '../stores/conflictStore' 

// --- 状态定义 ---
const loading = ref(false)
const isSyncing = ref(false)

// 弹窗控制
const syncDialogVisible = ref(false)
const selectedSourceDb = ref('mysql')

// 数据源 (保持原有)
const tableStats = ref<TableStat[]>([])
const taskLogs = ref<TaskExecution[]>([])
const todayStats = ref<TodayStats>({ date: '', totalEntries: 0, successCount: 0, failureCount: 0, successRate: '0%', totalTasks: 0 })

// --- 方法 ---

// 打开同步弹窗
const openSyncDialog = () => {
  syncDialogVisible.value = true
}

// 确认并执行同步 (修改了此处逻辑)
const handleConfirmSync = async () => {
  syncDialogVisible.value = false
  isSyncing.value = true
  
  try {
    const source = selectedSourceDb.value
    ElMessage.info(`开始以 ${source} 为源库同步所有数据...`)

    // 并行调用
    const results = await Promise.allSettled([
      syncApi.syncStudents(source),
      syncApi.syncTeachers(source),
      syncApi.syncCourses(source),
      syncApi.syncSC(source),
      syncApi.syncTC(source)
    ])

    let totalConflicts = 0 // 实际的内容冲突
    let totalOrphans = 0   // 孤儿数据（缺失）
    let hasError = false
    const detailsArr: string[] = []

    results.forEach((res, index) => {
      const tables = ['Student', 'Teacher', 'Course', 'SC', 'TC']
      const tableName = tables[index]

      if (res.status === 'fulfilled') {
        const reports = res.value as ConflictReportDTO[]
        
        if (reports && reports.length > 0) {
          // 1. 分类统计：哪些是孤儿，哪些是冲突
          const dbs = ['mysql', 'oracle', 'sqlserver']
          const currentOrphansCount = reports.filter(r => dbs.some(db => !r.dbData[db])).length
          const currentConflictsCount = reports.length - currentOrphansCount

          totalOrphans += currentOrphansCount
          totalConflicts += currentConflictsCount

          // 2. 构造详情文案，如 "Student: 2冲突+3缺失"
          let detailStr = tableName + ': '
          const parts = []
          if (currentConflictsCount > 0) parts.push(`${currentConflictsCount}冲突`)
          if (currentOrphansCount > 0) parts.push(`${currentOrphansCount}缺失`)
          detailStr += parts.join('+')
          
          detailsArr.push(detailStr)
          
          // 3. 存入 Store
          conflictStore.addConflicts(reports)
        }
      } else {
        hasError = true
        console.error(`${tableName} 同步失败:`, res.reason)
      }
    })

    if (hasError) {
      ElMessage.warning('同步完成，但部分表存在网络异常，请查看控制台')
    } else {
      if (totalConflicts > 0 || totalOrphans > 0) {
        // 根据是否有缺失/冲突动态生成标题
        const title = totalOrphans > 0 ? '同步完成，发现数据缺失' : '同步完成，发现冲突'
        
        ElNotification({
          title: title,
          message: `共发现 ${totalConflicts} 个内容冲突，${totalOrphans} 个数据缺失。\n详情：(${detailsArr.join('; ')})。\n已添加至“冲突解决”页面。`,
          type: 'warning',
          duration: 0 // 不自动关闭，让用户看清楚
        })
      } else {
        ElMessage.success('全量同步完成，数据完全一致，无冲突！')
      }
    }

    setTimeout(() => refreshStats(), 1000)

  } catch (error) {
    console.error('同步异常', error)
    ElMessage.error('触发同步失败')
  } finally {
    isSyncing.value = false
  }
}

// 获取统计 (保持不变)
const refreshStats = async () => {
  loading.value = true
  try {
    const [statsData, tablesData, logsData] = await Promise.all([
      syncApi.getTodayStats(),
      syncApi.getTableStats(),
      syncApi.getTaskExecutions()
    ])
    todayStats.value = statsData
    tableStats.value = tablesData
    taskLogs.value = logsData
  } catch (error) { console.error(error) } finally { loading.value = false }
}

const formatTime = (timeStr: string) => timeStr ? timeStr.replace('T', ' ').split('.')[0] : ''

onMounted(() => {
  refreshStats()
})
</script>

<style scoped>
.sync-monitor { max-width: 1400px; margin: 0 auto; padding: 20px; }
.page-header { background: #fff; padding: 20px; border-radius: 8px; box-shadow: 0 2px 12px rgba(0,0,0,0.05); margin-bottom: 24px; }
.header-content { display: flex; justify-content: space-between; align-items: center; }
.stat-card { background: #fff; padding: 20px; border-radius: 8px; text-align: center; box-shadow: 0 2px 12px rgba(0,0,0,0.05); }
.stat-card .value { font-size: 28px; font-weight: bold; }
.stat-card .value.success { color: #67C23A; }
.stat-card .value.danger { color: #F56C6C; }
.log-container { max-height: 400px; overflow-y: auto; }
.log-item { display: flex; justify-content: space-between; padding: 12px; border-bottom: 1px solid #EBEEF5; }
</style>