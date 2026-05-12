/**
 * Vite 构建工具配置文件
 *
 * Vite 是新一代前端构建工具，相比 Webpack 具有更快的冷启动和热更新速度。
 * 本文件配置了 Vue 插件、路径别名和开发服务器代理。
 *
 * 【核心配置项】
 * 1. plugins  — 注册 Vue 单文件组件（.vue）编译插件
 * 2. resolve.alias — 配置 @ 路径别名，指向 src 目录（简化 import 路径）
 * 3. server   — 开发服务器配置（端口、代理）
 *
 * 【代理说明】
 * 开发环境下，前端运行在 localhost:5173，后端运行在 localhost:8080。
 * 通过 proxy 配置，将 /api 和 /uploads 开头的请求转发到后端，解决跨域问题。
 * 生产环境部署时，通常由 Nginx 统一代理，不需要此配置。
 */
import { defineConfig } from 'vite'   // Vite 配置函数
import vue from '@vitejs/plugin-vue'   // Vue 3 单文件组件编译插件
import path from 'path'                // Node.js 路径处理模块

export default defineConfig({
  // ==================== 插件配置 ====================
  // vue() 插件使 Vite 能够编译 .vue 单文件组件（SFC）
  plugins: [vue()],

  // ==================== 路径解析配置 ====================
  resolve: {
    alias: {
      // @ 别名指向 src 目录
      // 使用示例：import request from '@/utils/request' 等价于 import request from './src/utils/request'
      // 这样无论文件在哪个层级，都可以用 @ 开头的绝对路径引用 src 下的模块
      '@': path.resolve(__dirname, 'src'),
    },
  },

  // ==================== 开发服务器配置 ====================
  server: {
    host: '0.0.0.0',   // 监听所有网络接口（允许局域网访问，方便手机调试）
    port: 5173,         // 开发服务器端口（Vite 默认端口）

    // 代理配置 — 解决开发环境前后端跨域问题
    proxy: {
      // /api 开头的请求 → 转发到后端 Spring Boot（localhost:8080）
      // 例如：前端请求 /api/auth/login → 实际发送到 http://localhost:8080/api/auth/login
      '/api': {
        target: 'http://localhost:8080',  // 后端服务地址
        changeOrigin: true,               // 修改请求头中的 Origin，避免后端拒绝跨域
      },
      // /uploads 开头的请求 → 转发到后端（用于访问上传的证据文件）
      // 例如：前端 <img src="/uploads/evidence/xxx.jpg"> → 实际从后端获取文件
      '/uploads': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
})
