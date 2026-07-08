/**
 * 应用入口
 */
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import axios from 'axios'
import lazyLoad from './directives/lazyLoad'

// 引入中文 locale（按需导入模式下仍需手动引入）
import zhCn from 'element-plus/es/locale/lang/zh-cn'

// 引入 Element Plus 样式（按需导入模式下仍需手动引入基础样式）
import 'element-plus/dist/index.css'

// 引入所有图标
import * as ElementPlusIconsVue from '@element-plus/icons-vue'

const app = createApp(App);

// 注册所有图标
for (const [key, component] of Object.entries(ElementPlusIconsVue)) {
  app.component(key, component);
}

// 配置 Element Plus 中文 locale（组件通过 vite 插件按需自动导入）
app.config.globalProperties.$ELEMENT = { locale: zhCn }

// 注册懒加载指令
app.directive('lazy', lazyLoad)

// 路由
app.use(router);

// Pinia 状态管理
app.use(createPinia());

// 挂载
app.mount("#app");
