<!--
  UserManageView.vue — 用户管理页面（仅管理员可访问）
  =====================================================
  功能概述：
    1. 展示系统所有用户列表，支持按用户名/姓名实时搜索过滤
    2. 新增用户：填写用户名、密码、姓名、手机号、部门、角色
    3. 编辑用户：修改姓名、手机号、部门、角色（用户名不可修改）
    4. 禁用/启用用户：切换用户状态（status: 0=正常, 1=禁用）
    5. 重置密码：将用户密码重置为默认值 123456

  数据来源（均来自 /api/user 模块）：
    - fetchUsersApi()                    → 获取所有用户列表
    - createUserApi(data)                → 创建新用户
    - updateUserApi(id, data)            → 更新用户信息
    - toggleUserStatusApi(id)            → 切换用户启用/禁用状态
    - resetPasswordApi(id)               → 重置用户密码

  权限控制：
    - 路由层面：router/index.js 中配置 meta.roles: ['ADMIN']，仅管理员可进入
    - 后端层面：UserController 接口使用 @PreAuthorize("hasRole('ADMIN')") 注解保护

  角色体系（RBAC 模型）：
    - ADMIN          — 管理员：拥有所有权限，可管理用户
    - TRAFFIC_POLICE  — 交警：可创建任务、审批报告
    - DRONE_OPERATOR  — 无人机操作员：可操控无人机、执行飞行任务
-->
<template>
  <div>
    <el-card shadow="never">
      <!-- ========== 卡片头部：标题 + 搜索框 + 新增按钮 ========== -->
      <template #header>
        <div class="toolbar">
          <div class="toolbar-left">
            <span class="title">用户管理</span>
            <!-- 实时搜索：输入时触发 filterUsers（实际通过 computed 自动过滤） -->
            <el-input v-model="searchKey" placeholder="搜索用户名/姓名" clearable style="width: 220px; margin-left: 16px" @input="filterUsers" />
          </div>
          <el-button type="primary" @click="openCreateDialog">新增用户</el-button>
        </div>
      </template>

      <!-- ========== 用户列表表格 ========== -->
      <el-table :data="filteredUsers" border stripe>
        <el-table-column prop="id" label="ID" width="70" align="center" />
        <el-table-column prop="username" label="用户名" width="120" />
        <el-table-column prop="realName" label="姓名" width="120" />
        <el-table-column prop="phone" label="手机号" width="140" />
        <el-table-column prop="deptName" label="部门" min-width="160" />
        <!-- 角色列：一个用户可能有多个角色，用 Tag 标签展示 -->
        <el-table-column label="角色" width="180">
          <template #default="{ row }">
            <el-tag v-for="role in row.roles" :key="role" :type="roleTagType(role)" style="margin-right: 4px" size="small">
              {{ roleMap[role] || role }}
            </el-tag>
          </template>
        </el-table-column>
        <!-- 状态列：0=正常(绿色), 1=禁用(红色) -->
        <el-table-column label="状态" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.status === 0 ? 'success' : 'danger'" size="small">
              {{ row.status === 0 ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <!-- 操作列：编辑、禁用/启用、重置密码 -->
        <el-table-column label="操作" width="240" align="center" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="openEditDialog(row)">编辑</el-button>
            <!-- 根据当前状态显示不同按钮文字和颜色 -->
            <el-button text :type="row.status === 0 ? 'warning' : 'success'" size="small" @click="handleToggleStatus(row)">
              {{ row.status === 0 ? '禁用' : '启用' }}
            </el-button>
            <!-- 重置密码需要二次确认（使用 Popconfirm 气泡确认框） -->
            <el-popconfirm title="确认重置密码为 123456？" @confirm="handleResetPwd(row)">
              <template #reference>
                <el-button text type="danger" size="small">重置密码</el-button>
              </template>
            </el-popconfirm>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- ========== 新增/编辑用户弹窗（共用同一个 Dialog） ========== -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑用户' : '新增用户'" width="520px" @close="resetForm">
      <el-form :model="form" label-width="90px">
        <!-- 用户名：编辑模式下禁用（不允许修改） -->
        <el-form-item label="用户名">
          <el-input v-model="form.username" :disabled="isEdit" placeholder="请输入用户名" />
        </el-form-item>
        <!-- 密码：仅新增时显示，编辑时隐藏（通过重置密码功能修改） -->
        <el-form-item v-if="!isEdit" label="密码">
          <el-input v-model="form.password" placeholder="默认 123456" />
        </el-form-item>
        <el-form-item label="姓名">
          <el-input v-model="form.realName" placeholder="请输入姓名" />
        </el-form-item>
        <el-form-item label="手机号">
          <el-input v-model="form.phone" placeholder="请输入手机号" />
        </el-form-item>
        <el-form-item label="部门">
          <el-input v-model="form.deptName" placeholder="请输入部门" />
        </el-form-item>
        <!-- 角色选择：下拉框，对应后端 RBAC 角色编码 -->
        <el-form-item label="角色">
          <el-select v-model="form.roleCode" style="width: 100%">
            <el-option label="管理员" value="ADMIN" />
            <el-option label="交警" value="TRAFFIC_POLICE" />
            <el-option label="无人机操作员" value="DRONE_OPERATOR" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSave">{{ isEdit ? '更新' : '保存' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
/**
 * UserManageView.vue — 用户管理页面脚本
 *
 * 核心逻辑：
 * 1. 页面挂载时加载用户列表
 * 2. 搜索过滤通过 computed 实现，输入即过滤，无需手动触发
 * 3. 新增/编辑共用同一个 Dialog 和 form 对象，通过 isEdit 标志区分
 * 4. 所有操作完成后自动刷新列表（调用 loadData）
 */
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { createUserApi, fetchUsersApi, updateUserApi, toggleUserStatusApi, resetPasswordApi } from '../../api/user'

// ==================== 角色映射配置 ====================

/** 角色编码 → 中文名称映射，用于表格中显示友好名称 */
const roleMap = { ADMIN: '管理员', TRAFFIC_POLICE: '交警', DRONE_OPERATOR: '操作员' }

/**
 * 根据角色编码返回 Element Plus Tag 组件的类型（颜色）
 * ADMIN=红色(danger), TRAFFIC_POLICE=橙色(warning), 其他=绿色(success)
 */
const roleTagType = (role) => {
  if (role === 'ADMIN') return 'danger'
  if (role === 'TRAFFIC_POLICE') return 'warning'
  return 'success'
}

// ==================== 响应式数据 ====================

const users = ref([])              // 完整用户列表（从后端获取）
const searchKey = ref('')          // 搜索关键词
const dialogVisible = ref(false)   // 新增/编辑弹窗是否显示
const isEdit = ref(false)          // 当前弹窗模式：true=编辑, false=新增
const editingId = ref(null)        // 编辑模式下的用户ID

/** 表单数据对象（新增/编辑共用） */
const form = reactive({
  username: '',
  password: '123456',              // 默认密码
  realName: '',
  phone: '',
  deptName: '',
  roleCode: 'DRONE_OPERATOR'      // 默认角色：无人机操作员
})

// ==================== 计算属性：搜索过滤 ====================

/**
 * 根据搜索关键词过滤用户列表
 * 匹配规则：用户名或姓名包含关键词（不区分大小写）
 * 无关键词时返回完整列表
 */
const filteredUsers = computed(() => {
  if (!searchKey.value) return users.value
  const key = searchKey.value.toLowerCase()
  return users.value.filter(u =>
    (u.username || '').toLowerCase().includes(key) || (u.realName || '').toLowerCase().includes(key)
  )
})

// ==================== 数据加载 ====================

/** 从后端获取所有用户列表 */
const loadData = async () => {
  users.value = await fetchUsersApi()
}

// ==================== 表单操作 ====================

/** 重置表单到初始状态（关闭弹窗时自动调用） */
const resetForm = () => {
  form.username = ''; form.password = '123456'; form.realName = ''
  form.phone = ''; form.deptName = ''; form.roleCode = 'DRONE_OPERATOR'
  isEdit.value = false; editingId.value = null
}

/** 打开新增用户弹窗 */
const openCreateDialog = () => {
  resetForm()
  dialogVisible.value = true
}

/**
 * 打开编辑用户弹窗
 * @param {Object} row - 表格行数据，包含用户完整信息
 * 将行数据回填到表单中，设置编辑模式标志
 */
const openEditDialog = (row) => {
  isEdit.value = true
  editingId.value = row.id
  form.username = row.username
  form.realName = row.realName || ''
  form.phone = row.phone || ''
  form.deptName = row.deptName || ''
  form.roleCode = (row.roles && row.roles[0]) || 'DRONE_OPERATOR'  // 取第一个角色
  dialogVisible.value = true
}

// ==================== 业务操作 ====================

/**
 * 保存用户（新增或更新）
 * 编辑模式：调用 updateUserApi，只传可修改的字段
 * 新增模式：调用 createUserApi，传完整表单数据
 * 操作成功后关闭弹窗并刷新列表
 */
const handleSave = async () => {
  if (isEdit.value) {
    await updateUserApi(editingId.value, { realName: form.realName, phone: form.phone, deptName: form.deptName, roleCode: form.roleCode })
    ElMessage.success('用户更新成功')
  } else {
    await createUserApi({ ...form })
    ElMessage.success('用户创建成功')
  }
  dialogVisible.value = false
  await loadData()
}

/**
 * 切换用户启用/禁用状态
 * @param {Object} row - 表格行数据
 * 调用后端接口切换状态，成功后刷新列表
 */
const handleToggleStatus = async (row) => {
  await toggleUserStatusApi(row.id)
  ElMessage.success(row.status === 0 ? '已禁用' : '已启用')
  await loadData()
}

/**
 * 重置用户密码为默认值 123456
 * @param {Object} row - 表格行数据
 * 此操作需要 Popconfirm 二次确认后才会执行
 */
const handleResetPwd = async (row) => {
  await resetPasswordApi(row.id)
  ElMessage.success(`已重置 ${row.username} 的密码为 123456`)
}

// ==================== 生命周期 ====================

/** 页面挂载时加载用户列表 */
onMounted(loadData)
</script>

<style scoped>
/* 卡片头部工具栏：左右布局（标题+搜索 | 新增按钮） */
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
/* 工具栏左侧：标题和搜索框水平排列 */
.toolbar-left {
  display: flex;
  align-items: center;
}
/* 页面标题样式 */
.title {
  font-size: 16px;
  font-weight: 600;
}
</style>
