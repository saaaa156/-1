<!--
  StatusCard.vue — 统计指标卡片组件（通用复用组件）
  ==================================================
  功能概述：
    展示单个统计指标的卡片，包含标题、数值、描述文字和图标。
    广泛用于 DashboardView（工作台）和 StatisticsView（统计分析）页面。

  Props 参数：
    - title       {String}         — 卡片标题（如"事故任务"、"无人机数量"）
    - value       {String|Number}  — 核心数值（如 42、"85%"、"12.5s"）
    - description {String}         — 补充描述文字（如"任务总量"、"在线管理无人机"）
    - color       {String}         — 主题色（影响数值颜色和图标背景色，如 '#409EFF'）
    - icon        {String}         — Emoji 图标（如 '📋'、'🚁'、'📷'）

  布局结构：
    ┌─────────────────────────────┐
    │  标题（灰色小字）    ┌────┐ │
    │  数值（大号粗体）    │图标│ │
    │  描述（灰色小字）    └────┘ │
    └─────────────────────────────┘

  样式特点：
    - 卡片圆角 14px，hover 时显示阴影
    - 数值字体 28px 加粗，使用 props.color 着色
    - 图标区域 52x52px 圆角方块，背景色为主题色 + 15% 透明度
-->
<template>
  <!-- el-card 使用 hover 阴影效果，鼠标悬停时有浮起感 -->
  <el-card shadow="hover" class="status-card">
    <div class="card-content">
      <!-- 左侧：文字信息区域 -->
      <div class="left">
        <div class="title">{{ title }}</div>
        <!-- 数值使用 props.color 动态着色 -->
        <div class="value" :style="{ color: color || '#303133' }">{{ value }}</div>
        <div class="desc">{{ description }}</div>
      </div>
      <!-- 右侧：图标区域（仅在传入 icon 时显示） -->
      <!-- 背景色 = 主题色 + '15'（即 HEX 透明度约 8%），形成淡色背景 -->
      <div v-if="icon" class="icon-box" :style="{ background: (color || '#409EFF') + '15' }">
        <span class="icon">{{ icon }}</span>
      </div>
    </div>
  </el-card>
</template>

<script setup>
/**
 * StatusCard 组件 Props 定义
 *
 * 使用 defineProps 声明组件接收的属性：
 * - title: 卡片标题文字
 * - value: 核心统计数值，支持字符串和数字类型
 * - description: 数值下方的补充说明文字
 * - color: 主题颜色，影响数值文字颜色和图标背景色
 * - icon: Emoji 图标字符，显示在卡片右侧
 */
defineProps({
  title: String,
  value: [String, Number],
  description: {
    type: String,
    default: '',
  },
  color: {
    type: String,
    default: '#303133',   // 默认深灰色（Element Plus 主文字色）
  },
  icon: {
    type: String,
    default: '',          // 默认无图标
  },
})
</script>

<style scoped>
/* 卡片整体：大圆角设计 */
.status-card {
  border-radius: 14px;
}

/* 卡片内容：左右 flex 布局 */
.card-content {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

/* 左侧文字区域：占据剩余空间 */
.left {
  flex: 1;
}

/* 标题：灰色小字 */
.title {
  color: #909399;
  font-size: 13px;
  margin-bottom: 8px;
}

/* 核心数值：大号粗体，颜色由 props.color 动态控制 */
.value {
  font-size: 28px;
  font-weight: 700;
  margin-bottom: 6px;
  line-height: 1.2;
}

/* 描述文字：灰色更小字 */
.desc {
  color: #909399;
  font-size: 12px;
}

/* 图标容器：固定尺寸圆角方块，背景色为主题色淡化版 */
.icon-box {
  width: 52px;
  height: 52px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;         /* 防止被左侧内容挤压 */
}

/* Emoji 图标大小 */
.icon {
  font-size: 24px;
}
</style>
