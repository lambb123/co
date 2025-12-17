import { createRouter, createWebHistory } from 'vue-router'

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes: [
    {
      path: '/',
      name: 'dashboard',
      component: () => import('../views/DashboardView.vue')
    },
    {
      path: '/questions',
      name: 'questions',
      component: () => import('../views/QuestionManagement.vue')
    },
    {
      path: '/sync',
      name: 'sync',
      component: () => import('../views/SyncMonitor.vue')
    },
    {
      path: '/logs',
      name: 'logs',
      component: () => import('../views/LogViewer.vue')
    },
    {
      path: '/conflicts',
      name: 'conflicts',
      component: () => import('../views/ConflictResolver.vue')
    },
    {
      path: '/education',
      name: 'education',
      component: () => import('../views/EducationManager.vue')
    },
    {
    path: '/new-logs',
    name: 'NewSyncLog',
    component: () => import('../views/new_SyncLog.vue')
    }
  ]
})

export default router