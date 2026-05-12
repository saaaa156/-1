<!--
  证据中心页面 EvidenceCenterView.vue
  
  【功能说明】
  管理无人机采集的多媒体证据文件（照片、视频），支持上传、查询、预览、下载和删除。
  - 上传证据：选择关联任务，填写GPS坐标和拍摄时间，上传文件（支持图片/视频）
  - 证据列表：按任务筛选，展示文件名、类型、大小、拍摄时间、坐标
  - 在线预览：通过 EvidencePreviewDrawer 抽屉组件预览图片/视频
  - 元数据查看：展示 SHA-256 哈希、存储路径、扩展 JSON 元数据等
  - 文件下载：支持证据文件下载到本地
  - 文件删除：支持删除错误上传的证据（含二次确认）
  
  【数据来源】
  - fetchTasksApi() → 任务列表（用于关联选择）
  - fetchEvidencesApi() → GET /api/evidences → 证据列表
  - uploadEvidenceApi() → POST /api/evidences/upload → 上传证据
  - downloadEvidenceApi() → GET /api/evidences/{id}/download → 下载证据
  - deleteEvidenceApi() → DELETE /api/evidences/{id} → 删除证据
  
  【子组件】EvidencePreviewDrawer — 证据预览抽屉组件
  【路由路径】/evidences（见 router/index.js）
-->
<template>
  <div>
    <!-- ========== 上传证据区域 ========== -->
    <el-card shadow="never">
      <template #header>
        <div style="display: flex; align-items: center; gap: 8px">
          <el-icon><Upload /></el-icon>
          <span>上传证据</span>
        </div>
      </template>
      <el-form :model="uploadForm" label-width="80px">
        <el-row :gutter="16">
          <el-col :span="8">
            <el-form-item label="事故任务" required>
              <el-select v-model="uploadForm.taskId" placeholder="请选择关联任务" style="width: 100%" filterable>
                <el-option
                  v-for="item in tasks"
                  :key="item.id"
                  :label="`${item.taskNo} - ${item.locationName}`"
                  :value="item.id"
                />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="4">
            <el-form-item label="经度">
              <el-input v-model="uploadForm.longitude" placeholder="如 121.4726" />
            </el-form-item>
          </el-col>
          <el-col :span="4">
            <el-form-item label="纬度">
              <el-input v-model="uploadForm.latitude" placeholder="如 31.2317" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="拍摄时间">
              <el-date-picker
                v-model="uploadForm.takenAt"
                type="datetime"
                placeholder="选择拍摄时间（可选）"
                format="YYYY-MM-DD HH:mm:ss"
                value-format="YYYY-MM-DD HH:mm:ss"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="24">
            <el-form-item label="选择文件" required>
              <div style="display: flex; align-items: flex-start; gap: 12px; width: 100%">
                <el-upload
                  ref="uploadRef"
                  :auto-upload="false"
                  :show-file-list="true"
                  :on-change="handleFileChange"
                  :on-remove="handleFileRemove"
                  :file-list="fileList"
                  :limit="1"
                  :on-exceed="handleExceed"
                  accept="image/*,video/*"
                  drag
                  style="flex: 1"
                >
                  <div style="padding: 20px 0">
                    <el-icon style="font-size: 32px; color: #c0c4cc"><Upload /></el-icon>
                    <div style="margin-top: 8px; color: #909399; font-size: 13px">
                      将文件拖到此处，或<el-text type="primary">点击选择</el-text>
                    </div>
                    <div style="margin-top: 4px; color: #c0c4cc; font-size: 12px">
                      支持 jpg/png/gif/bmp/webp 图片和 mp4/avi/mov 视频，单文件最大 200MB
                    </div>
                  </div>
                </el-upload>
                <el-button
                  type="primary"
                  :loading="uploading"
                  :disabled="!selectedFile || !uploadForm.taskId"
                  @click="submitUpload"
                  style="height: 40px"
                >
                  {{ uploading ? '上传中...' : '上传到系统' }}
                </el-button>
              </div>
            </el-form-item>
          </el-col>
        </el-row>
        <!-- 上传进度条 -->
        <el-row v-if="uploading" :gutter="16">
          <el-col :span="24">
            <el-form-item label="上传进度">
              <el-progress :percentage="uploadProgress" :status="uploadProgress === 100 ? 'success' : ''" />
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-card>

    <!-- ========== 证据列表区域 ========== -->
    <el-card style="margin-top: 16px" shadow="never">
      <template #header>
        <div class="toolbar">
          <span>证据列表（共 {{ evidences.length }} 条）</span>
          <div style="display: flex; gap: 8px; align-items: center">
            <el-select
              v-model="filterTaskId"
              placeholder="按任务筛选"
              clearable
              filterable
              style="width: 280px"
              @change="loadEvidences"
            >
              <el-option
                v-for="item in tasks"
                :key="item.id"
                :label="`${item.taskNo} - ${item.locationName}`"
                :value="item.id"
              />
            </el-select>
            <el-button :icon="Refresh" @click="loadEvidences">刷新</el-button>
          </div>
        </div>
      </template>
      <el-table :data="evidences" border size="small" v-loading="listLoading">
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="taskId" label="任务ID" width="80" />
        <el-table-column prop="fileName" label="文件名" min-width="220" show-overflow-tooltip />
        <el-table-column prop="fileType" label="类型" width="80">
          <template #default="scope">
            <el-tag
              :type="scope.row.fileType === 'IMAGE' ? '' : scope.row.fileType === 'VIDEO' ? 'warning' : 'info'"
              size="small"
            >
              {{ scope.row.fileType === 'IMAGE' ? '图片' : scope.row.fileType === 'VIDEO' ? '视频' : '文件' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="fileSize" label="大小" width="90">
          <template #default="scope">{{ formatFileSize(scope.row.fileSize) }}</template>
        </el-table-column>
        <el-table-column prop="takenAt" label="拍摄时间" width="170" />
        <el-table-column label="坐标" width="180">
          <template #default="scope">
            <span v-if="scope.row.longitude">
              {{ scope.row.longitude?.toFixed(4) }}, {{ scope.row.latitude?.toFixed(4) }}
            </span>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="scope">
            <el-button type="primary" link size="small" @click="preview(scope.row)">预览</el-button>
            <el-button type="info" link size="small" @click="showMeta(scope.row)">元数据</el-button>
            <el-button type="success" link size="small" @click="handleDownload(scope.row)">下载</el-button>
            <el-popconfirm
              title="确定删除该证据文件吗？删除后不可恢复。"
              confirm-button-text="确定删除"
              cancel-button-text="取消"
              @confirm="handleDelete(scope.row)"
            >
              <template #reference>
                <el-button type="danger" link size="small">删除</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- ========== 预览抽屉 ========== -->
    <EvidencePreviewDrawer v-model="previewVisible" :file="currentFile" />

    <!-- ========== 元数据对话框 ========== -->
    <el-dialog v-model="metaVisible" title="证据元数据" width="600px">
      <template v-if="metaFile">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="文件名">{{ metaFile.fileName }}</el-descriptions-item>
          <el-descriptions-item label="文件类型">{{ metaFile.fileType }}</el-descriptions-item>
          <el-descriptions-item label="文件大小">{{ formatFileSize(metaFile.fileSize) }}</el-descriptions-item>
          <el-descriptions-item label="SHA256">
            <span style="font-size: 11px; word-break: break-all">{{ metaFile.sha256 || '-' }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="拍摄时间">{{ metaFile.takenAt }}</el-descriptions-item>
          <el-descriptions-item label="创建时间">{{ metaFile.createdAt }}</el-descriptions-item>
          <el-descriptions-item label="经度">{{ metaFile.longitude }}</el-descriptions-item>
          <el-descriptions-item label="纬度">{{ metaFile.latitude }}</el-descriptions-item>
          <el-descriptions-item label="存储路径" :span="2">{{ metaFile.storagePath }}</el-descriptions-item>
          <el-descriptions-item label="关联任务ID">{{ metaFile.taskId }}</el-descriptions-item>
          <el-descriptions-item label="关联飞行任务ID">{{ metaFile.missionId || '-' }}</el-descriptions-item>
        </el-descriptions>
        <el-card shadow="never" style="margin-top: 12px" v-if="metaFile.metadataJson">
          <template #header>扩展元数据 (JSON)</template>
          <pre class="meta-json">{{ formatJson(metaFile.metadataJson) }}</pre>
        </el-card>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
/**
 * EvidenceCenterView 脚本部分
 * 实现证据的上传、查询、预览、下载、删除和元数据查看功能。
 */
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { Upload, Refresh } from '@element-plus/icons-vue'
import EvidencePreviewDrawer from '../../components/EvidencePreviewDrawer.vue'
import { fetchTasksApi } from '../../api/task'
import { fetchEvidencesApi, uploadEvidenceApi, downloadEvidenceApi, deleteEvidenceApi } from '../../api/evidence'

// ==================== 响应式数据 ====================
const tasks = ref([])              // 任务列表（用于关联选择）
const evidences = ref([])          // 证据文件列表
const filterTaskId = ref(null)     // 按任务筛选的ID
const previewVisible = ref(false)  // 预览抽屉显示状态
const metaVisible = ref(false)     // 元数据对话框显示状态
const currentFile = ref(null)      // 当前预览的文件
const metaFile = ref(null)         // 当前查看元数据的文件
const selectedFile = ref(null)     // 待上传的文件对象
const fileList = ref([])           // el-upload 文件列表
const uploading = ref(false)       // 上传中状态
const uploadProgress = ref(0)      // 上传进度百分比
const listLoading = ref(false)     // 列表加载状态
const uploadRef = ref(null)        // el-upload 组件引用

// 上传表单（默认坐标为上海）
const uploadForm = reactive({
  taskId: null,
  longitude: '121.4726',
  latitude: '31.2317',
  takenAt: null,
})

/** 格式化文件大小（B → KB → MB） */
const formatFileSize = (bytes) => {
  if (!bytes) return '-'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1024 / 1024).toFixed(2) + ' MB'
}

/** 格式化 JSON 字符串（美化缩进） */
const formatJson = (jsonStr) => {
  try {
    return JSON.stringify(JSON.parse(jsonStr), null, 2)
  } catch {
    return jsonStr
  }
}

/** 加载任务列表 */
const loadTasks = async () => {
  try {
    tasks.value = await fetchTasksApi()
    if (!uploadForm.taskId && tasks.value.length) {
      uploadForm.taskId = tasks.value[0].id
    }
  } catch (e) {
    console.error('加载任务列表失败', e)
  }
}

/** 加载证据列表 */
const loadEvidences = async () => {
  listLoading.value = true
  try {
    evidences.value = await fetchEvidencesApi(filterTaskId.value || undefined)
  } catch (e) {
    console.error('加载证据列表失败', e)
  } finally {
    listLoading.value = false
  }
}

/** 文件选择变更回调 */
const handleFileChange = (file) => {
  // 校验文件类型
  const allowedTypes = [
    'image/jpeg', 'image/png', 'image/gif', 'image/bmp', 'image/webp',
    'video/mp4', 'video/avi', 'video/quicktime', 'video/x-ms-wmv', 'video/x-flv', 'video/x-matroska',
  ]
  if (file.raw && !allowedTypes.includes(file.raw.type)) {
    ElMessage.warning('不支持的文件类型，仅支持图片和视频文件')
    fileList.value = []
    selectedFile.value = null
    return
  }
  // 校验文件大小（200MB）
  if (file.raw && file.raw.size > 200 * 1024 * 1024) {
    ElMessage.warning('文件大小不能超过 200MB')
    fileList.value = []
    selectedFile.value = null
    return
  }
  selectedFile.value = file.raw
  fileList.value = [file]
}

/** 文件移除回调 */
const handleFileRemove = () => {
  selectedFile.value = null
  fileList.value = []
}

/** 文件超出限制回调 */
const handleExceed = () => {
  ElMessage.warning('只能上传一个文件，请先移除已选文件')
}

/** 提交上传 — 构建 FormData 发送到后端 */
const submitUpload = async () => {
  if (!uploadForm.taskId) {
    ElMessage.warning('请选择事故任务')
    return
  }
  if (!selectedFile.value) {
    ElMessage.warning('请选择上传文件')
    return
  }

  uploading.value = true
  uploadProgress.value = 0

  try {
    const formData = new FormData()
    formData.append('taskId', uploadForm.taskId)
    formData.append('file', selectedFile.value)

    if (uploadForm.longitude) {
      formData.append('longitude', uploadForm.longitude)
    }
    if (uploadForm.latitude) {
      formData.append('latitude', uploadForm.latitude)
    }
    if (uploadForm.takenAt) {
      formData.append('takenAt', uploadForm.takenAt)
    }

    await uploadEvidenceApi(formData, (progressEvent) => {
      if (progressEvent.total) {
        uploadProgress.value = Math.round((progressEvent.loaded * 100) / progressEvent.total)
      }
    })

    ElMessage.success('证据上传成功')

    // 重置上传表单
    selectedFile.value = null
    fileList.value = []
    uploadForm.takenAt = null
    uploadProgress.value = 0
    if (uploadRef.value) {
      uploadRef.value.clearFiles()
    }

    // 刷新证据列表
    await loadEvidences()
  } catch (e) {
    ElMessage.error('上传失败: ' + (e?.message || '未知错误'))
  } finally {
    uploading.value = false
  }
}

/** 预览证据 */
const preview = (row) => {
  currentFile.value = { ...row }
  previewVisible.value = true
}

/** 查看元数据 */
const showMeta = (row) => {
  metaFile.value = { ...row }
  metaVisible.value = true
}

/** 下载证据文件 */
const handleDownload = async (row) => {
  try {
    const response = await downloadEvidenceApi(row.id)
    // 创建 Blob URL 并触发下载
    const blob = new Blob([response])
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = row.fileName || 'evidence_file'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
    ElMessage.success('下载成功')
  } catch (e) {
    ElMessage.error('下载失败: ' + (e?.message || '未知错误'))
  }
}

/** 删除证据文件 */
const handleDelete = async (row) => {
  try {
    await deleteEvidenceApi(row.id)
    ElMessage.success('删除成功')
    await loadEvidences()
  } catch (e) {
    ElMessage.error('删除失败: ' + (e?.message || '未知错误'))
  }
}

onMounted(async () => {
  await loadTasks()
  await loadEvidences()
})
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.meta-json {
  background: #f5f7fa;
  padding: 12px;
  border-radius: 8px;
  font-size: 12px;
  line-height: 1.6;
  overflow-x: auto;
  margin: 0;
}
</style>
