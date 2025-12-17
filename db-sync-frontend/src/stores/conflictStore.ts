import { reactive, watch } from 'vue'
import type { ConflictReportDTO } from '../api/sync'

// 定义存储在 localStorage 中的键名
const STORAGE_KEY = 'db_sync_conflicts_data';

// 1. 初始化时，尝试从 localStorage 读取历史数据
const loadFromStorage = (): ConflictReportDTO[] => {
  try {
    const stored = localStorage.getItem(STORAGE_KEY);
    if (stored) {
      return JSON.parse(stored);
    }
  } catch (e) {
    console.error('读取本地冲突缓存失败', e);
  }
  return [];
};

export const conflictStore = reactive({
  // 初始化时直接加载本地数据
  conflicts: loadFromStorage(),

  /**
   * 添加新的冲突记录（会自动去重并保存）
   */
  addConflicts(newConflicts: ConflictReportDTO[]) {
    let hasChange = false;

    newConflicts.forEach(newItem => {
      // 去重逻辑：判断 表名 + ID1 + ID2 是否完全一致
      const exists = this.conflicts.some(existing => 
        existing.tableName === newItem.tableName && 
        existing.id1 === newItem.id1 && 
        existing.id2 === newItem.id2
      );

      if (!exists) {
        this.conflicts.push(newItem);
        hasChange = true;
      }
    });

    // 如果有新数据，保存到本地
    if (hasChange) {
      this.saveToStorage();
    }
  },

  /**
   * 移除已解决的冲突（并更新本地存储）
   */
  removeConflict(item: ConflictReportDTO) {
    const index = this.conflicts.findIndex(c => 
      c.tableName === item.tableName && 
      c.id1 === item.id1 && 
      c.id2 === item.id2
    );

    if (index > -1) {
      this.conflicts.splice(index, 1);
      this.saveToStorage(); // 保存变更
    }
  },
  
  /**
   * 清空所有冲突（并更新本地存储）
   */
  clearAll() {
    this.conflicts = [];
    this.saveToStorage(); // 保存变更
  },

  /**
   * [私有辅助] 将当前状态写入 localStorage
   */
  saveToStorage() {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(this.conflicts));
    } catch (e) {
      console.error('写入本地冲突缓存失败', e);
    }
  }
});

// 可选：为了双重保险，监听 conflicts 的变化自动保存
// (上面手动调用 saveToStorage 其实已经够了，但在 Vue3 中这是另一种写法)
// watch(() => conflictStore.conflicts, (val) => {
//   localStorage.setItem(STORAGE_KEY, JSON.stringify(val))
// }, { deep: true })