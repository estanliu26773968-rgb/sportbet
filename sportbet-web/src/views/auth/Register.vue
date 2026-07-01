<template>
  <AuthShell tagline="创建您的 SportBet 账号">
    <h2 class="auth-title">注册</h2>

    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-position="top"
      size="large"
      @submit.prevent="handleSubmit"
    >
      <el-form-item label="用户名" prop="username">
        <el-input
          v-model="form.username"
          placeholder="4-20 位字母、数字或下划线"
          clearable
          autocomplete="username"
        />
      </el-form-item>

      <el-form-item label="密码" prop="password">
        <el-input
          v-model="form.password"
          type="password"
          placeholder="至少 8 位，含字母和数字"
          show-password
          autocomplete="new-password"
        />
      </el-form-item>

      <el-form-item label="确认密码" prop="confirmPassword">
        <el-input
          v-model="form.confirmPassword"
          type="password"
          placeholder="再次输入密码"
          show-password
          autocomplete="new-password"
          @keyup.enter="handleSubmit"
        />
      </el-form-item>

      <el-form-item label="手机号（选填）" prop="phone">
        <el-input
          v-model="form.phone"
          placeholder="11 位手机号"
          clearable
          autocomplete="tel"
        />
      </el-form-item>

      <el-form-item label="邀请码（选填）" prop="inviteCode">
        <el-input
          v-model="form.inviteCode"
          placeholder="如有邀请码请填写"
          clearable
        />
      </el-form-item>

      <el-button
        class="submit-btn"
        type="primary"
        :loading="loading"
        native-type="submit"
      >
        注册
      </el-button>
    </el-form>

    <p class="auth-footer">
      已有账号？
      <router-link class="auth-link" to="/login">去登录</router-link>
    </p>
  </AuthShell>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import AuthShell from '@/components/auth/AuthShell.vue'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const formRef = ref()
const loading = ref(false)

const form = reactive({
  username: '',
  password: '',
  confirmPassword: '',
  phone: '',
  inviteCode: '',
})

const USERNAME_PATTERN = /^[a-zA-Z0-9_]+$/

function validateConfirmPassword(_rule, value, callback) {
  if (!value) {
    callback(new Error('请再次输入密码'))
    return
  }
  if (value !== form.password) {
    callback(new Error('两次输入的密码不一致'))
    return
  }
  callback()
}

function validatePassword(_rule, value, callback) {
  if (!value) {
    callback(new Error('请输入密码'))
    return
  }
  if (value.length < 8) {
    callback(new Error('密码至少 8 位'))
    return
  }
  if (!/[A-Za-z]/.test(value) || !/\d/.test(value)) {
    callback(new Error('密码需包含字母和数字'))
    return
  }
  callback()
}

function validateUsername(_rule, value, callback) {
  if (!value) {
    callback(new Error('请输入用户名'))
    return
  }
  if (value.length < 4 || value.length > 20) {
    callback(new Error('用户名长度为 4-20 位'))
    return
  }
  if (!USERNAME_PATTERN.test(value)) {
    callback(new Error('用户名仅支持字母、数字和下划线'))
    return
  }
  callback()
}

function validatePhone(_rule, value, callback) {
  if (!value) {
    callback()
    return
  }
  if (!/^1\d{10}$/.test(value)) {
    callback(new Error('请输入有效的 11 位手机号'))
    return
  }
  callback()
}

const rules = {
  username: [{ validator: validateUsername, trigger: 'blur' }],
  password: [{ validator: validatePassword, trigger: 'blur' }],
  confirmPassword: [{ validator: validateConfirmPassword, trigger: 'blur' }],
  phone: [{ validator: validatePhone, trigger: 'blur' }],
}

async function handleSubmit() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) {
    return
  }

  loading.value = true
  try {
    const payload = {
      username: form.username.trim(),
      password: form.password,
    }
    if (form.phone.trim()) {
      payload.phone = form.phone.trim()
    }
    if (form.inviteCode.trim()) {
      payload.inviteCode = form.inviteCode.trim()
    }

    await userStore.register(payload)
    await userStore.login({
      account: payload.username,
      password: payload.password,
    })

    ElMessage.success('注册成功')
    router.replace('/')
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
