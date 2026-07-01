<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">数据权限配置</h2>
      <p class="page-desc">配置角色数据隔离范围（全部/本人/代理线/VIP层级）</p>
    </div>
    <div class="page-card">
      <el-form :inline="true">
        <el-form-item label="角色">
          <el-select v-model="roleId" @change="loadScopes">
            <el-option v-for="r in roles" :key="r.id" :label="r.roleName" :value="r.id" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button v-permission="'system:datascope:edit'" type="primary" @click="openDialog()">新增配置</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="scopes" stripe border>
        <el-table-column prop="roleName" label="角色" width="120" />
        <el-table-column prop="resourceType" label="资源类型" width="100" />
        <el-table-column prop="scopeTypeLabel" label="范围类型" width="120" />
        <el-table-column prop="scopeValue" label="范围值" min-width="200" show-overflow-tooltip />
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button v-permission="'system:datascope:edit'" link type="primary" @click="openDialog(row)">编辑</el-button>
          </template>
        </el-table-column>
      </el-table>
    </div>

    <el-dialog v-model="dialogVisible" title="数据权限" width="560px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="资源类型">
          <el-select v-model="form.resourceType" style="width:100%">
            <el-option label="全部" value="ALL" />
            <el-option label="用户" value="USER" />
            <el-option label="代理" value="AGENT" />
            <el-option label="财务" value="FINANCE" />
            <el-option label="VIP" value="VIP" />
            <el-option label="风控" value="RISK" />
          </el-select>
        </el-form-item>
        <el-form-item label="范围类型">
          <el-select v-model="form.scopeType" style="width:100%">
            <el-option label="全部数据" value="ALL" />
            <el-option label="本人数据" value="SELF" />
            <el-option label="本部门" value="DEPT" />
            <el-option label="代理线" value="AGENT_LINE" />
            <el-option label="VIP层级" value="VIP_LEVEL" />
            <el-option label="自定义" value="CUSTOM" />
          </el-select>
        </el-form-item>
        <el-form-item label="范围值">
          <el-input v-model="form.scopeValue" type="textarea" placeholder='JSON，如 ["VIP0","VIP1"] 或 [10001,10002]' />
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
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { listDataScopes, listRoles, saveDataScope } from '@/api/rbac'

const roles = ref([])
const scopes = ref([])
const roleId = ref(null)
const dialogVisible = ref(false)
const saving = ref(false)
const form = reactive({ id: null, roleId: null, resourceType: 'ALL', scopeType: 'ALL', scopeValue: '', status: 1 })

async function loadRoles() {
  const res = await listRoles()
  roles.value = res.data?.data ?? res.data ?? []
  if (roles.value.length && !roleId.value) {
    roleId.value = roles.value[0].id
    loadScopes()
  }
}

async function loadScopes() {
  if (!roleId.value) return
  const res = await listDataScopes(roleId.value)
  scopes.value = res.data?.data ?? res.data ?? []
}

function openDialog(row) {
  if (row) {
    Object.assign(form, row)
  } else {
    Object.assign(form, { id: null, roleId: roleId.value, resourceType: 'USER', scopeType: 'ALL', scopeValue: '', status: 1 })
  }
  dialogVisible.value = true
}

async function handleSave() {
  saving.value = true
  try {
    form.roleId = roleId.value
    await saveDataScope({ ...form })
    ElMessage.success('保存成功')
    dialogVisible.value = false
    loadScopes()
  } finally {
    saving.value = false
  }
}

onMounted(loadRoles)
</script>
