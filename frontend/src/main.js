/**
 * Vue 应用入口文件 — 整个前端应用的启动点
 *
 * 本文件负责创建 Vue 应用实例，并注册所有全局插件：
 * 1. Pinia  — 状态管理（替代 Vuex，更轻量、支持 Composition API）
 * 2. Router — 路由管理（控制页面导航和权限守卫）
 * 3. Element Plus — UI 组件库（提供表格、表单、弹窗等丰富组件）
 *
 * 【启动流程】
 * index.html → 加载 main.js → createApp(App) → 注册插件 → mount('#app') → 渲染页面
 *
 * 【插件注册顺序说明】
 * - Pinia 必须在 Router 之前注册，因为路由守卫中可能需要访问 store
 * - Element Plus 在最后注册，确保所有组件在模板中可用
 */
import { createApp } from 'vue'           // Vue 3 核心：创建应用实例的工厂函数
import { createPinia } from 'pinia'        // Pinia：Vue 3 推荐的状态管理库
import ElementPlus from 'element-plus'     // Element Plus：基于 Vue 3 的 UI 组件库
import 'element-plus/dist/index.css'       // Element Plus 的全局样式（必须引入，否则组件无样式）
import App from './App.vue'                // 根组件：整个应用的最外层容器
import router from './router'              // 路由实例：定义了所有页面路径和导航守卫

// 创建 Vue 应用实例，以 App.vue 作为根组件
const app = createApp(App)

// 注册 Pinia 状态管理插件
// Pinia 提供了 useAuthStore 等 store，用于管理用户登录状态、Token 等全局数据
app.use(createPinia())

// 注册 Vue Router 路由插件
// Router 定义了 /login、/dashboard、/tasks 等页面路径，以及登录鉴权的导航守卫
app.use(router)

// 注册 Element Plus UI 组件库（全量引入）
// 注册后可在任意 .vue 文件中直接使用 <el-button>、<el-table> 等组件
app.use(ElementPlus)

// 将应用挂载到 index.html 中 id="app" 的 DOM 元素上
// 挂载后 Vue 接管该 DOM 节点，开始渲染组件树
app.mount('#app')
