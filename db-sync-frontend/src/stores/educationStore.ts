// src/stores/educationStore.ts

import { defineStore } from 'pinia';
import { ElMessage } from 'element-plus';
import { educationApi } from '../api/educationApi';
import type {
  Student,
  Teacher,
  Course,
  SC,
  TC,
  CreateStudentRequest,
  CreateTeacherRequest,
  CreateCourseRequest,
  CreateSCRequest,
  CreateTCRequest,
} from '../api/educationApi';

// --- 1. State 类型定义 ---
export interface EducationState {
  students: Student[];
  teachers: Teacher[];
  courses: Course[];
  scList: SC[];
  tcList: TC[];
  loading: boolean;
}

// --- 2. Pinia Store 定义 ---
export const useEducationStore = defineStore('education', {
  // --- State ---
  state: (): EducationState => ({
    students: [],
    teachers: [],
    courses: [],
    scList: [],
    tcList: [],
    loading: false,
  }),

  // --- Getters (可选，用于衍生状态) ---
  getters: {
    // 例如：获取学生总数
    studentCount: (state) => state.students.length,
    // 例如：获取课程总数
    courseCount: (state) => state.courses.length,
  },

  // --- Actions ---
  actions: {
    setLoading(status: boolean) {
      this.loading = status;
    },

    // ==================== 学生 (Student) 操作 ====================

    async fetchStudents() {
      this.setLoading(true);
      try {
        const response = await educationApi.getStudents();
        this.students = response as Student[];
      } catch (error) {
        console.error('获取学生列表失败:', error);
        ElMessage.error('获取学生列表失败！');
      } finally {
        this.setLoading(false);
      }
    },

    async createStudent(data: CreateStudentRequest) {
      this.setLoading(true);
      try {
        await educationApi.createStudent(data);
        ElMessage.success('新增学生成功！');
        await this.fetchStudents();
      } catch (error) {
        console.error('新增学生失败:', error);
        ElMessage.error('新增学生失败，请检查数据和日志！');
      } finally {
        this.setLoading(false);
      }
    },

    async updateStudent(sno: string, data: CreateStudentRequest) {
      this.setLoading(true);
      try {
        await educationApi.updateStudent(sno, data);
        ElMessage.success('更新学生信息成功！');
        await this.fetchStudents();
      } catch (error) {
        console.error('更新学生信息失败:', error);
        ElMessage.error('更新学生信息失败，请检查日志！');
      } finally {
        this.setLoading(false);
      }
    },

    async deleteStudent(sno: string, sourceDb: string) {
      this.setLoading(true);
      try {
        await educationApi.deleteStudent(sno, sourceDb);
        ElMessage.success(`学生 ${sno} 删除成功！`);
        await this.fetchStudents();
      } catch (error) {
        console.error('删除学生失败:', error);
        ElMessage.error('删除学生失败，请检查日志！');
      } finally {
        this.setLoading(false);
      }
    },

    // ==================== 教师 (Teacher) 操作 ====================

    async fetchTeachers() {
      this.setLoading(true);
      try {
        const response = await educationApi.getTeachers();
        this.teachers = response as Teacher[];
      } catch (error) {
        console.error('获取教师列表失败:', error);
        ElMessage.error('获取教师列表失败！');
      } finally {
        this.setLoading(false);
      }
    },

    async createTeacher(data: CreateTeacherRequest) {
      this.setLoading(true);
      try {
        await educationApi.createTeacher(data);
        ElMessage.success('新增教师成功！');
        await this.fetchTeachers();
      } catch (error) {
        console.error('新增教师失败:', error);
        ElMessage.error('新增教师失败，请检查数据和日志！');
      } finally {
        this.setLoading(false);
      }
    },

    async updateTeacher(tno: string, data: CreateTeacherRequest) {
      this.setLoading(true);
      try {
        await educationApi.updateTeacher(tno, data);
        ElMessage.success('更新教师信息成功！');
        await this.fetchTeachers();
      } catch (error) {
        console.error('更新教师信息失败:', error);
        ElMessage.error('更新教师信息失败，请检查日志！');
      } finally {
        this.setLoading(false);
      }
    },

    async deleteTeacher(tno: string, sourceDb: string) {
      this.setLoading(true);
      try {
        await educationApi.deleteTeacher(tno, sourceDb);
        ElMessage.success(`教师 ${tno} 删除成功！`);
        await this.fetchTeachers();
      } catch (error) {
        console.error('删除教师失败:', error);
        ElMessage.error('删除教师失败，请检查日志！');
      } finally {
        this.setLoading(false);
      }
    },

    // ==================== 课程 (Course) 操作 ====================

    async fetchCourses() {
      this.setLoading(true);
      try {
        const response = await educationApi.getCourses();
        this.courses = response as Course[];
      } catch (error) {
        console.error('获取课程列表失败:', error);
        ElMessage.error('获取课程列表失败！');
      } finally {
        this.setLoading(false);
      }
    },

    async createCourse(data: CreateCourseRequest) {
      this.setLoading(true);
      try {
        await educationApi.createCourse(data);
        ElMessage.success('新增课程成功！');
        await this.fetchCourses();
      } catch (error) {
        console.error('新增课程失败:', error);
        ElMessage.error('新增课程失败，请检查数据和日志！');
      } finally {
        this.setLoading(false);
      }
    },

    async updateCourse(cno: string, data: CreateCourseRequest) {
      this.setLoading(true);
      try {
        await educationApi.updateCourse(cno, data);
        ElMessage.success('更新课程信息成功！');
        await this.fetchCourses();
      } catch (error) {
        console.error('更新课程信息失败:', error);
        ElMessage.error('更新课程信息失败，请检查日志！');
      } finally {
        this.setLoading(false);
      }
    },

    async deleteCourse(cno: string, sourceDb: string) {
      this.setLoading(true);
      try {
        await educationApi.deleteCourse(cno, sourceDb);
        ElMessage.success(`课程 ${cno} 删除成功！`);
        await this.fetchCourses();
      } catch (error) {
        console.error('删除课程失败:', error);
        ElMessage.error('删除课程失败，请检查日志！');
      } finally {
        this.setLoading(false);
      }
    },

    // ==================== 选课 (SC) 操作 ====================

    async fetchSCList() {
      this.setLoading(true);
      try {
        const response = await educationApi.getSC();
        this.scList = response as SC[];
      } catch (error) {
        console.error('获取选课列表失败:', error);
        ElMessage.error('获取选课列表失败！');
      } finally {
        this.setLoading(false);
      }
    },

    async createSC(data: CreateSCRequest) {
      this.setLoading(true);
      try {
        await educationApi.createSC(data);
        ElMessage.success('新增选课记录成功！');
        await this.fetchSCList();
      } catch (error) {
        console.error('新增选课记录失败:', error);
        ElMessage.error('新增选课记录失败，请检查数据和日志！');
      } finally {
        this.setLoading(false);
      }
    },

    async updateSC(sno: string, cno: string, grade: number, sourceDb: string) {
      this.setLoading(true);
      try {
        await educationApi.updateSC(sno, cno, grade, sourceDb);
        ElMessage.success('更新选课成绩成功！');
        await this.fetchSCList();
      } catch (error) {
        console.error('更新选课成绩失败:', error);
        ElMessage.error('更新选课成绩失败，请检查日志！');
      } finally {
        this.setLoading(false);
      }
    },

    async deleteSC(sno: string, cno: string, sourceDb: string) {
      this.setLoading(true);
      try {
        await educationApi.deleteSC(sno, cno, sourceDb);
        ElMessage.success(`选课记录 (Sno:${sno}, Cno:${cno}) 删除成功！`);
        await this.fetchSCList();
      } catch (error) {
        console.error('删除选课记录失败:', error);
        ElMessage.error('删除选课记录失败，请检查日志！');
      } finally {
        this.setLoading(false);
      }
    },

    // ==================== 授课 (TC) 操作 ====================

    async fetchTCList() {
      this.setLoading(true);
      try {
        const response = await educationApi.getTC();
        this.tcList = response as TC[];
      } catch (error) {
        console.error('获取授课列表失败:', error);
        ElMessage.error('获取授课列表失败！');
      } finally {
        this.setLoading(false);
      }
    },

    async createTC(data: CreateTCRequest) {
      this.setLoading(true);
      try {
        await educationApi.createTC(data);
        ElMessage.success('新增授课记录成功！');
        await this.fetchTCList();
      } catch (error) {
        console.error('新增授课记录失败:', error);
        ElMessage.error('新增授课记录失败，请检查数据和日志！');
      } finally {
        this.setLoading(false);
      }
    },

    async deleteTC(tno: string, cno: string, sourceDb: string) {
      this.setLoading(true);
      try {
        await educationApi.deleteTC(tno, cno, sourceDb);
        ElMessage.success(`授课记录 (Tno:${tno}, Cno:${cno}) 删除成功！`);
        await this.fetchTCList();
      } catch (error) {
        console.error('删除授课记录失败:', error);
        ElMessage.error('删除授课记录失败，请检查日志！');
      } finally {
        this.setLoading(false);
      }
    },
  },
});