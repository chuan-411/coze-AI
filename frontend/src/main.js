/**
 * 应用入口
 */
import { createApp } from 'vue'
import App from './App.vue'
import router from './router'
import axios from 'axios'

// 1. 引入 Element Plus 和样式
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
// 如果要用中文 locale
import zhCn from 'element-plus/es/locale/lang/zh-cn'

// 2. 引入所有图标
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

// 3. 引入 Pinia 状态管理
import { createPinia } from 'pinia'

const app = createApp(App)

// 注册所有图标
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
    app.component(key, component)
}

// 使用 Element Plus（中文）
app.use(ElementPlus, { locale: zhCn })

// 使用 Pinia 状态管理（必须在路由之前注册）
app.use(createPinia())

// 路由
app.use(router)

// 挂载
app.mount('#app')