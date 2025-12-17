<template>
  <div id="app">
    <el-container class="layout-container">
      <!-- 侧边栏导航 -->
      <el-aside width="200px" class="sidebar">
        <div class="logo">
          <h2>数据库同步系统</h2>
          <div class="user-role-tag">
            <el-tag :type="userStore.isAdmin() ? 'danger' : 'success'" size="small">
              {{ userStore.getRoleDisplayText() }}
            </el-tag>
          </div>
        </div>
        <el-menu
          :default-active="activeMenu"
          class="sidebar-menu"
          router
          background-color="#304156"
          text-color="#bfcbd9"
          active-text-color="#409EFF"
        >
          <!-- 所有用户都能看到的菜单 -->
          <el-menu-item index="/">
            <el-icon><House /></el-icon>
            <span>仪表盘</span>
          </el-menu-item>
          <el-menu-item index="/education">
            <el-icon><User /></el-icon>
            <span>教务数据管理</span>
          </el-menu-item>

          <!-- 仅管理员可见的菜单 -->
          <template v-if="userStore.isAdmin()">
            <el-menu-item index="/questions">
              <el-icon><Document /></el-icon>
              <span>试题管理</span>
            </el-menu-item>
            <el-menu-item index="/sync">
              <el-icon><Monitor /></el-icon>
              <span>同步监控</span>
            </el-menu-item>
            <el-menu-item index="/logs">
              <el-icon><Collection /></el-icon>
              <span>日志查看</span>
            </el-menu-item>
            <el-menu-item index="/new-logs">
              <el-icon><Collection /></el-icon>
              <span>新同步日志查看</span>
            </el-menu-item>
            <el-menu-item index="/conflicts">
              <el-icon><Warning /></el-icon>
              <span>冲突解决</span>
            </el-menu-item>
          </template>
        </el-menu>
      </el-aside>

      <!-- 主内容区域 -->
      <el-container>
        <el-header class="header">
          <div class="header-content">
            <div class="breadcrumb">
              <el-breadcrumb separator="/">
                <el-breadcrumb-item :to="{ path: '/' }">首页</el-breadcrumb-item>
                <el-breadcrumb-item>{{ currentPageTitle }}</el-breadcrumb-item>
              </el-breadcrumb>
            </div>
            <div class="user-info">
              <span class="welcome-text">欢迎，{{ userStore.getDisplayName() }}</span>
              <el-dropdown @command="handleRoleSwitch">
                <span class="el-dropdown-link">
                  {{ userStore.getRoleDisplayText() }}
                  <el-icon class="el-icon--right"><arrow-down /></el-icon>
                </span>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item 
                      command="admin" 
                      :disabled="userStore.isAdmin()"
                    >
                      <el-icon v-if="userStore.isAdmin()"><Check /></el-icon>
                      切换为管理员
                    </el-dropdown-item>
                    <el-dropdown-item 
                      command="user" 
                      :disabled="!userStore.isAdmin()"
                    >
                      <el-icon v-if="!userStore.isAdmin()"><Check /></el-icon>
                      切换为普通用户
                    </el-dropdown-item>
                    <el-dropdown-item divided>个人设置</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </div>
          </div>
        </el-header>

        <el-main class="main-content">
          <router-view />
        </el-main>
      </el-container>
    </el-container>
  </div>
</template>

<script setup lang="ts">
import { ref, computed } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  House,
  Document,
  Monitor,
  Collection,
  Warning,
  ArrowDown,
  User,
  Check
} from '@element-plus/icons-vue'
import { useUserStore } from '@/stores/userStore'

const route = useRoute()
const userStore = useUserStore()

const activeMenu = computed(() => route.path)

// 根据当前路由显示页面标题
const currentPageTitle = computed(() => {
  const titles: { [key: string]: string } = {
    '/': '仪表盘',
    '/education': '教务数据管理',
    '/questions': '试题管理',
    '/sync': '同步监控',
    '/logs': '日志查看',
    '/new-logs': '新同步日志查看',
    '/conflicts': '冲突解决'
  }
  return titles[route.path] || '未知页面'
})

// 处理角色切换
const handleRoleSwitch = (command: string) => {
  if (command === 'admin' || command === 'user') {
    userStore.switchRole(command)
    ElMessage.success(`已切换为${command === 'admin' ? '管理员' : '普通用户'}角色`)
  }
}
</script>

<style scoped>
.layout-container {
  height: 100vh;
}

.sidebar {
  background-color: #304156;
  overflow: hidden;
}

.logo {
  height: 80px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  border-bottom: 1px solid #263445;
  padding: 10px;
}

.logo h2 {
  color: #fff;
  font-size: 18px;
  margin: 0 0 8px 0;
}

.user-role-tag {
  margin-top: 5px;
}

.sidebar-menu {
  border: none;
}

.header {
  background-color: #fff;
  border-bottom: 1px solid #e6e6e6;
  padding: 0 20px;
}

.header-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 100%;
}

.breadcrumb {
  flex: 1;
}

.user-info {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 15px;
}

.welcome-text {
  color: #606266;
  font-size: 14px;
}

.main-content {
  background-color: #f0f2f5;
  padding: 20px;
}

.el-dropdown-link {
  cursor: pointer;
  color: var(--el-color-primary);
  display: flex;
  align-items: center;
}
</style>

<style>
* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

#app {
  font-family: 'Helvetica Neue', Helvetica, 'PingFang SC', 'Hiragino Sans GB',
    'Microsoft YaHei', '微软雅黑', Arial, sans-serif;
  -webkit-font-smoothing: antialiased;
  -moz-osx-font-smoothing: grayscale;
}

body {
  margin: 0;
  padding: 0;
}
</style>