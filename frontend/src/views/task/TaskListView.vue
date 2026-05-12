
<!--
  事故任务列表页面 TaskListView.vue
  
  【功能说明】
  事故任务的全生命周期管理页面，是系统的核心业务入口。
  - 任务列表：展示所有事故任务，支持按编号/地点/车牌搜索，按状态/类型筛选
  - 创建任务：填写事故信息（时间、车牌、类型、地点、坐标、描述），支持地图选点
  - 自动调度：系统自动分配距离最近的空闲无人机
  - 手动指派：操作员从无人机列表中选择特定无人机
  - 任务详情：查看任务的完整信息
  
  【任务状态流转】
  NEW(待处理) → DISPATCHED(已调度) → IN_PROGRESS(进行中) → COMPLETED(已完成)
  
  【数据来源】
  - fetchTasksApi() → GET /api/tasks → 任务列表
  - fetchDronesApi() → GET /api/drones → 无人机列表（手动指派时使用）
  - createTaskApi() → POST /api/tasks → 创建任务
  - dispatchAutoApi() → POST /api/tasks/{id}/dispatch-auto → 自动调度
  - assignTaskApi() → POST /api/tasks/{id}/assign/{droneId} → 手动指派
  
  【子组件】MapPicker — 地图坐标选择器（基于高德地图）
  【路由路径】/tasks（见 router/index.js）
-->
<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <!-- 工具栏：标题 + 搜索/筛选/新建按钮 -->
        <div class="toolbar">
          <span>事故任务列表</span>
          <div class="toolbar-right">
            <el-input v-model="searchText" placeholder="搜索任务编号/地点/车牌" clearable style="width: 240px; margin-right: 12px" @input="filterTasks" />
            <el-select v-model="filterStatus" placeholder="状态筛选" clearable style="width: 140px; margin-right: 12px" @change="filterTasks">
              <el-option label="待处理" value="NEW" />
              <el-option label="已调度" value="DISPATCHED" />
              <el-option label="进行中" value="IN_PROGRESS" />
              <el-option label="已完成" value="COMPLETED" />
            </el-select>
            <el-select v-model="filterType" placeholder="类型筛选" clearable style="width: 120px; margin-right: 12px" @change="filterTasks">
              <el-option label="追尾" value="追尾" />
              <el-option label="刮擦" value="刮擦" />
              <el-option label="侧翻" value="侧翻" />
              <el-option label="多车事故" value="多车事故" />
            </el-select>
            <el-button type="primary" @click="openCreate">新建任务</el-button>
          </div>
        </div>
      </template>

      <el-table :data="filteredTasks" border stripe>
        <el-table-column prop="taskNo" label="任务编号" min-width="150" />
        <el-table-column prop="accidentType" label="事故类型" width="100">
          <template #default="scope">
            <el-tag :type="typeTagColor(scope.row.accidentType)" size="small">{{ scope.row.accidentType }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="licensePlate" label="车牌" width="110" />
        <el-table-column prop="locationName" label="事故地点" min-width="200" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag :type="statusTagType(scope.row.status)" size="small">{{ statusLabel(scope.row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="dispatchMode" label="调度方式" width="90">
          <template #default="scope">
            <span>{{ scope.row.dispatchMode === 'AUTO' ? '自动' : scope.row.dispatchMode === 'MANUAL' ? '手动' : '待定' }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="accidentTime" label="事故时间" width="170" />
        <el-table-column label="操作" width="300" fixed="right">
          <template #default="scope">
            <el-button size="small" link type="primary" @click="showDetail(scope.row)">详情</el-button>
            <el-button size="small" link type="success" @click="dispatchAuto(scope.row)" :disabled="scope.row.status !== 'NEW'">自动调度</el-button>
            <el-button size="small" link type="warning" @click="openAssign(scope.row)" :disabled="scope.row.status !== 'NEW'">手动指派</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- ========== 创建任务对话框 ========== -->
    <!-- 交警在此填写事故基本信息，支持地图选点标注事故位置 -->
    <el-dialog v-model="createVisible" title="创建事故任务" width="760px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="事故时间">
          <el-date-picker v-model="form.accidentTime" type="datetime" style="width: 100%" />
        </el-form-item>
        <el-form-item label="车牌号码">
          <el-input v-model="form.licensePlate" />
        </el-form-item>
        <el-form-item label="事故类型">
          <el-select v-model="form.accidentType" style="width: 100%">
            <el-option label="追尾" value="追尾" />
            <el-option label="刮擦" value="刮擦" />
            <el-option label="侧翻" value="侧翻" />
            <el-option label="多车事故" value="多车事故" />
          </el-select>
        </el-form-item>
        <el-form-item label="事故地点">
          <el-input v-model="form.locationName" />
        </el-form-item>
        <el-form-item label="地图坐标">
          <MapPicker v-model="form.location" />
        </el-form-item>
        <el-form-item label="情况描述">
          <el-input v-model="form.description" type="textarea" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" @click="handleCreate">提交</el-button>
      </template>
    </el-dialog>

    <!-- ========== 手动指派对话框 ========== -->
    <!-- 操作员从空闲无人机列表中选择一架执行任务 -->
    <el-dialog v-model="assignVisible" title="手动指派无人机" width="420px">
      <el-form label-width="100px">
        <el-form-item label="任务编号">
          <span>{{ currentTask?.taskNo }}</span>
        </el-form-item>
        <el-form-item label="选择无人机">
          <el-select v-model="selectedDroneId" style="width: 100%">
            <el-option v-for="item in drones" :key="item.id" :label="`${item.name}（${item.status}，电量${item.batteryLevel}%）`" :value="item.id" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="assignVisible = false">取消</el-button>
        <el-button type="primary" @click="handleAssign">确认指派</el-button>
      </template>
    </el-dialog>

    <!-- ========== 任务详情对话框 ========== -->
    <!-- 以描述列表形式展示任务的完整信息 -->
    <el-dialog v-model="detailVisible" title="任务详情" width="700px">
      <template v-if="detailTask">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="任务编号">{{ detailTask.taskNo }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="statusTagType(detailTask.status)" size="small">{{ statusLabel(detailTask.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="事故类型">
            <el-tag :type="typeTagColor(detailTask.accidentType)" size="small">{{ detailTask.accidentType }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="车牌号码">{{ detailTask.licensePlate }}</el-descriptions-item>
          <el-descriptions-item label="事故时间">{{ detailTask.accidentTime }}</el-descriptions-item>
          <el-descriptions-item label="调度方式">{{ detailTask.dispatchMode === 'AUTO' ? '自动调度' : detailTask.dispatchMode === 'MANUAL' ? '手动指派' : '待定' }}</el-descriptions-item>
          <el-descriptions-item label="事故地点" :span="2">{{ detailTask.locationName }}</el-descriptions-item>
          <el-descriptions-item label="坐标" :span="2">{{ detailTask.longitude }}, {{ detailTask.latitude }}</el-descriptions-item>
          <el-descriptions-item label="情况描述" :span="2">{{ detailTask.description || '暂无描述' }}</el-descriptions-item>
          <el-descriptions-item label="指派无人机">{{ detailTask.assignedDroneId || '未指派' }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ detailTask.createdAt }}</el-descriptions-item>
        </el-descriptions>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
/**
 * TaskListView 脚本部分
 *
 * 实现任务的 CRUD 操作和无人机调度功能。
 * 使用 computed 实现前端搜索和筛选（无需请求后端）。
 */
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import MapPicker from '../../components/MapPicker.vue'          // 地图坐标选择器组件
import { fetchTasksApi, createTaskApi, dispatchAutoApi, assignTaskApi } from '../../api/task'
import { fetchDronesApi } from '../../api/drone'

// ==================== 响应式数据 ====================
const tasks = ref([])              // 全部任务列表（从后端获取）
const drones = ref([])             // 全部无人机列表（手动指派时使用）
const createVisible = ref(false)   // 创建任务对话框显示状态
const assignVisible = ref(false)   // 手动指派对话框显示状态
const detailVisible = ref(false)   // 任务详情对话框显示状态
const currentTask = ref(null)      // 当前操作的任务（手动指派时使用）
const detailTask = ref(null)       // 当前查看详情的任务
const selectedDroneId = ref(null)  // 手动指派时选中的无人机ID
const searchText = ref('')         // 搜索关键词
const filterStatus = ref('')       // 状态筛选值
const filterType = ref('')         // 类型筛选值

// 创建任务表单数据（默认坐标为上海）
const form = reactive({
  accidentTime: new Date(),
  licensePlate: '',
  accidentType: '追尾',
  locationName: '',
  location: { longitude: 121.4726, latitude: 31.2317 },
  description: '',
})

/**
 * 前端筛选 — 使用 computed 实现实时搜索和筛选
 * 同时匹配搜索关键词（任务编号/地点/车牌）、状态和类型三个条件
 */
const filteredTasks = computed(() => {
  return tasks.value.filter((task) => {
    const matchSearch = !searchText.value ||
      task.taskNo?.includes(searchText.value) ||
      task.locationName?.includes(searchText.value) ||
      task.licensePlate?.includes(searchText.value)
    const matchStatus = !filterStatus.value || task.status === filterStatus.value
    const matchType = !filterType.value || task.accidentType === filterType.value
    return matchSearch && matchStatus && matchType
  })
})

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

/** 格式化日期时间为 ISO 格式字符串（后端要求的格式） */
const formatDateTime = (date) => {
  const d = new Date(date)
  const pad = (v) => `${v}`.padStart(2, '0')
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}`
}

/** 加载数据 — 同时获取任务列表和无人机列表 */
const loadData = async () => {
  tasks.value = await fetchTasksApi()
  drones.value = await fetchDronesApi()
}

/** 筛选触发（实际由 computed 自动处理，此函数为占位） */
const filterTasks = () => { /* computed handles it */ }

/** 打开创建任务对话框 */
const openCreate = () => { createVisible.value = true }

/**
 * 提交创建任务 — 将表单数据发送到后端
 * 创建成功后关闭对话框并刷新列表
 */
const handleCreate = async () => {
  await createTaskApi({
    accidentTime: formatDateTime(form.accidentTime),
    licensePlate: form.licensePlate,
    accidentType: form.accidentType,
    locationName: form.locationName,
    longitude: form.location.longitude,
    latitude: form.location.latitude,
    description: form.description,
  })
  ElMessage.success('事故任务创建成功')
  createVisible.value = false
  await loadData()  // 刷新列表
}

/**
 * 自动调度 — 系统自动分配距离最近的空闲无人机
 * 仅 NEW 状态的任务可操作（按钮通过 :disabled 控制）
 */
const dispatchAuto = async (row) => {
  await dispatchAutoApi(row.id)
  ElMessage.success('自动调度成功')
  await loadData()
}

/** 打开手动指派对话框 — 记录当前任务，清空选择 */
const openAssign = (row) => {
  currentTask.value = row
  selectedDroneId.value = null
  assignVisible.value = true
}

/** 确认手动指派 — 将选中的无人机分配给当前任务 */
const handleAssign = async () => {
  if (!selectedDroneId.value) {
    ElMessage.warning('请选择无人机')
    return
  }
  await assignTaskApi(currentTask.value.id, selectedDroneId.value)
  ElMessage.success('手动指派成功')
  assignVisible.value = false
  await loadData()
}

/** 查看任务详情 */
const showDetail = (row) => {
  detailTask.value = row
  detailVisible.value = true
}

// 页面挂载时加载数据
onMounted(loadData)
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}
.toolbar-right {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 4px;
}
</style>
