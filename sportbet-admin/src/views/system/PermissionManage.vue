<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">权限管理</h2>
      <p class="page-desc">菜单 / 按钮 / API 权限点配置</p>
    </div>
    <div class="page-card">
      <div class="toolbar">
        <h3>权限树</h3>
        <el-button v-permission="'system:permission:edit'" type="primary" @click="openDialog()">新增权限</el-button>
      </div>
      <el-tree :data="permTree" :props="{ label: 'permissionName', children: 'children' }" default-expand-all>
        <template #default="{ data }">
          <span class="perm-node">
            <span>{{ data.permissionName }} ({{ data.permissionCode }})</span>
            <el-tag size="small" style="margin-left:8px">{{ data.permissionType }}</el-tag>
            <el-button v-permission="'system:permission:edit'" link type="primary" @click.stop="openDialog(data)">编辑</el-button>
          </span>
        </template>
      </el-tree>
    </div>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑权限' : '新增权限'" width="600px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="权限编码"><el-input v-model="form.permissionCode" /></el-form-item>
        <el-form-item label="权限名称"><el-input v-model="form.permissionName" /></el-form-item>
        <el-form-item label="模块"><el-input v-model="form.module" /></el-form-item>
        <el-form-item label="类型">
          <el-select v-model="form.permissionType" style="width:100%">
            <el-option label="菜单" value="MENU" />
            <el-option label="按钮" value="BUTTON" />
            <el-option label="API" value="API" />
          </el-select>
        </el-form-item>
        <el-form-item label="路由"><el-input v-model="form.routePath" /></el-form-item>
        <el-form-item label="图标"><el-input v-model="form.icon" /></el-form-item>
        <el-form-item label="排序"><el-input-number v-model="form.sortOrder" :min="0" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getPermissionTree, savePermission } from '@/api/rbac'

const permTree = ref([])
const dialogVisible = ref(false)
const saving = ref(false)
const form = reactive({
  id: null, permissionCode: '', permissionName: '', module: '', permissionType: 'API',
  parentId: 0, routePath: '', icon: '', sortOrder: 0, status: 1,
})

async function loadData() {
  const res = await getPermissionTree()
  permTree.value = res.data?.data ?? res.data ?? []
}

function openDialog(row) {
  if (row) {
    Object.assign(form, row)
  } else {
    Object.assign(form, {
      id: null, permissionCode: '', permissionName: '', module: '', permissionType: 'API',
      parentId: 0, routePath: '', icon: '', sortOrder: 0, status: 1,
    })
  }
  dialogVisible.value = true
}

async function handleSave() {
  saving.value = true
  try {
    await savePermission({ ...form })
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadData()
  } finally {
    saving.value = false
  }
}

onMounted(loadData)
</script>

<style scoped>
.perm-node { display: flex; align-items: center; gap: 8px; }
</style>
