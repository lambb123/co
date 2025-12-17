import { createApp } from 'vue'
import { createPinia } from 'pinia' // 1. 取消注释并导入 createPinia
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import * as ElementPlusIconsVue from '@element-plus/icons-vue'
import App from './App.vue'
import router from './router'

const app = createApp(App)

// 2. 创建并挂载 Pinia 实例
const pinia = createPinia()
app.use(pinia)

// 使用 Element Plus
app.use(ElementPlus)
app.use(router)

// 注册所有图标
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component)
}

app.mount('#app')