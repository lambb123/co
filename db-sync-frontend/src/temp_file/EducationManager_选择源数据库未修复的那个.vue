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
          </div>
          
          <!-- 修改新增按钮，添加 v-if 条件 -->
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

        <!-- 修改表格操作列 -->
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
            <!-- 普通用户显示提示 -->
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
          <el-radio-group v-model="sourceDb">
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
  </div>
</template>

<script setup lang="ts">
import { useUserStore } from '@/stores/userStore'
import { ref, computed, onMounted } from 'vue';
import { storeToRefs } from 'pinia';
import { useEducationStore } from '@/stores/educationStore';
import { educationApi } from '@/api/educationApi';
import { ElMessage, ElMessageBox } from 'element-plus';
import { Plus } from '@element-plus/icons-vue';
import type { Student, Teacher, Course, SC, TC } from '@/api/educationApi';
import type { CreateStudentRequest, CreateTeacherRequest, CreateCourseRequest, CreateSCRequest, CreateTCRequest } from '@/api/educationApi';

// 定义实体类型
type EntityType = 'student' | 'teacher' | 'course' | 'sc' | 'tc';

// 定义表单数据类型
interface StudentFormData extends Omit<Student, 'sage'> {
  sage?: number;
}

interface TeacherFormData extends Omit<Teacher, 'tage' | 'tsalary' | 'tallowance'> {
  tage?: number;
  tsalary?: number;
  tallowance?: number;
}

interface CourseFormData extends Omit<Course, 'chours'> {
  chours?: number;
}

interface SCFormData {
  sno: string;
  cno: string;
  grade?: number;
}

interface TCFormData {
  tno: string;
  cno: string;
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
// 在现有的 Store 部分后面添加
const userStore = useUserStore()
const { students, teachers, courses, scList, tcList, loading } = storeToRefs(store);

// --- 状态 ---
const currentType = ref<EntityType>('student');
const dialogVisible = ref(false);
const dialogMode = ref<'create' | 'edit'>('create');
const submitting = ref(false);
const sourceDb = ref('mysql');
const formData = ref<FormData>({} as FormData);
const formRef = ref();

// +++ 新增：表单验证规则 +++
const formRules = ref({
  sourceDb: [
    { required: true, message: '请选择源数据库', trigger: 'change' }
  ]
});

// --- 计算属性：根据当前类型返回表格数据 ---
const tableData = computed(() => {
  switch (currentType.value) {
    case 'student':
      return students.value;
    case 'teacher':
      return teachers.value;
    case 'course':
      return courses.value;
    case 'sc':
      return scList.value;
    case 'tc':
      return tcList.value;
    default:
      return [];
  }
});

// 在现有的计算属性后面添加
// 检查是否有编辑权限
const canEdit = computed(() => {
  return userStore.isAdmin()
})

// --- 核心配置：定义每张表的列和表单字段 ---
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

// 获取当前类型的配置
const currentConfig = computed(() => configs[currentType.value]);

// --- 方法 ---

// 1. 初始化
onMounted(() => {
  fetchData();
});

// 2. 获取数据
const fetchData = async () => {
  switch (currentType.value) {
    case 'student':
      await store.fetchStudents();
      break;
    case 'teacher':
      await store.fetchTeachers();
      break;
    case 'course':
      await store.fetchCourses();
      break;
    case 'sc':
      await store.fetchSCList();
      break;
    case 'tc':
      await store.fetchTCList();
      break;
  }
};

// 3. 切换下拉菜单
const handleTypeChange = () => {
  fetchData();
};

// 4. 安全获取嵌套属性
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
  
  // 【新增】性别字段的反向转换
  if (prop === 'ssex' || prop === 'tsex') {
    const genderMap: { [key: string]: string } = {
      'M': '男',
      'F': '女'
    };
    result = genderMap[result] || result;
  }
  
  return result;
};

// 5. 打开弹窗
const openDialog = (mode: 'create' | 'edit', row?: unknown) => {
  dialogMode.value = mode;
  sourceDb.value = 'mysql';
  
  // 根据当前类型初始化表单数据
  switch (currentType.value) {
    case 'student':
      formData.value = {} as StudentFormData;
      break;
    case 'teacher':
      formData.value = {} as TeacherFormData;
      break;
    case 'course':
      formData.value = {} as CourseFormData;
      break;
    case 'sc':
      formData.value = {} as SCFormData;
      break;
    case 'tc':
      formData.value = {} as TCFormData;
      break;
  }

  if (mode === 'edit' && row) {
    // 数据回填逻辑
    if (currentType.value === 'sc' && isSC(row)) {
      formData.value = { 
        sno: row.student.sno, 
        cno: row.course.cno, 
        grade: row.grade 
      } as SCFormData;
    } else if (currentType.value === 'tc' && isTC(row)) {
      formData.value = { 
        tno: row.teacher.tno, 
        cno: row.course.cno 
      } as TCFormData;
    } else if (currentType.value === 'student' && isStudent(row)) {
      formData.value = { ...row } as StudentFormData;
    } else if (currentType.value === 'teacher' && isTeacher(row)) {
      formData.value = { ...row } as TeacherFormData;
    } else if (currentType.value === 'course' && isCourse(row)) {
      formData.value = { ...row } as CourseFormData;
    }
  }
  
  dialogVisible.value = true;
};

// 类型守卫函数
const isStudent = (obj: unknown): obj is Student => {
  return typeof obj === 'object' && obj !== null && 'sno' in obj;
};

const isTeacher = (obj: unknown): obj is Teacher => {
  return typeof obj === 'object' && obj !== null && 'tno' in obj;
};

const isCourse = (obj: unknown): obj is Course => {
  return typeof obj === 'object' && obj !== null && 'cno' in obj;
};

const isSC = (obj: unknown): obj is SC => {
  return typeof obj === 'object' && obj !== null && 'student' in obj && 'course' in obj;
};

const isTC = (obj: unknown): obj is TC => {
  return typeof obj === 'object' && obj !== null && 'teacher' in obj && 'course' in obj;
};

// 6. 提交表单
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
    const db = sourceDb.value;
    
    // 【新增】通用的性别转换函数
    const convertGender = (gender: string): string => {
      const genderMap: { [key: string]: string } = {
        '男': 'M',
        '女': 'F'
      };
      return genderMap[gender] || gender;
    };
    
    // 根据类型调用不同API
    if (currentType.value === 'student') {
      const studentData = data as StudentFormData;
      const payload: CreateStudentRequest = { 
        student: {
          sno: studentData.sno || '',
          sname: studentData.sname || '',
          ssex: convertGender(studentData.ssex || ''), // 【修改】转换性别
          sage: studentData.sage || 0,
          sdept: studentData.sdept || ''
        }, 
        sourceDb: db 
      };
      
      console.log('提交的学生数据:', payload); // 调试日志
      
      if (dialogMode.value === 'create') {
        await educationApi.createStudent(payload);
      } else {
        await educationApi.updateStudent(studentData.sno || '', payload);
      }
    } 
    else if (currentType.value === 'teacher') {
      const teacherData = data as TeacherFormData;
      const payload: CreateTeacherRequest = { 
        teacher: {
          tno: teacherData.tno || '',
          tname: teacherData.tname || '',
          tsex: convertGender(teacherData.tsex || ''), // 【修改】转换性别
          tage: teacherData.tage || 0,
          ttitle: teacherData.ttitle || '',
          tsalary: teacherData.tsalary || 0,
          tallowance: teacherData.tallowance || 0,
          tdept: teacherData.tdept || ''
        }, 
        sourceDb: db 
      };
      
      console.log('提交的教师数据:', payload); // 调试日志
      
      if (dialogMode.value === 'create') {
        await educationApi.createTeacher(payload);
      } else {
        await educationApi.updateTeacher(teacherData.tno || '', payload);
      }
    }
    else if (currentType.value === 'course') {
      const courseData = data as CourseFormData;
      const payload: CreateCourseRequest = { 
        course: {
          cno: courseData.cno || '',
          cname: courseData.cname || '',
          chours: courseData.chours || 0
        }, 
        sourceDb: db 
      };
      
      if (dialogMode.value === 'create') {
        await educationApi.createCourse(payload);
      } else {
        await educationApi.updateCourse(courseData.cno || '', payload);
      }
    }
    else if (currentType.value === 'sc') {
      const scData = data as SCFormData;
      
      if (dialogMode.value === 'create') {
        const payload: CreateSCRequest = { 
          sc: { 
            student: { sno: scData.sno || '' }, 
            course: { cno: scData.cno || '' }, 
            grade: scData.grade || 0 
          }, 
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
          tc: { 
            teacher: { tno: tcData.tno || '' }, 
            course: { cno: tcData.cno || '' } 
          },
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
    fetchData(); // 刷新表格
  } catch (e) {
    console.error(e);
    ElMessage.error('操作失败，请检查控制台');
  } finally {
    submitting.value = false;
  }
};

// 7. 删除
const handleDelete = async (row: unknown) => {
  try {
    await ElMessageBox.confirm('确定要删除该记录吗？这将同步删除所有数据库中的对应数据。', '警告', {
      type: 'warning',
      confirmButtonText: '确定删除',
      cancelButtonText: '取消'
    });

    // 根据类型调用不同的删除方法
    if (currentType.value === 'student' && isStudent(row)) {
      await store.deleteStudent(row.sno, sourceDb.value);
    } else if (currentType.value === 'teacher' && isTeacher(row)) {
      await store.deleteTeacher(row.tno, sourceDb.value);
    } else if (currentType.value === 'course' && isCourse(row)) {
      await store.deleteCourse(row.cno, sourceDb.value);
    } else if (currentType.value === 'sc' && isSC(row)) {
      await store.deleteSC(row.student.sno, row.course.cno, sourceDb.value);
    } else if (currentType.value === 'tc' && isTC(row)) {
      await store.deleteTC(row.teacher.tno, row.course.cno, sourceDb.value);
    }
  } catch (e) {
    if (e !== 'cancel') console.error(e);
  }
};

// 8. 重置表单
const resetForm = () => {
  // 根据当前类型重置表单
  switch (currentType.value) {
    case 'student':
      formData.value = {} as StudentFormData;
      break;
    case 'teacher':
      formData.value = {} as TeacherFormData;
      break;
    case 'course':
      formData.value = {} as CourseFormData;
      break;
    case 'sc':
      formData.value = {} as SCFormData;
      break;
    case 'tc':
      formData.value = {} as TCFormData;
      break;
  }
};
</script>

<style scoped>
.education-manager {
  max-width: 1400px; /* 宽屏展示 */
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

</style>