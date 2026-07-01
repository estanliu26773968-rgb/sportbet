<template>
  <div>
    <div class="page-header">
      <h2 class="page-title">用户角色管理</h2>
      <p class="page-desc">为后台用户分配角色</p>
    </div>
    <div class="page-card">
      <el-form :inline="true">
        <el-form-item label="用户ID">
          <el-input v-model="userId" placeholder="输入用户ID" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadUserRoles">查询</el-button>
        </el-form-item>
      </el-form>

      <template v-if="userRole">
        <p>用户：{{ userRole.username }} (ID: {{ userRole.userId }})</p>
        <p>主角色：{{ userRole.primaryRoleCode || '—' }}</p>
        <el-form label-width="90px" style="max-width:480px;margin-top:16px">
          <el-form-item label="分配角色">
            <el-select v-model="selectedRoleIds" multiple style="width:100%">
              <el-option v-for="r in allRoles" :key="r.id" :label="`${r.roleName} (${r.roleCode})`" :value="r.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="主角色">
            <el-select v-model="primaryRoleId" style="width:100%">
              <el-option v-for="id in selectedRoleIds" :key="id" :label="roleLabel(id)" :value="id" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button v-permission="'system:user:edit'" type="primary" :loading="saving" @click="handleAssign">保存分配</el-button>
          </el-form-item>
        </el-form>
      </template>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { assignUserRoles, getUserRoles, listRoles } from '@/api/rbac'

const userId = ref('')
const userRole = ref(null)
const allRoles = ref([])
const selectedRoleIds = ref([])
const primaryRoleId = ref(null)
const saving = ref(false)

function roleLabel(id) {
  const r = allRoles.value.find(x => x.id === id)
  return r ? `${r.roleName} (${r.roleCode})` : id
}

async function loadUserRoles() {
  if (!userId.value) return
  const res = await getUserRoles(Number(userId.value))
  userRole.value = res.data?.data ?? res.data
  selectedRoleIds.value = (userRole.value?.roles || []).map(r => r.id)
  primaryRoleId.value = allRoles.value.find(r => r.roleCode === userRole.value?.primaryRoleCode)?.id || selectedRoleIds.value[0]
}

async function handleAssign() {
  saving.value = true
  try {
    await assignUserRoles({
      userId: Number(userId.value),
      roleIds: selectedRoleIds.value,
      primaryRoleId: primaryRoleId.value,
    })
    ElMessage.success('角色分配成功')
    loadUserRoles()
  } finally {
    saving.value = false
  }
}

onMounted(async () => {
  const res = await listRoles()
  allRoles.value = res.data?.data ?? res.data ?? []
})
</script>
