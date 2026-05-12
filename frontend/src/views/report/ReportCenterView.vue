
<!--
  报告中心页面 ReportCenterView.vue
  
  【功能说明】
  事故报告的全生命周期管理：生成、编辑、提交审核、审批（通过/驳回）。
  - 生成报告：选择已完成的事故任务，系统自动生成标准化电子报告
  - 编辑报告：在线编辑报告标题、摘要和 Markdown 内容
  - 提交审核：将草稿报告提交给上级审批
  - 审批操作：审批人可通过或驳回报告，需填写审批意见
  - 报告详情：查看完整报告信息、审批流程时间线、关联证据
  
  【报告状态流转】
  DRAFT(草稿) → SUBMITTED(待审批) → APPROVED(已通过) / REJECTED(已驳回)
  
  【数据来源】
  - fetchTasksApi() → 任务列表（生成报告时选择）
  - fetchReportsApi() → GET /api/reports → 报告列表
  - fetchReportDetailApi() → GET /api/reports/{id} → 报告详情（含任务、证据、审批历史）
  - generateReportApi() → POST /api/reports/generate/{taskId} → 自动生成
  - updateReportApi() → PUT /api/reports/{id} → 编辑保存
  - submitReportApi() → POST /api/reports/{id}/submit → 提交审核
  - approveReportApi() → POST /api/reports/{id}/approve → 审批
  
  【路由路径】/reports（见 router/index.js）
-->
<template>
  <div>
    <!-- ========== 报告列表 + 生成按钮 ========== -->
    <el-card shadow="never">
      <template #header>
        <div class="toolbar">
          <span>报告管理</span>
          <div>
            <el-select v-model="selectedTaskId" placeholder="选择任务" style="width: 280px; margin-right: 12px">
              <el-option v-for="item in tasks" :key="item.id" :label="`${item.taskNo} - ${item.locationName}`" :value="item.id" />
            </el-select>
            <el-button type="primary" @click="generateReport">生成报告</el-button>
          </div>
        </div>
      </template>
      <el-table :data="reports" border size="small">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="reportNo" label="报告编号" min-width="160" />
        <el-table-column prop="title" label="标题" min-width="240" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="scope">
            <el-tag :type="reportStatusType(scope.row.status)" size="small">{{ reportStatusLabel(scope.row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="submittedAt" label="提交时间" width="170" />
        <el-table-column prop="approvedAt" label="审批时间" width="170" />
        <el-table-column label="操作" width="280">
          <template #default="scope">
            <el-button link type="primary" size="small" @click="viewDetail(scope.row)">详情</el-button>
            <el-button link type="info" size="small" @click="editReport(scope.row)" :disabled="scope.row.status !== 'DRAFT'">编辑</el-button>
            <el-button link type="success" size="small" @click="submitReport(scope.row)" :disabled="scope.row.status !== 'DRAFT'">提交</el-button>
            <el-button link type="warning" size="small" @click="approve(scope.row, 'APPROVED')" :disabled="scope.row.status !== 'SUBMITTED'">通过</el-button>
            <el-button link type="danger" size="small" @click="approve(scope.row, 'REJECTED')" :disabled="scope.row.status !== 'SUBMITTED'">驳回</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- ========== 编辑报告对话框（仅 DRAFT 状态可编辑） ========== -->
    <el-dialog v-model="editVisible" title="编辑报告" width="900px">
      <el-form :model="editForm" label-width="90px">
        <el-form-item label="报告标题">
          <el-input v-model="editForm.title" />
        </el-form-item>
        <el-form-item label="摘要">
          <el-input v-model="editForm.summary" type="textarea" :rows="3" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="editForm.contentMd" type="textarea" :rows="16" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" @click="saveReport">保存</el-button>
      </template>
    </el-dialog>

    <!-- ========== 报告详情对话框 ========== -->
    <!-- 包含：基本信息、审批流程时间线、关联证据列表、报告正文 -->
    <el-dialog v-model="detailVisible" title="报告详情" width="900px">
      <template v-if="detailData">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="报告编号">{{ detailData.report?.reportNo }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="reportStatusType(detailData.report?.status)" size="small">{{ reportStatusLabel(detailData.report?.status) }}</el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="标题" :span="2">{{ detailData.report?.title }}</el-descriptions-item>
          <el-descriptions-item label="摘要" :span="2">{{ detailData.report?.summary }}</el-descriptions-item>
          <el-descriptions-item label="关联任务">{{ detailData.task?.taskNo }}</el-descriptions-item>
          <el-descriptions-item label="事故地点">{{ detailData.task?.locationName }}</el-descriptions-item>
          <el-descriptions-item label="提交时间">{{ detailData.report?.submittedAt || '-' }}</el-descriptions-item>
          <el-descriptions-item label="审批时间">{{ detailData.report?.approvedAt || '-' }}</el-descriptions-item>
        </el-descriptions>

        <!-- 审批流程时间线 -->
        <el-card shadow="never" style="margin-top: 16px">
          <template #header>审批流程</template>
          <el-timeline>
            <el-timeline-item timestamp="报告创建" placement="top" type="primary">
              <p>报告已创建，编号：{{ detailData.report?.reportNo }}</p>
              <p class="timeline-time">{{ detailData.report?.createdAt }}</p>
            </el-timeline-item>
            <el-timeline-item v-if="detailData.report?.submittedAt" timestamp="提交审批" placement="top" type="warning">
              <p>报告已提交审批</p>
              <p class="timeline-time">{{ detailData.report?.submittedAt }}</p>
            </el-timeline-item>
            <el-timeline-item v-for="item in (detailData.approvals || [])" :key="item.id"
              :timestamp="item.action === 'APPROVED' ? '审批通过' : '审批驳回'" placement="top"
              :type="item.action === 'APPROVED' ? 'success' : 'danger'">
              <p>{{ item.action === 'APPROVED' ? '审批通过' : '审批驳回' }}</p>
              <p class="timeline-comment">{{ item.comment }}</p>
              <p class="timeline-time">{{ item.createdAt }}</p>
            </el-timeline-item>
          </el-timeline>
        </el-card>

        <!-- 关联证据 -->
        <el-card shadow="never" style="margin-top: 16px" v-if="detailData.evidences?.length">
          <template #header>关联证据（{{ detailData.evidences.length }} 份）</template>
          <el-table :data="detailData.evidences" border size="small">
            <el-table-column prop="fileName" label="文件名" min-width="200" show-overflow-tooltip />
            <el-table-column prop="fileType" label="类型" width="80">
              <template #default="scope">
                <el-tag size="small">{{ scope.row.fileType }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="takenAt" label="拍摄时间" width="170" />
          </el-table>
        </el-card>

        <!-- 报告内容 -->
        <el-card shadow="never" style="margin-top: 16px">
          <template #header>报告内容</template>
          <pre class="report-content">{{ detailData.report?.contentMd }}</pre>
        </el-card>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
/**
 * ReportCenterView 脚本部分
 * 实现报告的生成、编辑、提交和审批全流程。
 */
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { fetchTasksApi } from '../../api/task'
import { fetchReportsApi, fetchReportDetailApi, generateReportApi, updateReportApi, submitReportApi, approveReportApi } from '../../api/report'

// ==================== 响应式数据 ====================
const tasks = ref([])              // 任务列表（生成报告时选择）
const reports = ref([])            // 报告列表
const selectedTaskId = ref(null)   // 选中的任务ID（用于生成报告）
const editVisible = ref(false)     // 编辑对话框显示状态
const detailVisible = ref(false)   // 详情对话框显示状态
const currentReportId = ref(null)  // 当前编辑的报告ID
const detailData = ref(null)       // 报告详情数据（含 report, task, evidences, approvals）
const editForm = reactive({ title: '', summary: '', contentMd: '' })  // 编辑表单

/** 报告状态 → Tag 颜色映射 */
const reportStatusType = (status) => {
  const map = { DRAFT: 'info', SUBMITTED: 'warning', APPROVED: 'success', REJECTED: 'danger' }
  return map[status] || 'info'
}

const reportStatusLabel = (status) => {
  const map = { DRAFT: '草稿', SUBMITTED: '待审批', APPROVED: '已通过', REJECTED: '已驳回' }
  return map[status] || status
}

const loadData = async () => {
  tasks.value = await fetchTasksApi()
  reports.value = await fetchReportsApi()
  if (!selectedTaskId.value && tasks.value.length) {
    selectedTaskId.value = tasks.value[0].id
  }
}

/** 自动生成报告 — 根据选中的任务自动生成标准化报告 */
const generateReport = async () => {
  if (!selectedTaskId.value) {
    ElMessage.warning('请先选择任务')
    return
  }
  await generateReportApi(selectedTaskId.value)
  ElMessage.success('报告生成成功')
  await loadData()
}

const viewDetail = async (row) => {
  detailData.value = await fetchReportDetailApi(row.id)
  detailVisible.value = true
}

const editReport = (row) => {
  currentReportId.value = row.id
  editForm.title = row.title
  editForm.summary = row.summary
  editForm.contentMd = row.contentMd
  editVisible.value = true
}

const saveReport = async () => {
  await updateReportApi(currentReportId.value, { ...editForm })
  ElMessage.success('报告保存成功')
  editVisible.value = false
  await loadData()
}

const submitReport = async (row) => {
  await submitReportApi(row.id)
  ElMessage.success('报告已提交')
  await loadData()
}

/** 审批操作 — 弹出输入框填写审批意见，然后调用审批接口 */
const approve = async (row, action) => {
  const comment = await ElMessageBox.prompt(`请输入${action === 'APPROVED' ? '通过' : '驳回'}意见`, '审批操作', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
  }).then(({ value }) => value).catch(() => null)
  if (comment === null) return
  await approveReportApi(row.id, { action, comment })
  ElMessage.success('审批完成')
  await loadData()
}

onMounted(loadData)
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.timeline-time {
  color: #909399;
  font-size: 12px;
  margin-top: 4px;
}
.timeline-comment {
  color: #606266;
  font-size: 13px;
  background: #f5f7fa;
  padding: 6px 10px;
  border-radius: 6px;
  margin-top: 4px;
}
.report-content {
  white-space: pre-wrap;
  word-break: break-word;
  font-size: 13px;
  line-height: 1.8;
  color: #303133;
  margin: 0;
}
</style>
