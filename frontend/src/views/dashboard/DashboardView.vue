<!--
  工作台页面组件 DashboardView.vue
  
  【功能说明】
  登录后的首页，展示系统核心运营指标和快捷操作入口。
  
  【页面布局】
  第一行：8个统计卡片（事故任务总数、已完成、证据总量、完成率、在线无人机、待处理、响应时间、报告）
  第二行：快捷操作按钮（左） + 近七日任务趋势柱状图（右，ECharts）
  第三行：最近事故任务表格（左） + 系统公告（右）
  
  【数据来源】
  - fetchOverviewApi() → GET /api/statistics/overview → 统计卡片数据
  - fetchTasksApi() → GET /api/tasks → 最近任务列表（取前8条）
  - fetchTrendApi() → GET /api/statistics/trend → 趋势图数据
  
  【子组件】StatusCard — 统计卡片组件（显示标题、数值、描述、图标）
  【路由路径】/dashboard（见 router/index.js）
-->
<template>
  <div>
    <!-- ========== 第一行：核心统计卡片（4个） ========== -->
    <el-row :gutter="16">
      <el-col :span="6">
        <StatusCard title="事故任务总数" :value="overview.taskCount || 0" description="系统累计接入事故任务" color="#409EFF" icon="📋" />
      </el-col>
      <el-col :span="6">
        <StatusCard title="已完成任务" :value="overview.completedTaskCount || 0" description="完成现场闭环取证" color="#67C23A" icon="✅" />
      </el-col>
      <el-col :span="6">
        <StatusCard title="证据总量" :value="overview.evidenceCount || 0" description="图片 / 视频 / 文件总数" color="#E6A23C" icon="📷" />
      </el-col>
      <el-col :span="6">
        <StatusCard title="任务完成率" :value="(overview.missionCompletionRate || 0) + '%'" description="无人机任务完成情况" color="#F56C6C" icon="🚁" />
      </el-col>
    </el-row>

    <!-- ========== 第二行：补充统计卡片（4个） ========== -->
    <el-row :gutter="16" style="margin-top: 16px">
      <el-col :span="6">
        <StatusCard title="在线无人机" :value="`${overview.idleDroneCount || 0} / ${overview.droneCount || 0}`" description="空闲 / 总数" color="#909399" icon="📡" />
      </el-col>
      <el-col :span="6">
        <StatusCard title="待处理任务" :value="overview.newTaskCount || 0" description="等待调度的新任务" color="#F56C6C" icon="⏳" />
      </el-col>
      <el-col :span="6">
        <StatusCard title="平均响应时间" :value="`${overview.avgResponseTime || 0}s`" description="无人机平均响应时间" color="#409EFF" icon="⚡" />
      </el-col>
      <el-col :span="6">
        <StatusCard title="已审批报告" :value="`${overview.approvedReportCount || 0} / ${overview.reportCount || 0}`" description="审批通过 / 报告总数" color="#67C23A" icon="📝" />
      </el-col>
    </el-row>

    <!-- ========== 第三行：快捷操作 + 趋势图 ========== -->
    <el-row :gutter="16" style="margin-top: 16px">
      <!-- 左侧：快捷操作按钮区 -->
      <el-col :span="8">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>快捷操作</span>
            </div>
          </template>
          <div class="quick-actions">
            <el-button type="primary" @click="$router.push('/tasks')">
              <span>📋</span> 新建事故任务
            </el-button>
            <el-button type="success" @click="$router.push('/drones')">
              <span>🚁</span> 无人机控制
            </el-button>
            <el-button type="warning" @click="$router.push('/evidences')">
              <span>📷</span> 上传证据
            </el-button>
            <el-button type="info" @click="$router.push('/reports')">
              <span>📝</span> 报告管理
            </el-button>
            <el-button @click="$router.push('/statistics')">
              <span>📊</span> 统计分析
            </el-button>
            <el-button v-if="hasPermission('user:manage')" type="danger" @click="$router.push('/users')">
              <span>👥</span> 用户管理
            </el-button>
          </div>
        </el-card>
      </el-col>
      <!-- 右侧：近七日任务趋势柱状图（ECharts 渲染） -->
      <el-col :span="16">
        <el-card shadow="never">
          <template #header>近七日任务趋势</template>
          <!-- ref="trendRef"：通过模板引用获取 DOM 元素，供 ECharts 初始化 -->
          <div ref="trendRef" class="chart-box"></div>
        </el-card>
      </el-col>
    </el-row>

    <!-- ========== 第四行：最近任务表格 + 系统公告 ========== -->
    <el-row :gutter="16" style="margin-top: 16px">
      <!-- 左侧：最近事故任务表格（显示前8条） -->
      <el-col :span="16">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>最近事故任务</span>
              <el-button text type="primary" @click="$router.push('/tasks')">查看全部</el-button>
            </div>
          </template>
          <el-table :data="recentTasks" border size="small">
            <el-table-column prop="taskNo" label="任务编号" min-width="150" />
            <el-table-column prop="accidentType" label="事故类型" width="90">
              <template #default="scope">
                <el-tag :type="typeTagColor(scope.row.accidentType)" size="small">{{ scope.row.accidentType }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="locationName" label="事故地点" min-width="200" show-overflow-tooltip />
            <el-table-column prop="status" label="状态" width="110">
              <template #default="scope">
                <el-tag :type="statusTagType(scope.row.status)" size="small">{{ statusLabel(scope.row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="创建时间" width="170" />
          </el-table>
        </el-card>
      </el-col>
      <!-- 右侧：系统公告（静态内容，可后续改为动态） -->
      <el-col :span="8">
        <el-card shadow="never">
          <template #header>系统公告</template>
          <div class="notice-list">
            <div class="notice-item">
              <el-tag type="danger" size="small">重要</el-tag>
              <span>系统已升级至V2.0版本，新增热力图分析功能</span>
            </div>
            <div class="notice-item">
              <el-tag type="warning" size="small">通知</el-tag>
              <span>无人机DJI-AIR3-005正在维护中，预计明日恢复</span>
            </div>
            <div class="notice-item">
              <el-tag size="small">提示</el-tag>
              <span>请及时审批已提交的事故报告</span>
            </div>
            <div class="notice-item">
              <el-tag type="success" size="small">更新</el-tag>
              <span>新增无人机遥测数据实时展示功能</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
/**
 * DashboardView 脚本部分
 *
 * 页面加载时并行请求统计概览和任务列表数据，
 * 然后使用 ECharts 渲染近七日任务趋势柱状图。
 */
import { nextTick, onMounted, reactive, ref } from 'vue'
import * as echarts from 'echarts'                              // ECharts 图表库
import StatusCard from '../../components/StatusCard.vue'        // 统计卡片子组件
import { fetchOverviewApi, fetchTrendApi } from '../../api/stats'  // 统计 API
import { fetchTasksApi } from '../../api/task'                  // 任务 API
import { useAuthStore } from '../../stores/auth'                // 认证 store

// ==================== 响应式数据 ====================
const authStore = useAuthStore()
const overview = reactive({})     // 统计概览数据（taskCount, droneCount, ...）
const recentTasks = ref([])       // 最近任务列表（取前8条显示在表格中）
const trendRef = ref(null)        // ECharts 图表容器的 DOM 引用

/** 权限检查 — 控制"用户管理"快捷按钮的显示 */
const hasPermission = (code) => (authStore.userInfo.permissions || []).includes(code)

/** 任务状态 → Tag 颜色映射 */
const statusTagType = (status) => {
  const map = { NEW: 'info', DISPATCHED: 'warning', IN_PROGRESS: '', COMPLETED: 'success' }
  return map[status] || 'info'
}

/** 任务状态 → 中文标签映射 */
const statusLabel = (status) => {
  const map = { NEW: '待处理', DISPATCHED: '已调度', IN_PROGRESS: '进行中', COMPLETED: '已完成' }
  return map[status] || status
}

/** 事故类型 → Tag 颜色映射 */
const typeTagColor = (type) => {
  const map = { '追尾': '', '刮擦': 'warning', '侧翻': 'danger', '多车事故': 'danger' }
  return map[type] || 'info'
}

/**
 * 页面挂载后执行 — 加载数据并渲染图表
 *
 * 流程：
 * 1. 并行请求统计概览和任务列表（Promise.all 提升加载速度）
 * 2. 将概览数据赋值给 overview（reactive 对象用 Object.assign）
 * 3. 取任务列表前8条作为"最近任务"
 * 4. 等待 DOM 更新后（nextTick），初始化 ECharts 图表
 * 5. 请求趋势数据，配置柱状图选项并渲染
 */
onMounted(async () => {
  // 并行请求：统计概览 + 任务列表
  const [overviewData, tasks] = await Promise.all([
    fetchOverviewApi(),
    fetchTasksApi(),
  ])
  Object.assign(overview, overviewData)   // 合并到 reactive 对象
  recentTasks.value = tasks.slice(0, 8)   // 取前8条

  // 等待 DOM 渲染完成后初始化 ECharts
  await nextTick()
  if (trendRef.value) {
    const trendData = await fetchTrendApi()  // 请求趋势数据 [{name:"2025-03-01", value:5}, ...]
    const chart = echarts.init(trendRef.value)  // 初始化 ECharts 实例
    chart.setOption({
      tooltip: { trigger: 'axis' },           // 鼠标悬停提示
      grid: { left: 40, right: 20, top: 10, bottom: 30 },  // 图表边距
      xAxis: { type: 'category', data: trendData.map((item) => item.name), axisLabel: { fontSize: 11 } },  // X轴：日期
      yAxis: { type: 'value', minInterval: 1 },  // Y轴：事故数（整数）
      series: [{
        type: 'bar',                          // 柱状图
        data: trendData.map((item) => item.value),
        itemStyle: { borderRadius: [4, 4, 0, 0], color: '#409EFF' },  // 圆角蓝色柱子
      }],
    })
  }
})
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.quick-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}
.quick-actions .el-button {
  flex: 1;
  min-width: 120px;
}
.chart-box {
  height: 220px;
}
.notice-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.notice-item {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  line-height: 1.6;
  font-size: 13px;
  color: #606266;
}
</style>
