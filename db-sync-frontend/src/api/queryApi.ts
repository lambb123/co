import http from './http' // 假设您的 http.ts 默认导出了 axios 实例

// --- DTO 类型定义 (对应后端) ---

export interface StudentTranscriptDTO {
  sno: string
  sname: string
  cno: string
  cname: string
  grade: number
  tname: string
}

export interface TeacherRosterDTO {
  cno: string
  cname: string
  sno: string
  sname: string
}

export interface CourseInfoDTO {
  cno: string
  cname: string
  tname: string
  chours: number
}

// --- API 定义 ---

export const queryApi = {
  // 1. 学生查成绩单
  getStudentTranscript(sno: string) {
    return http.get<StudentTranscriptDTO[]>(`/query/student/${sno}/transcript`)
  },

  // 2. 老师查花名册
  getTeacherRoster(tno: string) {
    return http.get<TeacherRosterDTO[]>(`/query/teacher/${tno}/roster`)
  },

  // 3. 全校课表
  getAllCourses() {
    return http.get<CourseInfoDTO[]>(`/query/courses/all`)
  }
}