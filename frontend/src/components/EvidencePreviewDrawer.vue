<!--
  证据预览抽屉组件 EvidencePreviewDrawer.vue
  
  【功能说明】
  以抽屉形式展示证据文件的预览，支持图片和视频。
  - 图片：直接显示 <img> 标签
  - 视频：使用 <video> 标签带播放控件
  - 其他文件：提供下载链接
  
  【预览URL处理】
  - 本地上传的文件：previewUrl 以 /uploads/ 开头，通过 Vite 代理访问后端
  - 演示数据的文件：previewUrl 为完整 https:// URL，直接访问
-->
<template>
  <el-drawer v-model="visible" title="证据预览" size="50%">
    <div v-if="file">
      <!-- 文件基本信息 -->
      <el-descriptions :column="2" border size="small" style="margin-bottom: 16px">
        <el-descriptions-item label="文件名">{{ file.fileName }}</el-descriptions-item>
        <el-descriptions-item label="类型">
          <el-tag :type="file.fileType === 'IMAGE' ? '' : file.fileType === 'VIDEO' ? 'warning' : 'info'" size="small">
            {{ file.fileType === 'IMAGE' ? '图片' : file.fileType === 'VIDEO' ? '视频' : '文件' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="拍摄时间">{{ file.takenAt || '-' }}</el-descriptions-item>
        <el-descriptions-item label="文件大小">{{ formatFileSize(file.fileSize) }}</el-descriptions-item>
        <el-descriptions-item label="坐标" v-if="file.longitude">
          {{ file.longitude?.toFixed(4) }}, {{ file.latitude?.toFixed(4) }}
        </el-descriptions-item>
      </el-descriptions>

      <!-- 图片预览 -->
      <div v-if="file.fileType === 'IMAGE'" class="preview-container">
        <img
          :src="resolveUrl(file.previewUrl)"
          class="preview-media"
          @error="handleImgError"
          @load="imgLoaded = true"
        />
        <div v-if="!imgLoaded" class="preview-placeholder">
          <el-icon style="font-size: 48px; color: #c0c4cc"><Picture /></el-icon>
          <div style="margin-top: 8px; color: #909399">图片加载中...</div>
        </div>
      </div>

      <!-- 视频预览 -->
      <div v-else-if="file.fileType === 'VIDEO'" class="preview-container">
        <video
          :src="resolveUrl(file.previewUrl)"
          class="preview-media"
          controls
          preload="metadata"
        />
      </div>

      <!-- 其他文件类型 -->
      <div v-else class="preview-placeholder" style="height: 200px">
        <el-icon style="font-size: 48px; color: #c0c4cc"><Document /></el-icon>
        <div style="margin-top: 8px; color: #909399">该文件类型不支持在线预览</div>
      </div>

      <!-- 操作按钮 -->
      <div style="margin-top: 16px; text-align: center">
        <el-button type="primary" @click="handleDownload">
          <el-icon style="margin-right: 4px"><Download /></el-icon>
          下载原文件
        </el-button>
      </div>
    </div>
  </el-drawer>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Picture, Document, Download } from '@element-plus/icons-vue'
import { downloadEvidenceApi } from '../api/evidence'

const props = defineProps({
  modelValue: Boolean,
  file: Object,
})
const emit = defineEmits(['update:modelValue'])

const visible = computed({
  get: () => props.modelValue,
  set: (val) => emit('update:modelValue', val),
})

const imgLoaded = ref(false)

// 切换文件时重置图片加载状态
watch(() => props.file, () => {
  imgLoaded.value = false
})

/** 格式化文件大小 */
const formatFileSize = (bytes) => {
  if (!bytes) return '-'
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1024 / 1024).toFixed(2) + ' MB'
}

/**
 * 解析预览URL
 * - 以 http 开头的外部URL直接使用
 * - 以 /uploads/ 开头的本地文件通过 Vite 代理访问后端
 */
const resolveUrl = (url) => {
  if (!url) return ''
  if (url.startsWith('http://') || url.startsWith('https://')) {
    return url
  }
  // 本地文件路径，开发环境通过 Vite 代理转发到后端
  return url
}

/** 图片加载失败处理 */
const handleImgError = () => {
  imgLoaded.value = false
}

/** 下载文件 */
const handleDownload = async () => {
  if (!props.file?.id) return
  try {
    const response = await downloadEvidenceApi(props.file.id)
    const blob = new Blob([response])
    const url = window.URL.createObjectURL(blob)
    const link = document.createElement('a')
    link.href = url
    link.download = props.file.fileName || 'evidence_file'
    document.body.appendChild(link)
    link.click()
    document.body.removeChild(link)
    window.URL.revokeObjectURL(url)
    ElMessage.success('下载成功')
  } catch (e) {
    ElMessage.error('下载失败')
  }
}
</script>

<style scoped>
.preview-container {
  position: relative;
  min-height: 200px;
}
.preview-media {
  width: 100%;
  border-radius: 12px;
  background: #000;
}
.preview-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 200px;
  background: #f5f7fa;
  border-radius: 12px;
}
</style>
