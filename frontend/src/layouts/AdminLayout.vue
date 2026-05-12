
<!--
  后台管理布局组件 AdminLayout.vue
  
  【功能说明】
  整个后台管理系统的外层布局容器，采用经典的"左侧边栏 + 顶栏 + 内容区"三栏布局。
  所有后台页面（工作台、任务、无人机、证据、报告、统计、用户管理）都嵌套在此布局中。
  
  【布局结构】
  ┌──────────┬──────────────────────────────┐
  │  侧边栏   │         顶栏（Header）         │
  │  220px    │  页面标题  |  用户名 角色 退出  │
  │           ├──────────────────────────────┤
  │  Logo     │                              │
  │  菜单列表  │      内容区（Main）            │
  │           │      <router-view />         │
  │  版本号   │                              │
  └──────────┴──────────────────────────────┘
  
  【权限控制】
  - 用户管理菜单仅对拥有 user:manage 权限的用户显示（管理员）
  - 权限数据来自 authStore.userInfo.permissions 数组
  
  【路由集成】
  - el-menu 设置 router 属性，点击菜单项自动导航到对应路由
  - :default-active="route.path" 高亮当前页面对应的菜单项
  - <router-view /> 渲染子路由组件（由 router/index.js 的 children 配置决定）
  
  【对应路由】/ （根路径，见 router/index.js）
-->
<template>
  <!-- Element Plus 容器布局组件：el-container 自动识别子组件排列方向 -->
  <el-container class="layout-container">

    <!-- ========== 左侧边栏 ========== -->
    <el-aside width="220px" class="aside">
      <!-- Logo 区域 -->
      <div class="logo">
        <span class="logo-icon">🚁</span>
        <span class="logo-text">无人机事故取证系统</span>
      </div>

      <!-- 导航菜单 -->
      <!-- router：开启路由模式，点击菜单项自动跳转到 index 指定的路径 -->
      <!-- :default-active：根据当前路由路径高亮对应菜单项 -->
      <!-- background-color/text-color/active-text-color：自定义菜单颜色 -->
      <el-menu router :default-active="route.path" class="menu" background-color="#1d2433" text-color="#c0c4cc" active-text-color="#fff">
        <el-menu-item index="/dashboard">
          <span class="menu-icon">📊</span><span>工作台</span>
        </el-menu-item>
        <el-menu-item index="/tasks">
          <span class="menu-icon">📋</span><span>事故任务</span>
        </el-menu-item>
        <el-menu-item index="/drones">
          <span class="menu-icon">🎮</span><span>无人机控制</span>
        </el-menu-item>
        <el-menu-item index="/evidences">
          <span class="menu-icon">📷</span><span>证据管理</span>
        </el-menu-item>
        <el-menu-item index="/reports">
          <span class="menu-icon">📝</span><span>报告中心</span>
        </el-menu-item>
        <el-menu-item index="/statistics">
          <span class="menu-icon">📈</span><span>统计分析</span>
        </el-menu-item>
        <!-- 用户管理：仅管理员可见（通过 hasPermission 判断） -->
        <el-menu-item v-if="hasPermission('user:manage')" index="/users">
          <span class="menu-icon">👥</span><span>用户管理</span>
        </el-menu-item>
      </el-menu>

      <!-- 侧边栏底部：版本号 -->
      <div class="aside-footer">
        <div class="version">v1.0.0</div>
      </div>
    </el-aside>

    <!-- ========== 右侧主区域 ========== -->
    <el-container>
      <!-- 顶栏：显示当前页面标题和用户信息 -->
      <el-header class="header">
        <div class="header-title">
          <!-- route.meta.title 来自路由配置中的 meta 字段 -->
          <span class="page-title">{{ route.meta?.title || '系统首页' }}</span>
        </div>
        <div class="header-right">
          <!-- 显示用户真实姓名（优先）或用户名 -->
          <span class="user-name">{{ authStore.userInfo.realName || authStore.userInfo.username }}</span>
          <!-- 角色标签：不同角色显示不同颜色 -->
          <el-tag size="small" :type="roleTagType">{{ roleLabel }}</el-tag>
          <!-- 退出登录按钮 -->
          <el-button type="danger" text size="small" @click="logout">退出登录</el-button>
        </div>
      </el-header>

      <!-- 内容区：渲染子路由组件 -->
      <!-- 当访问 /dashboard 时渲染 DashboardView，访问 /tasks 时渲染 TaskListView，以此类推 -->
      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
/**
 * AdminLayout 脚本部分
 *
 * 主要职责：
 * 1. 读取当前路由信息（用于菜单高亮和页面标题显示）
 * 2. 读取用户认证信息（用于显示用户名、角色、权限控制）
 * 3. 提供退出登录功能
 */
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const route = useRoute()          // 当前路由信息（path, meta 等）
const router = useRouter()        // 路由实例（用于编程式导航）
const authStore = useAuthStore()  // 认证 store（Token、用户信息）

/**
 * 权限检查函数 — 判断当前用户是否拥有指定权限
 * @param {string} code - 权限编码（如 'user:manage'）
 * @returns {boolean} 是否拥有该权限
 */
const hasPermission = (code) => (authStore.userInfo.permissions || []).includes(code)

/**
 * 角色标签文本 — 将角色编码转换为中文显示
 * 计算属性：当 userInfo 变化时自动重新计算
 */
const roleLabel = computed(() => {
  const roles = authStore.userInfo.roles || []
  const map = { ADMIN: '管理员', TRAFFIC_POLICE: '交警', DRONE_OPERATOR: '操作员' }
  return roles.map(r => map[r] || r).join(', ')
})

/**
 * 角色标签颜色 — 不同角色使用不同颜色的 Tag
 * ADMIN → danger（红色）、TRAFFIC_POLICE → warning（橙色）、DRONE_OPERATOR → success（绿色）
 */
const roleTagType = computed(() => {
  const roles = authStore.userInfo.roles || []
  if (roles.includes('ADMIN')) return 'danger'
  if (roles.includes('TRAFFIC_POLICE')) return 'warning'
  return 'success'
})

/**
 * 退出登录 — 清除认证信息并跳转到登录页
 */
const logout = () => {
  authStore.clearAuth()     // 清除 Pinia store + localStorage
  router.push('/login')     // 跳转到登录页
}
</script>

<!-- scoped 样式：只作用于当前组件 -->
<style scoped>
/* 布局容器：占满整个视口高度 */
.layout-container {
  height: 100vh;
}
/* 侧边栏：深色背景、纵向弹性布局 */
.aside {
  background: #1d2433;
  color: #fff;
  display: flex;
  flex-direction: column;
}
/* Logo 区域 */
.logo {
  padding: 18px 16px;
  text-align: center;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
}
.logo-icon {
  font-size: 24px;
}
.logo-text {
  font-weight: 700;
  font-size: 15px;
  white-space: nowrap;
}
/* 菜单区域：flex:1 占满剩余空间 */
.menu {
  border-right: none;
  flex: 1;
}
.menu-icon {
  margin-right: 8px;
  font-size: 16px;
}
/* 深度选择器：穿透 scoped 样式，修改 Element Plus 菜单内部样式 */
:deep(.el-menu) {
  border-right: none;
}
:deep(.el-menu-item.is-active) {
  background: #2b3a55 !important;
}
:deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.05) !important;
}
/* 侧边栏底部 */
.aside-footer {
  padding: 12px;
  text-align: center;
  border-top: 1px solid rgba(255, 255, 255, 0.08);
}
.version {
  font-size: 12px;
  color: #606266;
}
/* 顶栏：白色背景、左右分布 */
.header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  border-bottom: 1px solid #ebeef5;
  background: #fff;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.05);
}
.page-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}
.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.user-name {
  font-size: 14px;
  color: #606266;
}
/* 内容区：浅灰背景、可滚动 */
.main {
  background: #f5f7fa;
  overflow-y: auto;
}
</style>
