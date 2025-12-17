import http from './http';

// --- 1. 基础实体类型定义 (对应后端 Entity) ---

export interface Student {
  sno: string;
  sname: string;
  ssex: string;
  sage: number;
  sdept: string;
}

export interface Teacher {
  tno: string;
  tname: string;
  tsex: string;
  tage: number;
  ttitle: string;
  tsalary: number;
  tallowance: number;
  tdept: string;
}

export interface Course {
  cno: string;
  cname: string;
  chours: number;
}

// SC 和 TC 在查询时返回的是完整的嵌套对象
export interface SC {
  student: Student;
  course: Course;
  grade: number;
}

export interface TC {
  teacher: Teacher;
  course: Course;
}

// --- 2. 请求体类型定义 (为了消除 any 报错) ---

// 基础单表请求
export interface CreateStudentRequest {
  student: Student;
  sourceDb: string;
}

export interface CreateTeacherRequest {
  teacher: Teacher;
  sourceDb: string;
}

export interface CreateCourseRequest {
  course: Course;
  sourceDb: string;
}

// 复杂表请求 (后端需要嵌套 ID 结构)
// 对应 SC.java 中 student 和 course 是对象引用
export interface CreateSCRequest {
  sc: {
    student: { sno: string };
    course: { cno: string };
    grade: number;
  };
  sourceDb: string;
}

// 对应 TC.java 中 teacher 和 course 是对象引用
export interface CreateTCRequest {
  tc: {
    teacher: { tno: string };
    course: { cno: string };
  };
  sourceDb: string;
}

// --- 3. API 定义 ---

export const educationApi = {
  // ================= 学生 (Student) =================
  getStudents: () => 
    http.get<Student[]>('/students'),

  createStudent: (data: CreateStudentRequest) => 
    http.post<Student>('/students', data),

  updateStudent: (sno: string, data: CreateStudentRequest) => 
    http.put<Student>(`/students/${sno}`, data),

  deleteStudent: (sno: string, sourceDb: string) => 
    http.delete<void>(`/students/${sno}?sourceDb=${sourceDb}`),

  // ================= 教师 (Teacher) =================
  getTeachers: () => 
    http.get<Teacher[]>('/teachers'),

  createTeacher: (data: CreateTeacherRequest) => 
    http.post<Teacher>('/teachers', data),

  updateTeacher: (tno: string, data: CreateTeacherRequest) => 
    http.put<Teacher>(`/teachers/${tno}`, data),

  deleteTeacher: (tno: string, sourceDb: string) => 
    http.delete<void>(`/teachers/${tno}?sourceDb=${sourceDb}`),

  // ================= 课程 (Course) =================
  getCourses: () => 
    http.get<Course[]>('/courses'),

  createCourse: (data: CreateCourseRequest) => 
    http.post<Course>('/courses', data),

  updateCourse: (cno: string, data: CreateCourseRequest) => 
    http.put<Course>(`/courses/${cno}`, data),

  deleteCourse: (cno: string, sourceDb: string) => 
    http.delete<void>(`/courses/${cno}?sourceDb=${sourceDb}`),

  // ================= 选课 (SC) =================
  getSC: () => 
    http.get<SC[]>('/sc'),

  createSC: (data: CreateSCRequest) => 
    http.post<SC>('/sc', data),

  // SC 更新通常只更新成绩，参数通过 URL 传递
  updateSC: (sno: string, cno: string, grade: number, sourceDb: string) => 
    http.put<SC>(`/sc/${sno}/${cno}?grade=${grade}&sourceDb=${sourceDb}`, {}),

  deleteSC: (sno: string, cno: string, sourceDb: string) => 
    http.delete<void>(`/sc/${sno}/${cno}?sourceDb=${sourceDb}`),

  // ================= 授课 (TC) =================
  getTC: () => 
    http.get<TC[]>('/tc'),

  createTC: (data: CreateTCRequest) => 
    http.post<TC>('/tc', data),

  deleteTC: (tno: string, cno: string, sourceDb: string) => 
    http.delete<void>(`/tc/${tno}/${cno}?sourceDb=${sourceDb}`),
};