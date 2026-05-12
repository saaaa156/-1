<!--
  StatisticsView.vue — 数据统计与可视化页面
  ============================================
  功能概述：
    1. 顶部两行 StatusCard 展示系统核心运营指标（8个卡片）
    2. 中部四个 ECharts 图表：
       - 近7日事故趋势（柱状图）
       - 事故类型分布（环形饼图）
       - 24小时事故时段分布（面积折线图）
       - 事故区域分布（水平条形图，取 TOP10）
    3. 底部无人机性能统计表格，展示每架无人机的任务完成情况

  数据来源（均来自 /api/stats 模块）：
    - fetchOverviewApi()          → 概览指标（taskCount, droneCount, evidenceCount 等）
    - fetchTrendApi()             → 近7日趋势，返回 [{name: '日期', value: 数量}]
    - fetchTypesApi()             → 事故类型分布，返回 [{name: '类型', value: 数量}]
    - fetchHoursApi()             → 24小时分布，返回 [{name: '小时', value: 数量}]
    - fetchAreasApi()             → 区域分布，返回 [{name: '区域', value: 数量}]
    - fetchDronePerformanceApi()  → 无人机性能列表

  技术要点：
    - 所有 API 使用 Promise.all 并行请求，加快页面加载速度
    - 每个 API 调用都有 .catch(() => fallback) 容错，单个接口失败不影响其他图表
    - ECharts 图表通过 ref 获取 DOM 容器，在 nextTick 后初始化确保 DOM 已渲染
    - 监听 window resize 事件，自动调整图表尺寸以适配窗口变化
    - 后端 SQL 统一返回 name/value 字段，前端图表直接使用无需字段映射
-->
<template>
  <div>
    <!-- ========== 第一行：核心业务指标卡片（4个） ========== -->
    <el-row :gutter="16">
      <!-- 事故任务总量 -->
      <el-col :span="6">
        <StatusCard title="事故任务" :value="overview.taskCount || 0" description="任务总量" color="#409EFF" icon="📋" />
      </el-col>
      <!-- 系统管理的无人机总数 -->
      <el-col :span="6">
        <StatusCard title="无人机数量" :value="overview.droneCount || 0" description="在线管理无人机" color="#67C23A" icon="🚁" />
      </el-col>
      <!-- 采集的证据文件总数（图片+视频） -->
      <el-col :span="6">
        <StatusCard title="证据文件" :value="overview.evidenceCount || 0" description="图像视频总数" color="#E6A23C" icon="📷" />
      </el-col>
      <!-- 无人机任务完成率百分比 -->
      <el-col :span="6">
        <StatusCard title="完成率" :value="(overview.missionCompletionRate || 0) + '%'" description="无人机任务完成率" color="#F56C6C" icon="✅" />
      </el-col>
    </el-row>

    <!-- ========== 第二行：运维效率指标卡片（4个） ========== -->
    <el-row :gutter="16" style="margin-top: 16px">
      <!-- 从任务创建到无人机起飞的平均响应时间（秒） -->
      <el-col :span="6">
        <StatusCard title="平均响应" :value="`${overview.avgResponseTime || 0}s`" description="平均响应时间" color="#409EFF" icon="⚡" />
      </el-col>
      <!-- 无人机单次任务的平均飞行时长（分钟） -->
      <el-col :span="6">
        <StatusCard title="平均时长" :value="`${overview.avgMissionDuration || 0}min`" description="任务平均飞行时长" color="#67C23A" icon="⏱" />
      </el-col>
      <!-- 已通过审批的事故报告数量 -->
      <el-col :span="6">
        <StatusCard title="已审批报告" :value="overview.approvedReportCount || 0" description="审批通过的报告" color="#E6A23C" icon="📝" />
      </el-col>
      <!-- 当前处于空闲状态、可立即调度的无人机数量 -->
      <el-col :span="6">
        <StatusCard title="空闲无人机" :value="overview.idleDroneCount || 0" description="当前可调度" color="#67C23A" icon="🟢" />
      </el-col>
    </el-row>

    <!-- ========== 趋势柱状图 + 类型饼图（左右布局） ========== -->
    <el-row :gutter="16" style="margin-top: 20px">
      <el-col :span="14">
        <el-card shadow="hover">
          <template #header><span>近7日事故趋势</span></template>
          <!-- ECharts 柱状图容器，通过 ref 绑定 -->
          <div ref="trendChartRef" style="height: 320px"></div>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card shadow="hover">
          <template #header><span>事故类型分布</span></template>
          <!-- ECharts 环形饼图容器 -->
          <div ref="typeChartRef" style="height: 320px"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- ========== 时段折线图 + 区域条形图（左右布局） ========== -->
    <el-row :gutter="16" style="margin-top: 20px">
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span>24小时事故时段分布</span></template>
          <!-- ECharts 面积折线图容器 -->
          <div ref="hourChartRef" style="height: 320px"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header><span>事故区域分布</span></template>
          <!-- ECharts 水平条形图容器 -->
          <div ref="areaChartRef" style="height: 320px"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- ========== 无人机性能统计表格 ========== -->
    <el-card shadow="hover" style="margin-top: 20px">
      <template #header><span>无人机性能统计</span></template>
      <el-table :data="dronePerformance" stripe>
        <el-table-column prop="droneName" label="名称" width="120" />
        <el-table-column prop="model" label="型号" width="160" />
        <el-table-column prop="droneCode" label="编号" width="140" />
        <el-table-column prop="totalMissions" label="总任务数" width="100" align="center" />
        <el-table-column prop="completedMissions" label="已完成" width="100" align="center" />
        <!-- 完成率使用 Element Plus 进度条组件可视化展示 -->
        <el-table-column label="完成率" width="120" align="center">
          <template #default="{ row }">
            <el-progress
              :percentage="Number(row.completionRate) || 0"
              :stroke-width="14"
              :text-inside="true"
            />
          </template>
        </el-table-column>
        <el-table-column prop="totalFlightMinutes" label="总飞行(min)" width="120" align="center" />
        <el-table-column prop="avgFlightMinutes" label="平均飞行(min)" width="130" align="center" />
        <el-table-column prop="totalEvidences" label="采集证据数" width="110" align="center" />
        <!-- 无人机状态标签：IDLE=空闲(绿), FLYING=飞行中(橙), MAINTENANCE=维护中(红) -->
        <el-table-column label="状态" width="100" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 'IDLE' ? 'success' : row.status === 'FLYING' ? 'warning' : row.status === 'MAINTENANCE' ? 'danger' : 'info'" size="small">
              {{ row.status === 'IDLE' ? '空闲' : row.status === 'FLYING' ? '飞行中' : row.status === 'MAINTENANCE' ? '维护中' : row.status }}
            </el-tag>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
/**
 * StatisticsView.vue — 数据统计与可视化页面脚本
 *
 * 使用 Vue 3 Composition API (<script setup>) 组织逻辑：
 * 1. 页面挂载时并行请求 6 个统计 API
 * 2. 将概览数据绑定到 StatusCard 卡片
 * 3. 将图表数据传入 4 个 ECharts 初始化函数
 * 4. 监听窗口 resize 事件，自动调整图表尺寸
 */
import { ref, onMounted, nextTick } from 'vue'
import * as echarts from 'echarts'                // ECharts 图表库
import StatusCard from '@/components/StatusCard.vue' // 自定义统计卡片组件
import { fetchOverviewApi, fetchTrendApi, fetchTypesApi, fetchHoursApi, fetchAreasApi, fetchDronePerformanceApi } from '@/api/stats'

// ==================== 响应式数据 ====================

/** 概览指标对象，包含 taskCount, droneCount, evidenceCount 等字段 */
const overview = ref({})

/** 无人机性能统计列表，每项包含 droneName, model, totalMissions 等 */
const dronePerformance = ref([])

// ==================== ECharts DOM 引用 ====================
// 通过 ref 绑定模板中的 div 容器，用于 echarts.init()

const trendChartRef = ref(null)   // 近7日趋势柱状图容器
const typeChartRef = ref(null)    // 事故类型饼图容器
const hourChartRef = ref(null)    // 24小时时段折线图容器
const areaChartRef = ref(null)    // 区域分布条形图容器

/** ECharts 实例引用（非响应式），用于 resize 和销毁 */
let trendChart, typeChart, hourChart, areaChart

// ==================== 生命周期：页面挂载 ====================

onMounted(async () => {
  /**
   * 使用 Promise.all 并行请求所有统计接口，提升加载速度
   * 每个请求都有 .catch() 容错：单个接口失败返回空数据，不影响其他图表渲染
   *
   * 注意：request.js 拦截器已经解包 res.data，
   *       所以这里拿到的直接是后端 ApiResponse.data 字段的内容
   */
  const [ovRes, trendRes, typeRes, hourRes, areaRes, perfRes] = await Promise.all([
    fetchOverviewApi().catch(() => ({})),
    fetchTrendApi().catch(() => []),
    fetchTypesApi().catch(() => []),
    fetchHoursApi().catch(() => []),
    fetchAreasApi().catch(() => []),
    fetchDronePerformanceApi().catch(() => [])
  ])

  // 绑定概览数据到 StatusCard 卡片
  overview.value = ovRes || {}
  // 绑定无人机性能数据到表格
  dronePerformance.value = perfRes || []

  // 等待 DOM 更新完成后再初始化 ECharts（确保容器已渲染到页面）
  await nextTick()

  // 后端 SQL 统一返回 name/value 字段，前端图表直接使用
  initTrendChart(trendRes || [])
  initTypeChart(typeRes || [])
  initHourChart(hourRes || [])
  initAreaChart(areaRes || [])
})

// ==================== ECharts 图表初始化函数 ====================

/**
 * 初始化近7日事故趋势柱状图
 * @param {Array} data - 后端返回的 [{name: '2025-03-25', value: 5}, ...] 格式数据
 *
 * 图表特点：
 * - 使用渐变色柱体（蓝色系 #409EFF → #79bbff）
 * - 柱体顶部圆角美化
 * - X轴标签旋转30度防止日期重叠
 */
function initTrendChart(data) {
  if (!trendChartRef.value) return
  trendChart = echarts.init(trendChartRef.value)
  trendChart.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: data.map(d => d.name), axisLabel: { rotate: 30 } },
    yAxis: { type: 'value', minInterval: 1 },  // minInterval: 1 确保Y轴只显示整数
    series: [{
      name: '事故数',
      type: 'bar',
      data: data.map(d => d.value),
      itemStyle: {
        // 从上到下的线性渐变色
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: '#409EFF' },
          { offset: 1, color: '#79bbff' }
        ]),
        borderRadius: [4, 4, 0, 0]  // 顶部圆角
      }
    }],
    grid: { left: 40, right: 20, top: 20, bottom: 40 }
  })
}

/**
 * 初始化事故类型分布环形饼图
 * @param {Array} data - 后端返回的 [{name: '追尾', value: 12}, ...] 格式数据
 *
 * 图表特点：
 * - 环形饼图（radius: ['40%', '65%']），中间留空更美观
 * - 5种预设颜色循环使用
 * - 标签显示类型名称和百分比
 * - 鼠标悬停时有阴影高亮效果
 */
function initTypeChart(data) {
  if (!typeChartRef.value) return
  typeChart = echarts.init(typeChartRef.value)
  const colors = ['#409EFF', '#67C23A', '#E6A23C', '#F56C6C', '#909399']
  typeChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} ({d}%)' },
    legend: { bottom: 0, type: 'scroll' },  // 底部图例，超出时可滚动
    series: [{
      type: 'pie',
      radius: ['40%', '65%'],   // 内外半径，形成环形
      center: ['50%', '45%'],   // 稍微上移，给底部图例留空间
      data: data.map((d, i) => ({ name: d.name, value: d.value, itemStyle: { color: colors[i % colors.length] } })),
      label: { formatter: '{b}\n{d}%' },  // 标签：类型名 + 换行 + 百分比
      emphasis: { itemStyle: { shadowBlur: 10, shadowColor: 'rgba(0,0,0,0.3)' } }
    }]
  })
}

/**
 * 初始化24小时事故时段分布面积折线图
 * @param {Array} data - 后端返回的 [{name: '8', value: 3}, ...] 格式数据
 *                       name 为小时数（0-23），value 为该时段事故数
 *
 * 图表特点：
 * - 平滑曲线（smooth: true）
 * - 红色系面积填充，从上到下渐变透明
 * - X轴显示完整24小时刻度（0:00 ~ 23:00）
 * - 先创建24长度的零数组，再按后端数据填充，确保无数据的时段显示为0
 */
function initHourChart(data) {
  if (!hourChartRef.value) return
  hourChart = echarts.init(hourChartRef.value)
  // 生成24小时的X轴标签：['0:00', '1:00', ..., '23:00']
  const hours = Array.from({ length: 24 }, (_, i) => `${i}:00`)
  // 初始化24个时段的计数为0
  const counts = Array(24).fill(0)
  // 将后端返回的数据填入对应小时的位置（name=小时数, value=事故数）
  data.forEach(d => { const h = Number(d.name); if (h >= 0 && h < 24) counts[h] = d.value })
  hourChart.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: hours, axisLabel: { rotate: 45, fontSize: 10 } },
    yAxis: { type: 'value', minInterval: 1 },
    series: [{
      name: '事故数',
      type: 'line',
      smooth: true,       // 平滑曲线
      areaStyle: {        // 面积填充：红色渐变到透明
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(245,108,108,0.5)' },
          { offset: 1, color: 'rgba(245,108,108,0.05)' }
        ])
      },
      lineStyle: { color: '#F56C6C', width: 2 },
      itemStyle: { color: '#F56C6C' },
      data: counts
    }],
    grid: { left: 40, right: 20, top: 20, bottom: 50 }
  })
}

/**
 * 初始化事故区域分布水平条形图
 * @param {Array} data - 后端返回的 [{name: '朝阳区', value: 15}, ...] 格式数据
 *
 * 图表特点：
 * - 水平条形图，Y轴显示区域名称
 * - 按事故数降序排列，只取 TOP10
 * - 橙色系渐变色（#E6A23C → #f5d89a）
 * - 条形右侧圆角
 * - Y轴标签最大宽度80px，超出截断
 */
function initAreaChart(data) {
  if (!areaChartRef.value) return
  areaChart = echarts.init(areaChartRef.value)
  // 按事故数降序排列，取前10个区域
  const sorted = [...data].sort((a, b) => b.value - a.value).slice(0, 10)
  areaChart.setOption({
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    xAxis: { type: 'value', minInterval: 1 },
    // reverse() 使最大值显示在顶部（ECharts Y轴从下到上）
    yAxis: { type: 'category', data: sorted.map(d => d.name).reverse(), axisLabel: { width: 80, overflow: 'truncate' } },
    series: [{
      name: '事故数',
      type: 'bar',
      data: sorted.map(d => d.value).reverse(),
      itemStyle: {
        // 从左到右的水平渐变色
        color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
          { offset: 0, color: '#E6A23C' },
          { offset: 1, color: '#f5d89a' }
        ]),
        borderRadius: [0, 4, 4, 0]  // 右侧圆角
      }
    }],
    grid: { left: 100, right: 30, top: 10, bottom: 20 }
  })
}

// ==================== 窗口自适应 ====================

/**
 * 监听浏览器窗口大小变化，自动调整所有 ECharts 图表尺寸
 * 使用可选链操作符 ?. 安全调用，避免图表未初始化时报错
 */
window.addEventListener('resize', () => {
  trendChart?.resize()
  typeChart?.resize()
  hourChart?.resize()
  areaChart?.resize()
})
</script>

<style scoped>
/* 本页面样式主要由 Element Plus 组件和 ECharts 内联样式控制，无额外自定义样式 */
</style>
