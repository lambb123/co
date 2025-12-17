import { defineStore } from 'pinia';
import type { Question, CreateQuestionRequest } from '../api/questionApi';
import type { SyncLog, SyncStatistics } from '../api/syncApi';
import { questionApi } from '../api/questionApi';
import { syncApi } from '../api/syncApi';
import { ElMessage } from 'element-plus';

export const useQuestionStore = defineStore('question', {
  state: () => ({
    questions: [] as Question[],
    currentQuestion: null as Question | null,
    syncLogs: [] as SyncLog[],
    loading: false,
    selectedDatabase: 'mysql' // 默认选择的数据库
  }),

  actions: {
    // 获取所有试题
    async fetchQuestions() {
      this.loading = true;
      try {
        const response = await questionApi.getAllQuestions();
        this.questions = response as Question[];
      } catch (error) {
        ElMessage.error('获取试题列表失败');
        throw error;
      } finally {
        this.loading = false;
      }
    },

    // 新增试题
    async createQuestion(question: Question, sourceDb: string) {
      this.loading = true;
      try {
        const request: CreateQuestionRequest = { question, sourceDb };
        const response = await questionApi.createQuestion(request);
        ElMessage.success('试题创建成功');
        return response as Question;
      } catch (error) {
        ElMessage.error('创建试题失败');
        throw error;
      } finally {
        this.loading = false;
      }
    },

    // 更新试题 (参数类型已变更)
    async updateQuestion(questionNo: string, question: Question, sourceDb: string) {
      this.loading = true;
      try {
        const request: CreateQuestionRequest = { question, sourceDb };
        const response = await questionApi.updateQuestion(questionNo, request);
        ElMessage.success('试题更新成功');
        return response as Question;
      } catch (error) {
        ElMessage.error('更新试题失败');
        throw error;
      } finally {
        this.loading = false;
      }
    },

    // 删除试题 (参数类型已变更)
    async deleteQuestion(questionNo: string, sourceDb: string) {
      this.loading = true;
      try {
        await questionApi.deleteQuestion(questionNo, sourceDb);
        ElMessage.success('试题删除成功');
        // 从本地列表中移除 (使用 questionNo 过滤)
        this.questions = this.questions.filter(q => q.questionNo !== questionNo);
      } catch (error) {
        ElMessage.error('删除试题失败');
        throw error;
      } finally {
        this.loading = false;
      }
    },

    // 获取同步日志
    async fetchSyncLogs() {
      this.loading = true;
      try {
        const response = await syncApi.getRecentLogs();
        this.syncLogs = response as SyncLog[];
      } catch (error) {
        ElMessage.error('获取同步日志失败');
        throw error;
      } finally {
        this.loading = false;
      }
    },

    // 获取同步统计
    async fetchSyncStatistics() {
      try {
        const response = await syncApi.getSyncStatistics();
        return response as SyncStatistics;
      } catch (error) {
        ElMessage.error('获取同步统计失败');
        throw error;
      }
    },

    // 检查数据一致性 (参数类型已变更)
    async checkConsistency(questionNo: string) {
      try {
        const response = await questionApi.checkConsistency(questionNo);
        return response as string;
      } catch (error) {
        ElMessage.error('检查一致性失败');
        throw error;
      }
    },

    // 从指定数据库获取试题
    async fetchQuestionsFromDatabase(database: string) {
      this.loading = true;
      try {
        const response = await questionApi.getQuestionsFromDatabase(database);
        return response as Question[];
      } catch (error) {
        ElMessage.error(`从${database}获取试题失败`);
        throw error;
      } finally {
        this.loading = false;
      }
    },

    // 根据类型查询试题
    async fetchQuestionsByType(type: string) {
      this.loading = true;
      try {
        const response = await questionApi.getQuestionsByType(type);
        return response as Question[];
      } catch (error) {
        ElMessage.error(`根据类型${type}查询试题失败`);
        throw error;
      } finally {
        this.loading = false;
      }
    },

    // 根据难度查询试题
    async fetchQuestionsByDifficulty(difficulty: string) {
      this.loading = true;
      try {
        const response = await questionApi.getQuestionsByDifficulty(difficulty);
        return response as Question[];
      } catch (error) {
        ElMessage.error(`根据难度${difficulty}查询试题失败`);
        throw error;
      } finally {
        this.loading = false;
      }
    }
  },

  getters: {
    questionsByType: (state) => (type: string) => {
      return state.questions.filter(q => q.type === type);
    },
    
    questionsByDifficulty: (state) => (difficulty: string) => {
      return state.questions.filter(q => q.difficulty === difficulty);
    },
    
    syncStats: (state) => {
      const success = state.syncLogs.filter(log => log.status === 'SUCCESS').length;
      const failed = state.syncLogs.filter(log => log.status === 'FAILED').length;
      const conflict = state.syncLogs.filter(log => log.status === 'CONFLICT').length;
      
      return { success, failed, conflict, total: state.syncLogs.length };
    }
  }
});