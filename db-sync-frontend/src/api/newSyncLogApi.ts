// src/api/newSyncLogApi.ts

import http from './http';

// --- 1. 新的同步日志类型定义 (对应 new_SyncLog 实体) ---

export interface NewSyncLog {
  id: number; // 自增主键
  operation: string; // CREATE, UPDATE, DELETE
  tableName: string; // Student, Teacher, Course, SC, TC
  recordId: string; // 主键值
  sourceDb: string; // sqlserver, oracle, mysql
  targetDb: string; // 目标数据库，如 "oracle,mysql"
  status: string; // SUCCESS, FAILED, CONFLICT
  message: string; // 简化的描述或错误信息
  syncTime: string; // 同步时间
  operator?: string; // 操作者
  syncDuration?: number; // 同步耗时（毫秒）
}

// --- 2. 统计信息类型定义 ---

export interface NewSyncStatistics {
  todayOperations: number;
  statusCounts: Array<{ status: string; count: number }>;
  tableCounts?: Array<{ tableName: string; count: number }>; // 可选：表级别统计
}

// --- 3. 表级别统计信息 ---

export interface TableStatistics {
  todayTableOperations: number;
  tableStatusCounts: Array<{ status: string; count: number }>;
}

// --- 4. API 定义 ---

export const newSyncLogApi = {
  // ==================== 基础查询操作 ====================

  /**
   * 获取所有同步日志（最近的100条记录）
   */
  getAllSyncLogs: () => 
    http.get<NewSyncLog[]>('/sync-logs'),

  /**
   * 根据ID获取单条日志记录
   */
  getSyncLogById: (id: number) => 
    http.get<NewSyncLog>(`/sync-logs/${id}`),

  // ==================== 条件查询 ====================

  /**
   * 根据状态查询日志
   */
  getLogsByStatus: (status: string) => 
    http.get<NewSyncLog[]>(`/sync-logs/status/${status}`),

  /**
   * 根据表名查询日志
   */
  getLogsByTable: (tableName: string) => 
    http.get<NewSyncLog[]>(`/sync-logs/table/${tableName}`),

  /**
   * 根据操作类型查询日志
   */
  getLogsByOperation: (operation: string) => 
    http.get<NewSyncLog[]>(`/sync-logs/operation/${operation}`),

  /**
   * 根据源数据库查询日志
   */
  getLogsBySourceDb: (sourceDb: string) => 
    http.get<NewSyncLog[]>(`/sync-logs/source-db/${sourceDb}`),

  /**
   * 根据时间范围查询日志
   */
  getLogsByTimeRange: (startTime: string, endTime: string) => 
    http.get<NewSyncLog[]>(`/sync-logs/time-range?startTime=${startTime}&endTime=${endTime}`),

  // ==================== 复合查询 ====================

  /**
   * 根据表名和状态复合查询
   */
  getLogsByTableAndStatus: (tableName: string, status: string) => 
    http.get<NewSyncLog[]>(`/sync-logs/table/${tableName}/status/${status}`),

  // ==================== 统计信息 ====================

  /**
   * 获取同步统计信息
   */
  getSyncStatistics: () => 
    http.get<NewSyncStatistics>('/sync-logs/statistics/sync'),

  /**
   * 获取表级别统计信息
   */
  getTableStatistics: (tableName: string) => 
    http.get<TableStatistics>(`/sync-logs/statistics/table/${tableName}`),

  /**
   * 获取成功率统计
   */
  getSuccessRate: (tableName: string, startTime: string, endTime: string) => 
    http.get<number>(`/sync-logs/statistics/success-rate/${tableName}?startTime=${startTime}&endTime=${endTime}`),

  /**
   * 获取平均同步耗时
   */
  getAverageSyncDuration: (tableName: string) => 
    http.get<number>(`/sync-logs/statistics/average-duration/${tableName}`),

  // ==================== 高级查询 ====================

  /**
   * 搜索日志（根据关键词搜索消息内容）
   */
  searchLogsByMessage: (keyword: string) => 
    http.get<NewSyncLog[]>(`/sync-logs/search?keyword=${keyword}`),

  /**
   * 获取操作类型列表（用于前端下拉选择）
   */
  getOperationTypes: () => 
    http.get<string[]>('/sync-logs/operations'),

  /**
   * 获取表名列表（用于前端下拉选择）
   */
  getTableNames: () => 
    http.get<string[]>('/sync-logs/tables'),

  // ==================== 健康检查 ====================

  /**
   * 健康检查端点
   */
  healthCheck: () => 
    http.get<string>('/sync-logs/health'),
};

// --- 5. 类型转换辅助函数 (如果需要与旧系统兼容) ---

/**
 * 将新的同步日志转换为旧的同步日志格式 (用于兼容原有代码)
 */
export const convertNewSyncLogToOldFormat = (newLog: NewSyncLog) => {
  return {
    id: newLog.id,
    operationType: newLog.operation,
    entityType: newLog.tableName,
    entityId: newLog.recordId,
    sourceDatabase: newLog.sourceDb,
    description: newLog.message,
    status: newLog.status,
    errorMessage: newLog.status === 'FAILED' ? newLog.message : undefined,
    operationTime: newLog.syncTime,
    syncDuration: newLog.syncDuration,
  };
};

/**
 * 将新的统计信息转换为旧的统计信息格式 (用于兼容原有代码)
 */
export const convertNewStatisticsToOldFormat = (newStats: NewSyncStatistics) => {
  return {
    todayOperations: newStats.todayOperations,
    statusCounts: newStats.statusCounts,
  };
};