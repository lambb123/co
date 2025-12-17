import http from './http';

export interface SyncLog {
  id: number; // 日志本身的ID还是自增数字，这个不需要改
  operationType: string;
  entityType: string;
  
  // 【核心变更】实体ID改为 string，以适配 questionNo
  entityId: string; 
  
  sourceDatabase: string;
  description: string;
  status: string;
  errorMessage?: string;
  operationTime: string;
  syncDuration?: number;
}

// 新增同步统计接口
export interface SyncStatistics {
  todayOperations: number;
  statusCounts: Array<{ status: string; count: number }>;
}

// 同步相关API
export const syncApi = {
  // 获取最近的同步日志
  getRecentLogs: () => http.get<SyncLog[]>('/sync/logs'),
  
  // 根据状态获取日志
  getLogsByStatus: (status: string) => 
    http.get<SyncLog[]>(`/sync/logs/status/${status}`),
  
  // 获取同步统计
  getSyncStatistics: () => http.get<SyncStatistics>('/sync/statistics'),
  
  // 手动触发批量同步
  triggerBatchSync: (sourceDb: string) => 
    http.post<void>(`/sync/batch?sourceDb=${sourceDb}`),
};