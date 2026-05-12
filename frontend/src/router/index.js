/**
 * Vue Router 路由配置 — 定义所有页面路径和导航守卫
 *
 * 本文件是前端应用的"导航中枢"，控制用户能访问哪些页面、如何跳转。
 *
 * 【路由结构】
 * /login          → LoginView.vue（登录页，无需认证）
 * /               → AdminLayout.vue（后台布局容器，需要认证）
 *   ├── /dashboard    → DashboardView.vue（工作台首页）
 *   ├── /tasks        → TaskListView.vue（事故任务管理）
 *   ├── /drones       → DroneConsoleView.vue（无人机控制台）
 *   ├── /evidences    → EvidenceCenterView.vue（证据中心）
 *   ├── /reports      → ReportCenterView.vue（报告中心）
 *   ├── /statistics   → StatisticsView.vue（统计分析）
 *   └── /users        → UserManageView.vue（用户管理）
 *
 * 【导航守卫】
 * beforeEach 全局前置守卫实现登录鉴权：
 * - 未登录用户访问任何页面 → 重定向到 /login
 * - 已登录用户访问 /login → 重定向到 /dashboard
 *
 * 【路由模式】
 * 使用 HTML5 History 模式（createWebHistory），URL 中没有 # 号，
 * 生产环境部署时需要 Nginx 配置 try_files 支持。
 */
import { createRouter, createWebHistory } from 'vue-router'

// ==================== 导入页面组件 ====================
import LoginView from '../views/login/LoginView.vue'             // 登录页
import AdminLayout from '../layouts/AdminLayout.vue'             // 后台布局（侧边栏+顶栏+内容区）
import DashboardView from '../views/dashboard/DashboardView.vue' // 工作台（统计卡片+快捷操作）
import TaskListView from '../views/task/TaskListView.vue'        // 事故任务列表（CRUD+地图标注）
import DroneConsoleView from '../views/drone/DroneConsoleView.vue' // 无人机控制台（状态监控+指令下发）
import EvidenceCenterView from '../views/evidence/EvidenceCenterView.vue' // 证据中心（图片/视频管理）
import ReportCenterView from '../views/report/ReportCenterView.vue'       // 报告中心（生成+审批）
import StatisticsView from '../views/stats/StatisticsView.vue'            // 统计分析（图表+热力图）
import UserManageView from '../views/system/UserManageView.vue'           // 用户管理（角色分配）

// ==================== 路由表定义 ====================
const routes = [
  // ---- 登录页（独立页面，不使用后台布局） ----
  {
    path: '/login',
    name: 'login',
    component: LoginView,
  },

  // ---- 后台管理页面（嵌套在 AdminLayout 布局中） ----
  {
    path: '/',
    component: AdminLayout,    // 父级布局组件，包含侧边栏和顶栏
    redirect: '/dashboard',    // 访问根路径时自动重定向到工作台
    children: [
      // 子路由：渲染在 AdminLayout 的 <router-view> 插槽中
      // meta.title 用于在侧边栏菜单和面包屑中显示页面标题
      { path: 'dashboard', component: DashboardView, meta: { title: '工作台' } },
      { path: 'tasks', component: TaskListView, meta: { title: '事故任务' } },
      { path: 'drones', component: DroneConsoleView, meta: { title: '无人机控制' } },
      { path: 'evidences', component: EvidenceCenterView, meta: { title: '证据管理' } },
      { path: 'reports', component: ReportCenterView, meta: { title: '报告中心' } },
      { path: 'statistics', component: StatisticsView, meta: { title: '统计分析' } },
      { path: 'users', component: UserManageView, meta: { title: '用户管理' } },
    ],
  },
]

// ==================== 创建路由实例 ====================
const router = createRouter({
  // 使用 HTML5 History 模式（URL 无 # 号，如 /dashboard 而非 /#/dashboard）
  history: createWebHistory(),
  routes,
})

// ==================== 全局导航守卫 ====================
// 在每次路由跳转前执行，实现登录鉴权
router.beforeEach((to, from, next) => {
  // 从 sessionStorage 读取 Token（当前会话有效，关闭浏览器后自动清除）
  const token = sessionStorage.getItem('token')

  // 规则1：未登录用户访问非登录页 → 强制跳转到登录页
  if (to.path !== '/login' && !token) {
    next('/login')
    return
  }

  // 规则2：已登录用户访问登录页 → 重定向到工作台（避免重复登录）
  if (to.path === '/login' && token) {
    next('/dashboard')
    return
  }

  // 其他情况：正常放行
  next()
})

export default router
