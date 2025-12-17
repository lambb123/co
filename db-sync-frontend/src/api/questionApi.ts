import http from './http';

export interface Question {
  // 【核心变更】移除 id，新增 questionNo
  // id?: number;
  questionNo: string; // 题目编号 (如 Q2025001)
  content: string;
  type: string;
  difficulty: string;
}

export interface CreateQuestionRequest {
  question: Question;
  sourceDb: string; // 'mysql' | 'oracle' | 'sqlserver'
}

// 试题相关API
export const questionApi = {
  // 获取所有试题
  getAllQuestions: () => http.get<Question[]>('/questions'),
  
  // 根据题目编号获取试题 (参数改为 string)
  getQuestionById: (questionNo: string) => http.get<Question>(`/questions/${questionNo}`),
  
  // 新增试题
  createQuestion: (data: CreateQuestionRequest) => 
    http.post<Question>('/questions', data),
  
  // 更新试题 (参数改为 string)
  updateQuestion: (questionNo: string, data: CreateQuestionRequest) => 
    http.put<Question>(`/questions/${questionNo}`, data),
  
  // 删除试题 (参数改为 string)
  deleteQuestion: (questionNo: string, sourceDb: string) => 
    http.delete<void>(`/questions/${questionNo}?sourceDb=${sourceDb}`),
  
  // 从指定数据库获取试题
  getQuestionsFromDatabase: (database: string) => 
    http.get<Question[]>(`/questions/database/${database}`),
  
  // 检查数据一致性 (参数改为 string)
  checkConsistency: (questionNo: string) => 
    http.get<string>(`/questions/${questionNo}/consistency`),
  
  // 根据类型查询
  getQuestionsByType: (type: string) => 
    http.get<Question[]>(`/questions/type/${type}`),
  
  // 根据难度查询
  getQuestionsByDifficulty: (difficulty: string) => 
    http.get<Question[]>(`/questions/difficulty/${difficulty}`),
};