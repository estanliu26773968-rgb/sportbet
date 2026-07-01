<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">角色管理</h2>
      <p class="page-desc">配置系统角色与权限分配</p>
    </div>
    <div class="page-card">
      <div class="toolbar">
        <h3>角色列表</h3>
        <el-button v-permission="'system:role:edit'" type="primary" @click="openDialog()">新增角色</el-button>
      </div>
      <el-table v-loading="loading" :data="roles" stripe border>
        <el-table-column prop="roleCode" label="角色编码" width="160" />
        <el-table-column prop="roleName" label="角色名称" width="140" />
        <el-table-column prop="roleType" label="类型" width="100" />
        <el-table-column prop="statusLabel" label="状态" width="80" />
        <el-table-column prop="remark" label="备注" min-width="180" />
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <el-button v-permission="'system:role:edit'" link type="primary" @click="openDialog(row)">编辑</el-button>
            <el-button v-permission="'system:role:edit'" link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑角色' : '新增角色'" width="720px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="编码"><el-input v-model="form.roleCode" /></el-form-item>
        <el-form-item label="名称"><el-input v-model="form.roleName" /></el-form-item>
        <el-form-item label="状态"><el-switch v-model="form.status" :active-value="1" :inactive-value="0" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" /></el-form-item>
        <el-form-item label="权限">
          <el-tree
            ref="treeRef"
            :data="permTree"
            show-checkbox
            node-key="id"
            :props="{ label: 'permissionName', children: 'children' }"
            default-expand-all
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { nextTick, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteRole, getPermissionTree, listRoles, saveRole } from '@/api/rbac'

const loading = ref(false)
const saving = ref(false)
const roles = ref([])
const permTree = ref([])
const dialogVisible = ref(false)
const treeRef = ref()
const form = reactive({ id: null, roleCode: '', roleName: '', roleType: 'CUSTOM', status: 1, remark: '', permissionIds: [] })

async function loadData() {
  loading.value = true
  try {
    const [roleRes, permRes] = await Promise.all([listRoles(), getPermissionTree()])
    roles.value = roleRes.data?.data ?? roleRes.data ?? []
    permTree.value = permRes.data?.data ?? permRes.data ?? []
  } finally {
    loading.value = false
  }
}

function openDialog(row) {
  if (row) {
    Object.assign(form, { ...row, permissionIds: row.permissionIds || [] })
  } else {
    Object.assign(form, { id: null, roleCode: '', roleName: '', roleType: 'CUSTOM', status: 1, remark: '', permissionIds: [] })
  }
  dialogVisible.value = true
  nextTick(() => treeRef.value?.setCheckedKeys(form.permissionIds || []))
}

async function handleSave() {
  saving.value = true
  try {
    form.permissionIds = treeRef.value?.getCheckedKeys(false) || []
    await saveRole({ ...form })
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

async function handleDelete(row) {
  await ElMessageBox.confirm('确认删除该角色？', '提示', { type: 'warning' })
  await deleteRole(row.id)
  ElMessage.success('已删除')
  loadData()
}

onMounted(loadData)
</script>
