// src/api/sync.ts
import httpClient from './http';
// 1. 引入你在 educationApi.ts 中定义的所有实体接口
import type { Student, Teacher, Course, SC, TC } from './educationApi';

// --- 数据类型定义 ---

export interface ConflictReportDTO {
  tableName: string;
  id1: string;
  id2: string | null;
  conflictDbs: string[];
  
  // 2. 【修改】将 any 替换为具体的联合类型
  // 含义：key 是数据库名(string)，value 是具体的实体对象或者 null
  dbData: Record<string, Student | Teacher | Course | SC | TC | null>; 
}

export interface ResolveConflictRequest {
  id1: string;
  id2?: string | null;
  chosenDb: string;
}

// 统计数据结构 (保持不变)
export interface TodayStats {
  date: string;
  totalEntries: number;
  successCount: number;
  failureCount: number;
  successRate: string;
  totalTasks: number;
  currentHealthStatus?: string;
}

export interface TableStat {
  tableName: string;
  date: string;
  totalEntries: number;
  successCount: number;
  failureCount: number;
  successRate: string;
  averageDuration: string;
}

export interface TaskExecution {
  taskName: string;
  startTime: string;
  endTime: string;
  entryCount: number;
  successCount: number;
  failureCount: number;
  successRate: string;
  averageDuration: string;
}

// --- API 方法 (保持不变) ---

export const syncApi = {
  getTodayStats: () => httpClient.get<TodayStats>('/sync-stats/today'),
  getTableStats: () => httpClient.get<TableStat[]>('/sync-stats/tables'),
  getTaskExecutions: () => httpClient.get<TaskExecution[]>('/sync-stats/task-executions'),

  syncStudents: (sourceDb: string = 'mysql') => httpClient.post<ConflictReportDTO[]>('/students/sync/all', null, { params: { sourceDb } }),
  syncTeachers: (sourceDb: string = 'mysql') => httpClient.post<ConflictReportDTO[]>('/teachers/sync/all', null, { params: { sourceDb } }),
  syncCourses: (sourceDb: string = 'mysql') => httpClient.post<ConflictReportDTO[]>('/courses/sync/all', null, { params: { sourceDb } }),
  syncSC: (sourceDb: string = 'mysql') => httpClient.post<ConflictReportDTO[]>('/sc/sync/all', null, { params: { sourceDb } }),
  syncTC: (sourceDb: string = 'mysql') => httpClient.post<ConflictReportDTO[]>('/tc/sync/all', null, { params: { sourceDb } }),

  resolveConflict: (tableName: string, data: ResolveConflictRequest) => {
    let url = '';
    switch (tableName.toLowerCase()) {
      case 'student': url = '/students/resolve'; break;
      case 'teacher': url = '/teachers/resolve'; break;
      case 'course':  url = '/courses/resolve'; break;
      case 'sc':      url = '/sc/resolve'; break;
      case 'tc':      url = '/tc/resolve'; break;
      default: throw new Error(`Unknown table: ${tableName}`);
    }
    return httpClient.post(url, data);
  }
};