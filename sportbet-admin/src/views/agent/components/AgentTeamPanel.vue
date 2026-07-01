<template>
  <div>
    <el-form :model="query" inline class="search-form" @submit.prevent="handleSearch">
      <el-form-item label="用户ID">
        <el-input
          v-model="query.userId"
          placeholder="代理/会员用户ID"
          clearable
          style="width: 160px"
          @keyup.enter="handleSearch"
        />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="handleSearch">查询</el-button>
        <el-button @click="handleReset">重置</el-button>
      </el-form-item>
    </el-form>

    <el-alert
      type="info"
      :closable="false"
      show-icon
      title="展示 agent_info 代理层级与 agent_relation 下级会员绑定关系。"
      class="info-alert"
    />

    <div v-loading="loading" class="tree-wrap">
      <el-tree
        v-if="treeData.length"
        :data="treeData"
        :props="treeProps"
        default-expand-all
        node-key="nodeKey"
      >
        <template #default="{ data }">
          <div class="tree-node">
            <el-tag
              :type="data.nodeType === 'AGENT' ? 'success' : 'info'"
              size="small"
              class="node-tag"
            >
              {{ data.nodeType === 'AGENT' ? data.levelDesc : '会员' }}
            </el-tag>
            <span class="node-label">{{ data.label }}</span>
            <span v-if="data.teamCount != null" class="node-meta">团队 {{ data.teamCount }}</span>
            <span v-if="data.bindSource" class="node-meta">来源 {{ data.bindSource }}</span>
          </div>
        </template>
      </el-tree>
      <el-empty v-else-if="!loading" description="暂无团队数据" />
    </div>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import * as agentApi from '@/api/agent'

const loading = ref(false)
const treeData = ref([])
const query = reactive({ userId: '' })

const treeProps = {
  children: 'children',
  label: 'label',
}

function mapTreeNode(node) {
  const nodeKey = node.nodeType === 'AGENT'
    ? `agent-${node.agentId}`
    : `member-${node.userId}`
  const label = node.nodeType === 'AGENT'
    ? `${node.agentCode || '—'} · ${node.username || node.userId}`
    : `${node.username || node.userId}`
  return {
    ...node,
    nodeKey,
    label,
    children: (node.children || []).map(mapTreeNode),
  }
}

async function fetchTree() {
  loading.value = true
  try {
    const params = {}
    if (query.userId) {
      params.userId = Number(query.userId)
    }
    const res = await agentApi.getAgentTeamTree(params)
    treeData.value = (res.data.data ?? []).map(mapTreeNode)
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  fetchTree()
}

function handleReset() {
  query.userId = ''
  fetchTree()
}

onMounted(fetchTree)
</script>

<style scoped lang="scss">
.tree-wrap {
  min-height: 240px;
  padding: 12px 0;
}
.tree-node {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.node-tag {
  flex-shrink: 0;
}
.node-label {
  font-size: 14px;
}
.node-meta {
  color: var(--text-secondary);
  font-size: 12px;
}
</style>
