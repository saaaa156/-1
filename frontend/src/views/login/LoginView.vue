<!--
  登录页面组件 LoginView.vue
  
  【功能说明】
  系统的入口页面，提供用户登录和注册功能。
  - 登录：输入用户名和密码，调用后端 /api/auth/login 接口获取 JWT Token
  - 注册：填写用户名、密码、姓名、手机号、角色，调用 /api/auth/register 接口
  - 演示账号：提供管理员/交警/操作员三个快捷登录按钮，方便演示
  
  【页面布局】
  左侧：系统标题和描述（半透明白色文字）
  右侧：登录/注册卡片（可切换）
  背景：深蓝色渐变（#0f172a → #1e3a5f → #1d4ed8）
  
  【数据流】
  1. 用户输入账号密码 → 点击登录
  2. 调用 loginApi() → 后端验证 → 返回 {token, id, username, realName, roles, permissions}
  3. authStore.setAuth() 保存到 Pinia + localStorage
  4. router.push('/dashboard') 跳转到工作台
  
  【对应后端接口】AuthController.java
  【路由路径】/login（见 router/index.js）
-->
<template>
  <!-- 登录页面容器：全屏居中布局，深蓝渐变背景 -->
  <div class="login-page">
    <!-- 左侧背景文字：系统名称和副标题 -->
    <div class="login-bg-text">
      <div class="bg-title">🚁 车辆交通事故无人机取证管理系统</div>
      <div class="bg-desc">基于 Vue + Spring Boot 的智慧交通执法平台</div>
    </div>

    <!-- 登录/注册卡片 -->
    <el-card class="login-card" shadow="hover">
      <!-- 卡片标题：根据 isRegister 状态切换显示 -->
      <div class="card-header">
        <div class="login-title">{{ isRegister ? '用户注册' : '用户登录' }}</div>
      </div>

      <!-- ========== 登录表单 ========== -->
      <!-- v-if="!isRegister"：非注册模式时显示登录表单 -->
      <!-- @submit.prevent：阻止表单默认提交行为，使用自定义的 handleLogin -->
      <el-form v-if="!isRegister" :model="loginForm" label-position="top" @submit.prevent="handleLogin">
        <el-form-item label="用户名">
          <!-- prefix-icon="User"：输入框前置图标（Element Plus 内置图标） -->
          <el-input v-model="loginForm.username" prefix-icon="User" placeholder="请输入用户名" size="large" />
        </el-form-item>
        <el-form-item label="密码">
          <!-- show-password：显示密码切换按钮（小眼睛图标） -->
          <el-input v-model="loginForm.password" type="password" show-password prefix-icon="Lock" placeholder="请输入密码" size="large" />
        </el-form-item>
        <!-- :loading="loading"：登录请求中显示加载动画，防止重复提交 -->
        <el-button type="primary" size="large" style="width: 100%" :loading="loading" @click="handleLogin">登 录</el-button>
        <div class="switch-link">
          还没有账号？<el-link type="primary" @click="isRegister = true">立即注册</el-link>
        </div>
      </el-form>

      <!-- ========== 注册表单 ========== -->
      <!-- v-else：注册模式时显示 -->
      <el-form v-else :model="regForm" label-position="top" @submit.prevent="handleRegister">
        <el-form-item label="用户名">
          <el-input v-model="regForm.username" prefix-icon="User" placeholder="请输入用户名" size="large" />
        </el-form-item>
        <el-form-item label="密码">
          <el-input v-model="regForm.password" type="password" show-password prefix-icon="Lock" placeholder="请输入密码" size="large" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="regForm.realName" placeholder="请输入真实姓名" size="large" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="regForm.phone" placeholder="请输入手机号" size="large" />
        </el-form-item>
        <el-form-item label="角色">
          <!-- 角色选择：注册时只能选交警或操作员，管理员由系统预设 -->
          <el-select v-model="regForm.roleCode" style="width: 100%" size="large">
            <el-option label="交警" value="TRAFFIC_POLICE" />
            <el-option label="无人机操作员" value="DRONE_OPERATOR" />
          </el-select>
        </el-form-item>
        <el-button type="primary" size="large" style="width: 100%" :loading="loading" @click="handleRegister">注 册</el-button>
        <div class="switch-link">
          已有账号？<el-link type="primary" @click="isRegister = false">返回登录</el-link>
        </div>
      </el-form>

      <!-- ========== 演示账号快捷登录 ========== -->
      <el-divider />
      <div class="demo-box">
        <div class="demo-title">演示账号</div>
        <el-row :gutter="8">
          <!-- 点击后自动填充对应账号密码到登录表单 -->
          <el-col :span="8"><el-button text size="small" @click="fillDemo('admin','admin123')">管理员</el-button></el-col>
          <el-col :span="8"><el-button text size="small" @click="fillDemo('police1','police123')">交警</el-button></el-col>
          <el-col :span="8"><el-button text size="small" @click="fillDemo('operator1','operator123')">操作员</el-button></el-col>
        </el-row>
      </div>
    </el-card>
  </div>
</template>

<script setup>
/**
 * LoginView 脚本部分 — 使用 Vue 3 Composition API（<script setup> 语法糖）
 *
 * <script setup> 是 Vue 3.2+ 的编译时语法糖：
 * - 顶层变量自动暴露给模板（无需 return）
 * - import 的组件自动注册（无需 components 选项）
 * - 更简洁的代码结构
 */
import { reactive, ref } from 'vue'          // Vue 响应式 API
import { useRouter } from 'vue-router'        // 路由导航
import { ElMessage } from 'element-plus'      // 消息提示
import { loginApi, registerApi } from '../../api/auth'  // 认证 API
import { useAuthStore } from '../../stores/auth'        // 认证状态管理

// ==================== 响应式数据 ====================
const router = useRouter()          // 路由实例，用于编程式导航
const authStore = useAuthStore()    // Pinia 认证 store
const isRegister = ref(false)       // 控制登录/注册表单切换（false=登录，true=注册）
const loading = ref(false)          // 按钮加载状态（防止重复提交）

// 登录表单数据（默认填充管理员账号，方便演示）
const loginForm = reactive({ username: 'admin', password: 'admin123' })
// 注册表单数据（默认角色为交警）
const regForm = reactive({ username: '', password: '', realName: '', phone: '', roleCode: 'TRAFFIC_POLICE' })

/**
 * 填充演示账号 — 点击演示账号按钮时调用
 * @param {string} u - 用户名
 * @param {string} p - 密码
 */
const fillDemo = (u, p) => {
  loginForm.username = u
  loginForm.password = p
  isRegister.value = false  // 切换回登录模式
}

/**
 * 处理登录 — 调用后端登录接口，保存 Token 并跳转
 *
 * 流程：
 * 1. 校验表单非空
 * 2. 调用 loginApi() 发送 POST /api/auth/login
 * 3. 后端返回 {token, id, username, realName, roles, permissions}
 * 4. 解构出 token 和 userInfo，存入 authStore
 * 5. 跳转到工作台 /dashboard
 */
const handleLogin = async () => {
  if (!loginForm.username || !loginForm.password) {
    ElMessage.warning('请输入用户名和密码')
    return
  }
  loading.value = true
  try {
    const data = await loginApi(loginForm)
    // 解构：token 单独取出，剩余字段作为 userInfo
    const { token, ...userInfo } = data
    authStore.setAuth(token, userInfo)  // 保存到 Pinia + localStorage
    ElMessage.success('登录成功')
    router.push('/dashboard')           // 跳转到工作台
  } finally {
    loading.value = false               // 无论成功失败都恢复按钮状态
  }
}

/**
 * 处理注册 — 调用后端注册接口，成功后自动切换到登录
 *
 * 流程：
 * 1. 校验必填字段
 * 2. 调用 registerApi() 发送 POST /api/auth/register
 * 3. 注册成功后，将注册的用户名密码填入登录表单
 * 4. 切换到登录模式，用户可直接点击登录
 */
const handleRegister = async () => {
  if (!regForm.username || !regForm.password || !regForm.realName) {
    ElMessage.warning('请填写必要信息')
    return
  }
  loading.value = true
  try {
    await registerApi(regForm)
    ElMessage.success('注册成功，请登录')
    // 自动填充登录表单，方便用户直接登录
    loginForm.username = regForm.username
    loginForm.password = regForm.password
    isRegister.value = false  // 切换回登录模式
  } finally {
    loading.value = false
  }
}
</script>

<!-- scoped 样式：只作用于当前组件，不会影响其他组件 -->
<style scoped>
/* 登录页容器：全屏、居中、深蓝渐变背景 */
.login-page {
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #0f172a 0%, #1e3a5f 50%, #1d4ed8 100%);
  position: relative;
  overflow: hidden;
}
/* 左侧背景文字定位 */
.login-bg-text {
  position: absolute;
  top: 15%;
  left: 8%;
  color: rgba(255, 255, 255, 0.85);
}
.bg-title {
  font-size: 32px;
  font-weight: 700;
  margin-bottom: 12px;
}
.bg-desc {
  font-size: 16px;
  color: rgba(255, 255, 255, 0.6);
}
/* 登录卡片：固定宽度、圆角、浮于背景之上 */
.login-card {
  width: 440px;
  border-radius: 16px;
  z-index: 1;
}
.card-header {
  margin-bottom: 8px;
}
.login-title {
  text-align: center;
  font-size: 22px;
  font-weight: 700;
  color: #303133;
}
/* 登录/注册切换链接 */
.switch-link {
  text-align: center;
  margin-top: 16px;
  font-size: 13px;
  color: #909399;
}
/* 演示账号区域 */
.demo-box {
  text-align: center;
}
.demo-title {
  font-size: 13px;
  color: #909399;
  margin-bottom: 6px;
}
</style>
