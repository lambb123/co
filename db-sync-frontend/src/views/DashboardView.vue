<template>
  <div class="dashboard">
    <div class="page-header">
      <h1>系统仪表盘</h1>
      <p>多数据库同步系统概览</p>
    </div>

    <!-- 统计卡片 -->
    <el-row :gutter="20" class="stats-cards">
      <el-col :xs="12" :sm="6" :lg="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background-color: #409EFF;">
              <el-icon><Document /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">156</div>
              <div class="stat-label">试题总数</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6" :lg="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background-color: #67C23A;">
              <el-icon><SuccessFilled /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">98%</div>
              <div class="stat-label">同步成功率</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6" :lg="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background-color: #E6A23C;">
              <el-icon><Warning /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">5</div>
              <div class="stat-label">待解决冲突</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6" :lg="6">
        <el-card class="stat-card">
          <div class="stat-content">
            <div class="stat-icon" style="background-color: #909399;">
              <el-icon><Clock /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">2.3s</div>
              <div class="stat-label">平均同步耗时</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 数据库状态 -->
    <el-row :gutter="20" class="database-status">
      <el-col :span="24">
        <el-card class="status-card">
          <template #header>
            <div class="card-header">
              <span>数据库连接状态</span>
            </div>
          </template>
          <el-row :gutter="20">
            <el-col :xs="24" :sm="8" :lg="8">
              <div class="db-status-item">
                <el-tag type="success" size="large">MySQL</el-tag>
                <div class="status-indicator connected"></div>
                <span class="status-text">已连接</span>
              </div>
            </el-col>
            <el-col :xs="24" :sm="8" :lg="8">
              <div class="db-status-item">
                <el-tag type="success" size="large">Oracle</el-tag>
                <div class="status-indicator connected"></div>
                <span class="status-text">已连接</span>
              </div>
            </el-col>
            <el-col :xs="24" :sm="8" :lg="8">
              <div class="db-status-item">
                <el-tag type="success" size="large">SQL Server</el-tag>
                <div class="status-indicator connected"></div>
                <span class="status-text">已连接</span>
              </div>
            </el-col>
          </el-row>
        </el-card>
      </el-col>
    </el-row>

    <!-- 快速操作 -->
    <el-row :gutter="20" class="quick-actions">
      <el-col :span="24">
        <el-card class="actions-card">
          <template #header>
            <div class="card-header">
              <span>快速操作</span>
            </div>
          </template>
          <el-space wrap>
            <el-button type="primary" @click="$router.push('/questions')">
              <el-icon><Plus /></el-icon>
              新增试题
            </el-button>
            <el-button type="success" @click="handleManualSync">
              <el-icon><Refresh /></el-icon>
              手动同步
            </el-button>
            <el-button type="warning" @click="$router.push('/conflicts')">
              <el-icon><Warning /></el-icon>
              查看冲突
            </el-button>
            <el-button type="info" @click="$router.push('/logs')">
              <el-icon><Collection /></el-icon>
              查看日志
            </el-button>
          </el-space>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus'
import {
  Document,
  SuccessFilled,
  Warning,
  Clock,
  Plus,
  Refresh,
  Collection
} from '@element-plus/icons-vue'

const handleManualSync = () => {
  ElMessage.success('已触发手动同步操作')
  // 这里将来会调用后端的同步API
}
</script>

<style scoped>
.dashboard {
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

.stats-cards {
  margin-bottom: 20px;
}

.stat-card {
  border-radius: 8px;
}

.stat-content {
  display: flex;
  align-items: center;
}

.stat-icon {
  width: 60px;
  height: 60px;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-right: 16px;
}

.stat-icon .el-icon {
  font-size: 24px;
  color: white;
}

.stat-value {
  font-size: 24px;
  font-weight: bold;
  color: #303133;
  line-height: 1;
  margin-bottom: 4px;
}

.stat-label {
  font-size: 14px;
  color: #909399;
}

.database-status,
.quick-actions {
  margin-bottom: 20px;
}

.card-header {
  font-weight: 600;
  color: #303133;
}

.db-status-item {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px 0;
}

.status-indicator {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin: 0 12px;
}

.status-indicator.connected {
  background-color: #67C23A;
}

.status-text {
  color: #606266;
  font-size: 14px;
}

.actions-card {
  border-radius: 8px;
}

/* 响应式设计 */
@media (max-width: 768px) {
  .stats-cards .el-col {
    margin-bottom: 16px;
  }
  
  .db-status-item {
    padding: 16px 0;
  }
}
</style>