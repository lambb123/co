<template>
  <div class="education-manager">
    <div class="page-header">
      <h1>教务数据管理中心</h1>
      <p>统一管理学生、教师、课程及关联数据，支持多库实时同步</p>
    </div>

    <el-card shadow="never">
      <template #header>
        <div class="card-toolbar">
          <div class="left-panel">
            <span class="label">当前管理对象：</span>
            <el-select 
              v-model="currentType" 
              placeholder="请选择数据表" 
              size="large" 
              style="width: 200px"
              @change="handleTypeChange"
            >
              <el-option label="学生表 (Student)" value="student" />
              <el-option label="教师表 (Teacher)" value="teacher" />
              <el-option label="课程表 (Course)" value="course" />
              <el-option label="选课表 (SC)" value="sc" />
              <el-option label="授课表 (TC)" value="tc" />
            </el-select>

            <el-button 
              type="success" 
              size="large" 
              style="margin-left: 10px"
              @click="queryDialogVisible = true"
            >
              <el-icon style="margin-right: 5px"><Search /></el-icon>
              高级多表查询
            </el-button>
          </div>
          
          <el-button 
            v-if="canEdit"
            type="primary" 
            size="large" 
            @click="openDialog('create')"
          >
            <el-icon style="margin-right: 5px"><Plus /></el-icon>
            新增{{ currentConfig.label }}
          </el-button>
        </div>
      </template>

      <el-table 
        :data="tableData" 
        v-loading="loading" 
        border 
        style="width: 100%"
      >
        <el-table-column 
          v-for="col in currentConfig.columns" 
          :key="col.prop"
          :prop="col.prop"
          :label="col.label"
          :width="col.width"
          :min-width="col.minWidth || 120"
          sortable
          resizable
        >
          <template #default="scope">
            {{ getColumnValue(scope.row, col.prop) }}
          </template>
        </el-table-column>

        <el-table-column label="操作" width="180" fixed="right">
          <template #default="scope">
            <el-button 
              v-if="canEdit" 
              link type="primary" 
              @click="openDialog('edit', scope.row)"
            >
              修改
            </el-button>
            <el-button 
              v-if="canEdit" 
              link type="danger" 
              @click="handleDelete(scope.row)"
            >
              删除
            </el-button>
            <span v-if="!canEdit" class="no-permission-text">只读模式</span>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog 
      v-model="dialogVisible" 
      :title="(dialogMode === 'create' ? '新增' : '修改') + currentConfig.label"
      width="500px"
      @closed="resetForm"
    >
      <el-form :model="formData" :rules="formRules" label-width="100px" ref="formRef">
        
        <el-form-item 
          v-for="field in currentConfig.fields" 
          :key="field.prop" 
          :label="field.label" 
          :prop="field.prop"
          :required="true"
        >
          <el-input 
            v-if="field.type === 'text'"
            v-model="formData[field.prop as keyof FormData]"
            :disabled="dialogMode === 'edit' && field.isKey"
            :placeholder="'请输入' + field.label"
          />
          <el-input-number 
            v-else-if="field.type === 'number'"
            v-model="formData[field.prop as keyof FormData]"
            style="width: 100%"
          />
          <el-select 
            v-else-if="field.type === 'select'"
            v-model="formData[field.prop as keyof FormData]"
            style="width: 100%"
          >
            <template v-if="field.type === 'select' && field.options">
              <el-option v-for="opt in field.options" :key="opt" :label="opt" :value="opt" />
            </template>
          </el-select>
        </el-form-item>

        <el-divider />
        
        <el-form-item label="源数据库" prop="sourceDb" required>
          <el-radio-group v-model="formData.sourceDb">
            <el-radio label="mysql">MySQL</el-radio>
            <el-radio label="oracle">Oracle</el-radio>
            <el-radio label="sqlserver">SQL Server</el-radio>
          </el-radio-group>
          <div class="tips">操作将优先在源库执行，并同步至其他库</div>
        </el-form-item>

      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">确认提交</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="queryDialogVisible"
      title="高级数据透视 (多表联合查询)"
      width="900px"
      @closed="clearQueryResults"
      destroy-on-close
    >
      <el-tabs v-model="activeQueryTab" type="border-card" @tab-change="clearQueryResults">
        
        <el-tab-pane label="学生成绩单" name="transcript">
          <div class="query-panel">
            <div class="search-bar">
              <el-input 
                v-model="queryParams.sno" 
                placeholder="请输入学生学号 (例如: S001)" 
                style="width: 300px" 
                clearable 
                @keyup.enter="handleAdvancedQuery"
              >
                <template #prepend>学号</template>
              </el-input>
              <el-button type="primary" :loading="queryLoading" @click="handleAdvancedQuery">
                <el-icon><Search /></el-icon> 查询
              </el-button>
            </div>
            
            <el-table :data="transcriptList" border stripe height="400">
              <el-table-column prop="sno" label="学号" width="100" />
              <el-table-column prop="sname" label="姓名" width="100" />
              <el-table-column prop="cno" label="课程号" width="100" />
              <el-table-column prop="cname" label="课程名" min-width="150" />
              <el-table-column prop="tname" label="授课教师" width="120" />
              <el-table-column prop="grade" label="成绩" width="100" fixed="right">
                <template #default="{ row }">
                  <el-tag :type="getGradeType(row.grade)">{{ row.grade }}</el-tag>
                </template>
              </el-table-column>
            </el-table>
          </div>
        </el-tab-pane>

        <el-tab-pane label="教师花名册" name="roster">
          <div class="query-panel">
            <div class="search-bar">
              <el-input 
                v-model="queryParams.tno" 
                placeholder="请输入教师工号 (例如: T001)" 
                style="width: 300px" 
                clearable
                @keyup.enter="handleAdvancedQuery"
              >
                <template #prepend>工号</template>
              </el-input>
              <el-button type="primary" :loading="queryLoading" @click="handleAdvancedQuery">
                <el-icon><Search /></el-icon> 查询
              </el-button>
            </div>

            <el-table :data="rosterList" border stripe height="400">
              <el-table-column prop="cno" label="课程号" width="100" />
              <el-table-column prop="cname" label="课程名" min-width="150" />
              <el-table-column prop="sno" label="学生学号" width="120" />
              <el-table-column prop="sname" label="学生姓名" width="120" />
            </el-table>
          </div>
        </el-tab-pane>

        <el-tab-pane label="全校课表" name="schedule">
          <div class="query-panel">
            <div class="search-bar">
              <span class="info-text">查看全校所有开设课程及任课教师信息</span>
              <el-button type="primary" :loading="queryLoading" @click="handleAdvancedQuery">
                <el-icon><Refresh /></el-icon> 刷新数据
              </el-button>
            </div>

            <el-table :data="scheduleList" border stripe height="400">
              <el-table-column prop="cno" label="课程号" width="100" />
              <el-table-column prop="cname" label="课程名" min-width="200" />
              <el-table-column prop="chours" label="学时" width="100" />
              <el-table-column prop="tname" label="任课教师" width="150" />
            </el-table>
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { useUserStore } from '@/stores/userStore'
import { ref, computed, onMounted, nextTick } from 'vue';
import { storeToRefs } from 'pinia';
import { useEducationStore } from '@/stores/educationStore';
import { educationApi } from '@/api/educationApi';
import { queryApi } from '@/api/queryApi'; // 【新增】引入查询API
import { ElMessage, ElMessageBox } from 'element-plus';
import { Plus, Search, Refresh } from '@element-plus/icons-vue'; // 【新增】引入图标
import type { Student, Teacher, Course, SC, TC } from '@/api/educationApi';
import type { CreateStudentRequest, CreateTeacherRequest, CreateCourseRequest, CreateSCRequest, CreateTCRequest } from '@/api/educationApi';
import type { StudentTranscriptDTO, TeacherRosterDTO, CourseInfoDTO } from '@/api/queryApi'; // 【新增】引入查询DTO

// 定义实体类型
type EntityType = 'student' | 'teacher' | 'course' | 'sc' | 'tc';

// 定义表单数据类型
interface StudentFormData extends Omit<Student, 'sage'> {
  sage?: number;
  sourceDb: string;
}

interface TeacherFormData extends Omit<Teacher, 'tage' | 'tsalary' | 'tallowance'> {
  tage?: number;
  tsalary?: number;
  tallowance?: number;
  sourceDb: string;
}

interface CourseFormData extends Omit<Course, 'chours'> {
  chours?: number;
  sourceDb: string;
}

interface SCFormData {
  sno: string;
  cno: string;
  grade?: number;
  sourceDb: string;
}

interface TCFormData {
  tno: string;
  cno: string;
  sourceDb: string;
}

// 使用索引签名类型
interface FormDataMap {
  student: StudentFormData;
  teacher: TeacherFormData;
  course: CourseFormData;
  sc: SCFormData;
  tc: TCFormData;
}

type FormData = FormDataMap[EntityType];

// --- Store ---
const store = useEducationStore();
const userStore = useUserStore()
const { students, teachers, courses, scList, tcList, loading } = storeToRefs(store);

// --- 状态 ---
const currentType = ref<EntityType>('student');
const dialogVisible = ref(false);
const dialogMode = ref<'create' | 'edit'>('create');
const submitting = ref(false);
const formData = ref<FormData>({} as FormData);
const formRef = ref();

// +++ 验证规则 +++
const formRules = ref({
  sourceDb: [
    { required: true, message: '请选择源数据库', trigger: 'change' }
  ]
});

// --- 高级查询相关状态 【新增】 ---
const queryDialogVisible = ref(false);
const activeQueryTab = ref<'transcript' | 'roster' | 'schedule'>('transcript');
const queryLoading = ref(false);

const queryParams = ref({
  sno: '',
  tno: ''
});

const transcriptList = ref<StudentTranscriptDTO[]>([]);
const rosterList = ref<TeacherRosterDTO[]>([]);
const scheduleList = ref<CourseInfoDTO[]>([]);

// --- 计算属性 ---
const tableData = computed(() => {
  switch (currentType.value) {
    case 'student': return students.value;
    case 'teacher': return teachers.value;
    case 'course': return courses.value;
    case 'sc': return scList.value;
    case 'tc': return tcList.value;
    default: return [];
  }
});

const canEdit = computed(() => {
  return userStore.isAdmin()
})

// --- 配置定义 ---
interface ColumnConfig {
  prop: string;
  label: string;
  width?: number;
  minWidth?: number;
}

interface FieldConfig {
  prop: string;
  label: string;
  type: 'text' | 'number' | 'select';
  isKey?: boolean;
  options?: string[];
}

interface EntityConfig {
  label: string;
  columns: ColumnConfig[];
  fields: FieldConfig[];
}

const configs: Record<EntityType, EntityConfig> = {
  student: {
    label: '学生',
    columns: [
      { prop: 'sno', label: '学号', width: 120 },
      { prop: 'sname', label: '姓名', width: 120 },
      { prop: 'ssex', label: '性别', width: 80 },
      { prop: 'sage', label: '年龄', width: 80 },
      { prop: 'sdept', label: '院系', minWidth: 150 },
    ],
    fields: [
      { prop: 'sno', label: '学号', type: 'text', isKey: true },
      { prop: 'sname', label: '姓名', type: 'text' },
      { prop: 'ssex', label: '性别', type: 'select', options: ['男', '女'] },
      { prop: 'sage', label: '年龄', type: 'number' },
      { prop: 'sdept', label: '院系', type: 'text' },
    ]
  },
  teacher: {
    label: '教师',
    columns: [
      { prop: 'tno', label: '工号', width: 120 },
      { prop: 'tname', label: '姓名', width: 120 },
      { prop: 'tsex', label: '性别', width: 80 },
      { prop: 'ttitle', label: '职称', width: 120 },
      { prop: 'tsalary', label: '工资', width: 120 },
      { prop: 'tdept', label: '院系', minWidth: 150 },
    ],
    fields: [
      { prop: 'tno', label: '工号', type: 'text', isKey: true },
      { prop: 'tname', label: '姓名', type: 'text' },
      { prop: 'tsex', label: '性别', type: 'select', options: ['男', '女'] },
      { prop: 'tage', label: '年龄', type: 'number' },
      { prop: 'ttitle', label: '职称', type: 'text' },
      { prop: 'tsalary', label: '工资', type: 'number' },
      { prop: 'tallowance', label: '津贴', type: 'number' },
      { prop: 'tdept', label: '院系', type: 'text' },
    ]
  },
  course: {
    label: '课程',
    columns: [
      { prop: 'cno', label: '课程号', width: 120 },
      { prop: 'cname', label: '课程名', minWidth: 200 },
      { prop: 'chours', label: '学时', width: 100 },
    ],
    fields: [
      { prop: 'cno', label: '课程号', type: 'text', isKey: true },
      { prop: 'cname', label: '课程名', type: 'text' },
      { prop: 'chours', label: '学时', type: 'number' },
    ]
  },
  sc: {
    label: '选课记录',
    columns: [
      { prop: 'student.sno', label: '学号', width: 120 },
      { prop: 'student.sname', label: '学生姓名', width: 120 },
      { prop: 'course.cno', label: '课程号', width: 120 },
      { prop: 'course.cname', label: '课程名', minWidth: 150 },
      { prop: 'grade', label: '成绩', width: 100 },
    ],
    fields: [
      { prop: 'sno', label: '学号', type: 'text', isKey: true },
      { prop: 'cno', label: '课程号', type: 'text', isKey: true },
      { prop: 'grade', label: '成绩', type: 'number' },
    ]
  },
  tc: {
    label: '授课记录',
    columns: [
      { prop: 'teacher.tno', label: '工号', width: 120 },
      { prop: 'teacher.tname', label: '教师姓名', width: 120 },
      { prop: 'course.cno', label: '课程号', width: 120 },
      { prop: 'course.cname', label: '课程名', minWidth: 150 },
    ],
    fields: [
      { prop: 'tno', label: '工号', type: 'text', isKey: true },
      { prop: 'cno', label: '课程号', type: 'text', isKey: true },
    ]
  }
};

const currentConfig = computed(() => configs[currentType.value]);

// --- 生命周期 ---
onMounted(() => {
  fetchData();
});

// --- 基础 CRUD 方法 ---
const fetchData = async () => {
  switch (currentType.value) {
    case 'student': await store.fetchStudents(); break;
    case 'teacher': await store.fetchTeachers(); break;
    case 'course': await store.fetchCourses(); break;
    case 'sc': await store.fetchSCList(); break;
    case 'tc': await store.fetchTCList(); break;
  }
};

const handleTypeChange = () => {
  fetchData();
};

const getColumnValue = (row: unknown, prop: string): string => {
  if (typeof row !== 'object' || row === null) return '';
  let current: unknown = row;
  const keys = prop.split('.');
  for (const key of keys) {
    if (current === null || current === undefined) return '';
    if (typeof current === 'object') {
      const curObj = current as Record<string, unknown>;
      current = curObj[key as keyof typeof curObj];
    } else {
      return '';
    }
  }
  let result = String(current ?? '');
  if (prop === 'ssex' || prop === 'tsex') {
    const genderMap: { [key: string]: string } = { 'M': '男', 'F': '女' };
    result = genderMap[result] || result;
  }
  return result;
};

const openDialog = (mode: 'create' | 'edit', row?: unknown) => {
  dialogMode.value = mode;
  // 初始化表单
  switch (currentType.value) {
    case 'student':
      formData.value = { sourceDb: 'mysql', sno: '', sname: '', ssex: '', sage: undefined, sdept: '' } as StudentFormData;
      break;
    case 'teacher':
      formData.value = { sourceDb: 'mysql', tno: '', tname: '', tsex: '', tage: undefined, ttitle: '', tsalary: undefined, tallowance: undefined, tdept: '' } as TeacherFormData;
      break;
    case 'course':
      formData.value = { sourceDb: 'mysql', cno: '', cname: '', chours: undefined } as CourseFormData;
      break;
    case 'sc':
      formData.value = { sourceDb: 'mysql', sno: '', cno: '', grade: undefined } as SCFormData;
      break;
    case 'tc':
      formData.value = { sourceDb: 'mysql', tno: '', cno: '' } as TCFormData;
      break;
  }

  // 数据回填
  if (mode === 'edit' && row) {
    if (currentType.value === 'sc' && isSC(row)) {
      formData.value = { sourceDb: 'mysql', sno: row.student.sno, cno: row.course.cno, grade: row.grade } as SCFormData;
    } else if (currentType.value === 'tc' && isTC(row)) {
      formData.value = { sourceDb: 'mysql', tno: row.teacher.tno, cno: row.course.cno } as TCFormData;
    } else if (currentType.value === 'student' && isStudent(row)) {
      formData.value = { ...row, sourceDb: 'mysql' } as StudentFormData;
    } else if (currentType.value === 'teacher' && isTeacher(row)) {
      formData.value = { ...row, sourceDb: 'mysql' } as TeacherFormData;
    } else if (currentType.value === 'course' && isCourse(row)) {
      formData.value = { ...row, sourceDb: 'mysql' } as CourseFormData;
    }
  }
  
  nextTick(() => {
    if (formRef.value) formRef.value.clearValidate();
  });
  dialogVisible.value = true;
};

// 类型守卫
const isStudent = (obj: unknown): obj is Student => typeof obj === 'object' && obj !== null && 'sno' in obj;
const isTeacher = (obj: unknown): obj is Teacher => typeof obj === 'object' && obj !== null && 'tno' in obj;
const isCourse = (obj: unknown): obj is Course => typeof obj === 'object' && obj !== null && 'cno' in obj;
const isSC = (obj: unknown): obj is SC => typeof obj === 'object' && obj !== null && 'student' in obj && 'course' in obj;
const isTC = (obj: unknown): obj is TC => typeof obj === 'object' && obj !== null && 'teacher' in obj && 'course' in obj;

// 提交
const handleSubmit = async () => {
  if (!formRef.value) return;
  try {
    await formRef.value.validate();
  } catch (e) {
    console.error(e);
    ElMessage.warning('请完善表单信息');
    return;
  }
  
  submitting.value = true;
  try {
    const data = formData.value;
    const db = data.sourceDb;
    const convertGender = (gender: string): string => {
      const genderMap: { [key: string]: string } = { '男': 'M', '女': 'F' };
      return genderMap[gender] || gender;
    };
    
    if (currentType.value === 'student') {
      const studentData = data as StudentFormData;
      const payload: CreateStudentRequest = { 
        student: { ...studentData, ssex: convertGender(studentData.ssex || '') } as Student, 
        sourceDb: db 
      };
      if (dialogMode.value === 'create') await educationApi.createStudent(payload);
      else await educationApi.updateStudent(studentData.sno || '', payload);
    } 
    else if (currentType.value === 'teacher') {
      const teacherData = data as TeacherFormData;
      const payload: CreateTeacherRequest = { 
        teacher: { ...teacherData, tsex: convertGender(teacherData.tsex || '') } as Teacher, 
        sourceDb: db 
      };
      if (dialogMode.value === 'create') await educationApi.createTeacher(payload);
      else await educationApi.updateTeacher(teacherData.tno || '', payload);
    }
    else if (currentType.value === 'course') {
      const courseData = data as CourseFormData;
      const payload: CreateCourseRequest = { course: courseData as Course, sourceDb: db };
      if (dialogMode.value === 'create') await educationApi.createCourse(payload);
      else await educationApi.updateCourse(courseData.cno || '', payload);
    }
    else if (currentType.value === 'sc') {
      const scData = data as SCFormData;
      if (dialogMode.value === 'create') {
        const payload: CreateSCRequest = { 
          sc: { student: { sno: scData.sno }, course: { cno: scData.cno }, grade: scData.grade } as SC, 
          sourceDb: db 
        };
        await educationApi.createSC(payload);
      } else {
        await educationApi.updateSC(scData.sno || '', scData.cno || '', scData.grade || 0, db);
      }
    }
    else if (currentType.value === 'tc') {
      const tcData = data as TCFormData;
      if (dialogMode.value === 'create') {
        const payload: CreateTCRequest = {
          tc: { teacher: { tno: tcData.tno }, course: { cno: tcData.cno } } as TC,
          sourceDb: db
        };
        await educationApi.createTC(payload);
      } else {
        ElMessage.warning('TC表仅支持删除和新增，不支持修改');
        return;
      }
    }

    ElMessage.success('操作成功');
    dialogVisible.value = false;
    fetchData();
  } catch (e) {
    console.error(e);
    ElMessage.error('操作失败，请检查控制台');
  } finally {
    submitting.value = false;
  }
};

const handleDelete = async (row: unknown) => {
  try {
    await ElMessageBox.confirm('确定要删除该记录吗？这将同步删除所有数据库中的对应数据。', '警告', {
      type: 'warning',
      confirmButtonText: '确定删除',
      cancelButtonText: '取消'
    });

    if (currentType.value === 'student' && isStudent(row)) await store.deleteStudent(row.sno, 'mysql');
    else if (currentType.value === 'teacher' && isTeacher(row)) await store.deleteTeacher(row.tno, 'mysql');
    else if (currentType.value === 'course' && isCourse(row)) await store.deleteCourse(row.cno, 'mysql');
    else if (currentType.value === 'sc' && isSC(row)) await store.deleteSC(row.student.sno, row.course.cno, 'mysql');
    else if (currentType.value === 'tc' && isTC(row)) await store.deleteTC(row.teacher.tno, row.course.cno, 'mysql');
  } catch (e) {
    if (e !== 'cancel') console.error(e);
  }
};

const resetForm = () => {
  if (formRef.value) formRef.value.clearValidate();
};

// --- 【新增】高级查询逻辑 ---
const handleAdvancedQuery = async () => {
  queryLoading.value = true;
  try {
    if (activeQueryTab.value === 'transcript') {
      if (!queryParams.value.sno) {
        ElMessage.warning('请输入学号');
        return;
      }
      const res = await queryApi.getStudentTranscript(queryParams.value.sno);
      transcriptList.value = res;
      if (!res || res.length === 0) ElMessage.info('未找到相关记录');
      
    } else if (activeQueryTab.value === 'roster') {
      if (!queryParams.value.tno) {
        ElMessage.warning('请输入工号');
        return;
      }
      const res = await queryApi.getTeacherRoster(queryParams.value.tno);
      rosterList.value = res;
      if (!res || res.length === 0) ElMessage.info('未找到相关记录');
      
    } else if (activeQueryTab.value === 'schedule') {
      const res = await queryApi.getAllCourses();
      scheduleList.value = res;
    }
  } catch (error) {
    console.error(error);
    // 错误处理通常由拦截器统一处理，这里仅做 console
  } finally {
    queryLoading.value = false;
  }
};

const clearQueryResults = () => {
  transcriptList.value = [];
  rosterList.value = [];
  scheduleList.value = [];
  // 切换时保留查询条件可能更友好，这里不强制清空 queryParams
};

// 辅助函数：根据分数返回标签颜色
const getGradeType = (grade: number) => {
  if (grade >= 90) return 'success';
  if (grade >= 60) return 'primary';
  return 'danger';
};
</script>

<style scoped>
.education-manager {
  max-width: 1400px;
  margin: 0 auto;
  padding: 20px;
}

.page-header {
  margin-bottom: 20px;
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

.card-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.left-panel {
  display: flex;
  align-items: center;
  gap: 10px;
}

.label {
  font-weight: bold;
  color: #606266;
}

.tips {
  font-size: 12px;
  color: #909399;
  margin-top: 8px;
}

.no-permission-text {
  color: #909399;
  font-size: 12px;
  font-style: italic;
}

/* 【新增】高级查询面板样式 */
.query-panel {
  padding: 10px 0;
}

.search-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 15px;
  background-color: #f5f7fa;
  padding: 15px;
  border-radius: 4px;
}

.info-text {
  color: #606266;
  font-size: 14px;
  flex-grow: 1;
}
</style>