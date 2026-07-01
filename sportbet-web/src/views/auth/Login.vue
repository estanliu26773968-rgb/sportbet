<template>
  <AuthShell tagline="欢迎回来">
    <h2 class="auth-title">登录</h2>

    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-position="top"
      size="large"
      @submit.prevent="handleSubmit"
    >
      <el-form-item label="账号" prop="account">
        <el-input
          v-model="form.account"
          placeholder="用户名 / 手机号 / 邮箱"
          clearable
          autocomplete="username"
        />
      </el-form-item>

      <el-form-item label="密码" prop="password">
        <el-input
          v-model="form.password"
          type="password"
          placeholder="请输入密码"
          show-password
          autocomplete="current-password"
          @keyup.enter="handleSubmit"
        />
      </el-form-item>

      <el-button
        class="submit-btn"
        type="primary"
        :loading="loading"
        native-type="submit"
      >
        登录
      </el-button>
    </el-form>

    <p class="auth-footer">
      还没有账号？
      <router-link class="auth-link" to="/register">立即注册</router-link>
    </p>
  </AuthShell>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import AuthShell from '@/components/auth/AuthShell.vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

const formRef = ref()
const loading = ref(false)

const form = reactive({
  account: '',
  password: '',
})

const rules = {
  account: [
    { required: true, message: '请输入账号', trigger: 'blur' },
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
  ],
}

onMounted(() => {
  const preset = route.query.account
  if (typeof preset === 'string' && preset) {
    form.account = preset
  }
})

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }

  loading.value = true
  try {
    await userStore.login({
      account: form.account.trim(),
      password: form.password,
    })
    ElMessage.success('登录成功')
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : '/'
    router.replace(redirect || '/')
  } catch {
    // request.js 已统一提示
  } finally {
    loading.value = false
  }
}
</script>

<style scoped lang="scss">
.auth-title {
  margin: 0 0 24px;
  font-size: 22px;
  font-weight: 600;
  color: var(--text-primary);
}

.submit-btn {
  width: 100%;
  margin-top: 8px;
  --el-button-bg-color: var(--color-success);
  --el-button-border-color: var(--color-success);
  --el-button-hover-bg-color: #1fff20;
  --el-button-hover-border-color: #1fff20;
  --el-button-active-bg-color: #00c801;
  --el-button-active-border-color: #00c801;
}

.auth-footer {
  margin: 24px 0 0;
  text-align: center;
  font-size: 14px;
  color: var(--text-secondary);
}

.auth-link {
  color: var(--color-success);
  text-decoration: none;

  &:hover {
    text-decoration: underline;
  }
}

:deep(.el-form-item__label) {
  color: var(--text-secondary);
  font-weight: 500;
}
</style>
