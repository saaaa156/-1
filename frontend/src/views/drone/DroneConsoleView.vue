<!--
  无人机控制台页面 DroneConsoleView.vue
  
  【功能说明】
  本系统的核心特色页面，操作员可通过 Web 端实时监控和远程控制无人机。
  - 无人机卡片列表：展示所有无人机的基本信息（编号、型号、电量、坐标、状态）
  - 指令下发：起飞、悬停、环绕拍摄、返航、降落（通过 MockDroneGateway 模拟）
  - 遥测数据：选中无人机后展示历史遥测记录（表格+折线图）
  - 飞行任务日志：展示该无人机的所有飞行任务记录
  
  【页面布局】
  上方：无人机卡片网格（每行3个，点击选中高亮）
  中间：遥测数据面板（左侧表格 + 右侧 ECharts 折线图）
  下方：飞行任务日志表格
  
  【数据来源】
  - fetchDronesApi() → GET /api/drones → 无人机列表
  - fetchDroneTelemetryApi() → GET /api/drones/{id}/telemetry → 遥测数据
  - fetchDroneMissionsApi() → GET /api/drones/{id}/missions → 飞行任务
  - sendDroneCommandApi() → POST /api/drones/{id}/command → 下发指令
  
  【路由路径】/drones（见 router/index.js）
-->
<template>
  <div>
    <!-- ========== 无人机卡片列表 ========== -->
    <!-- 每行3个卡片（:span="8"），点击卡片选中该无人机并加载遥测数据 -->
    <el-row :gutter="16">
      <el-col v-for="item in drones" :key="item.id" :span="8" style="margin-bottom: 16px">
        <el-card shadow="hover" :class="{ 'active-drone': selectedDroneId === item.id }" @click="selectDrone(item)">
          <template #header>
            <div class="card-header">
              <span>{{ item.name }}</span>
              <el-tag :type="droneStatusType(item.status)" size="small">{{ droneStatusLabel(item.status) }}</el-tag>
            </div>
          </template>
          <div class="info-item">编号：{{ item.droneCode }}</div>
          <div class="info-item">型号：{{ item.model }}</div>
          <div class="info-item">电量：
            <el-progress :percentage="item.batteryLevel || 0" :color="batteryColor(item.batteryLevel)" :stroke-width="14" style="width: 120px; display: inline-flex" />
          </div>
          <div class="info-item">坐标：{{ item.longitude }}, {{ item.latitude }}</div>
          <div class="info-item">操作员ID：{{ item.operatorId }}</div>
          <div class="button-group">
            <el-button size="small" type="primary" @click.stop="sendCommand(item.id, 'TAKEOFF')" :disabled="item.status === 'MAINTENANCE'">起飞</el-button>
            <el-button size="small" @click.stop="sendCommand(item.id, 'HOVER')" :disabled="item.status === 'MAINTENANCE'">悬停</el-button>
            <el-button size="small" @click.stop="sendCommand(item.id, 'ORBIT')" :disabled="item.status === 'MAINTENANCE'">环绕</el-button>
            <el-button size="small" type="warning" @click.stop="sendCommand(item.id, 'RETURN_HOME')" :disabled="item.status === 'MAINTENANCE'">返航</el-button>
            <el-button size="small" type="danger" @click.stop="sendCommand(item.id, 'LAND')" :disabled="item.status === 'MAINTENANCE'">降落</el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- ========== 遥测数据面板（选中无人机后显示） ========== -->
    <!-- 左侧：遥测数据表格（电量、高度、速度、坐标、飞行状态） -->
    <!-- 右侧：ECharts 折线图（电量/高度/速度随时间变化趋势） -->
    <el-card v-if="selectedDroneId" shadow="never" style="margin-top: 16px">
      <template #header>
        <div class="card-header">
          <span>遥测数据 - {{ selectedDroneName }}</span>
          <el-button size="small" @click="loadTelemetry">刷新</el-button>
        </div>
      </template>
      <el-row :gutter="16" v-if="telemetryList.length">
        <el-col :span="16">
          <el-table :data="telemetryList" border size="small" max-height="300">
            <el-table-column prop="id" label="ID" width="60" />
            <el-table-column prop="batteryLevel" label="电量%" width="70" />
            <el-table-column prop="altitude" label="高度(m)" width="80">
              <template #default="scope">{{ scope.row.altitude?.toFixed(1) }}</template>
            </el-table-column>
            <el-table-column prop="speed" label="速度(m/s)" width="90">
              <template #default="scope">{{ scope.row.speed?.toFixed(1) }}</template>
            </el-table-column>
            <el-table-column prop="longitude" label="经度" width="110">
              <template #default="scope">{{ scope.row.longitude?.toFixed(6) }}</template>
            </el-table-column>
            <el-table-column prop="latitude" label="纬度" width="110">
              <template #default="scope">{{ scope.row.latitude?.toFixed(6) }}</template>
            </el-table-column>
            <el-table-column prop="flightStatus" label="飞行状态" width="90">
              <template #default="scope">
                <el-tag :type="flightStatusType(scope.row.flightStatus)" size="small">{{ scope.row.flightStatus }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="collectedAt" label="采集时间" min-width="160" />
          </el-table>
        </el-col>
        <el-col :span="8">
          <div ref="telemetryChartRef" class="telemetry-chart"></div>
        </el-col>
      </el-row>
      <el-empty v-else description="暂无遥测数据" />
    </el-card>

    <!-- ========== 飞行任务日志（选中无人机后显示） ========== -->
    <!-- 展示该无人机执行过的所有飞行任务（任务ID、类型、状态、响应时间、起飞/完成时间） -->
    <el-card v-if="selectedDroneId" shadow="never" style="margin-top: 16px">
      <template #header>飞行任务日志 - {{ selectedDroneName }}</template>
      <el-table :data="missionList" border size="small" v-if="missionList.length">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="taskId" label="任务ID" width="80" />
        <el-table-column prop="missionType" label="任务类型" width="140" />
        <el-table-column prop="status" label="状态" width="110">
          <template #default="scope">
            <el-tag :type="missionStatusType(scope.row.status)" size="small">{{ scope.row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="responseSeconds" label="响应时间(s)" width="100" />
        <el-table-column prop="takeoffAt" label="起飞时间" min-width="160" />
        <el-table-column prop="finishedAt" label="完成时间" min-width="160" />
      </el-table>
      <el-empty v-else description="暂无飞行任务" />
    </el-card>
  </div>
</template>

<script setup>
/**
 * DroneConsoleView 脚本部分
 *
 * 实现无人机的状态监控、指令下发、遥测数据展示和飞行任务日志查看。
 * 选中无人机后自动加载其遥测数据和任务记录，并渲染 ECharts 折线图。
 */
import { nextTick, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import { fetchDronesApi, fetchDroneTelemetryApi, fetchDroneMissionsApi, sendDroneCommandApi } from '../../api/drone'

// ==================== 响应式数据 ====================
const drones = ref([])              // 所有无人机列表
const selectedDroneId = ref(null)   // 当前选中的无人机ID
const selectedDroneName = ref('')   // 当前选中的无人机名称
const telemetryList = ref([])       // 遥测数据列表
const missionList = ref([])         // 飞行任务列表
const telemetryChartRef = ref(null) // ECharts 图表容器 DOM 引用

/** 无人机状态 → Tag 颜色映射 */
const droneStatusType = (status) => {
  const map = { IDLE: 'success', FLYING: '', HOVERING: 'warning', ORBITING: 'warning', RETURNING: 'info', MAINTENANCE: 'danger', READY: 'success' }
  return map[status] || 'info'
}

const droneStatusLabel = (status) => {
  const map = { IDLE: '空闲', FLYING: '飞行中', HOVERING: '悬停', ORBITING: '环绕', RETURNING: '返航中', MAINTENANCE: '维护中', READY: '就绪' }
  return map[status] || status
}

const flightStatusType = (status) => {
  const map = { FLYING: '', HOVERING: 'warning', IDLE: 'success', ORBITING: 'warning' }
  return map[status] || 'info'
}

const missionStatusType = (status) => {
  const map = { ASSIGNED: 'info', IN_PROGRESS: '', COMPLETED: 'success' }
  return map[status] || 'info'
}

const batteryColor = (level) => {
  if (level > 60) return '#67C23A'
  if (level > 30) return '#E6A23C'
  return '#F56C6C'
}

/** 加载无人机列表 */
const loadData = async () => {
  drones.value = await fetchDronesApi()
}

/** 选中无人机 — 加载其遥测数据和飞行任务 */
const selectDrone = async (drone) => {
  selectedDroneId.value = drone.id
  selectedDroneName.value = drone.name
  await loadTelemetry()
  await loadMissions()
}

/** 加载遥测数据并渲染图表 */
const loadTelemetry = async () => {
  if (!selectedDroneId.value) return
  telemetryList.value = await fetchDroneTelemetryApi(selectedDroneId.value)
  await nextTick()
  renderTelemetryChart()
}

/** 加载飞行任务记录 */
const loadMissions = async () => {
  if (!selectedDroneId.value) return
  missionList.value = await fetchDroneMissionsApi(selectedDroneId.value)
}

/** 渲染遥测数据折线图（电量、高度、速度三条线） */
const renderTelemetryChart = () => {
  if (!telemetryChartRef.value || !telemetryList.value.length) return
  const chart = echarts.init(telemetryChartRef.value)
  const data = [...telemetryList.value].reverse()
  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: ['电量', '高度', '速度'], bottom: 0, textStyle: { fontSize: 11 } },
    grid: { left: 40, right: 10, top: 10, bottom: 40 },
    xAxis: { type: 'category', data: data.map((_, i) => `T${i + 1}`), axisLabel: { fontSize: 10 } },
    yAxis: { type: 'value' },
    series: [
      { name: '电量', type: 'line', data: data.map((t) => t.batteryLevel), smooth: true },
      { name: '高度', type: 'line', data: data.map((t) => t.altitude?.toFixed(1)), smooth: true },
      { name: '速度', type: 'line', data: data.map((t) => t.speed?.toFixed(1)), smooth: true },
    ],
  })
}

/**
 * 下发无人机控制指令
 * 指令发送后刷新无人机列表和遥测数据
 */
const sendCommand = async (droneId, command) => {
  await sendDroneCommandApi(droneId, command)
  ElMessage.success(`已下发指令：${command}`)
  await loadData()
  if (selectedDroneId.value === droneId) {
    await loadTelemetry()
    await loadMissions()
  }
}

onMounted(loadData)
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.info-item {
  line-height: 2;
  color: #606266;
  font-size: 13px;
}
.button-group {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 12px;
}
.active-drone {
  border-color: #409EFF;
  box-shadow: 0 0 8px rgba(64, 158, 255, 0.3);
}
.telemetry-chart {
  height: 280px;
}
</style>
