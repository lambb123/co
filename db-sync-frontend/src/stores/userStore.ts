import { defineStore } from 'pinia'
import { ref } from 'vue'

// 定义用户角色类型
export type UserRole = 'admin' | 'user'

// 定义用户信息接口
export interface UserInfo {
  id: number
  username: string
  role: UserRole
  name: string
}

export const useUserStore = defineStore('user', () => {
  // 当前用户信息，默认为管理员
  const userInfo = ref<UserInfo>({
    id: 1,
    username: 'admin',
    role: 'admin',
    name: '系统管理员'
  })

  // 切换用户角色
  const switchRole = (newRole: UserRole) => {
    if (newRole === 'admin') {
      userInfo.value = {
        id: 1,
        username: 'admin',
        role: 'admin',
        name: '系统管理员'
      }
    } else {
      userInfo.value = {
        id: 2,
        username: 'user',
        role: 'user',
        name: '普通用户'
      }
    }
  }

  // 检查是否有权限（管理员有所有权限）
  const hasPermission = (requiredRole: UserRole = 'admin'): boolean => {
    return userInfo.value.role === 'admin' || userInfo.value.role === requiredRole
  }

  // 检查是否是管理员
  const isAdmin = (): boolean => {
    return userInfo.value.role === 'admin'
  }

  // 获取当前用户角色
  const getCurrentRole = (): UserRole => {
    return userInfo.value.role
  }

  // 获取当前用户显示名称
  const getDisplayName = (): string => {
    return userInfo.value.name
  }

  // 获取当前角色显示文本
  const getRoleDisplayText = (): string => {
    return userInfo.value.role === 'admin' ? '管理员' : '普通用户'
  }

  return {
    userInfo,
    switchRole,
    hasPermission,
    isAdmin,
    getCurrentRole,
    getDisplayName,
    getRoleDisplayText
  }
})