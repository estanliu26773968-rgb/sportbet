import { onMounted, reactive, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import * as systemApi from '@/api/system'
import { useUserStore } from '@/stores/user'

export function useSystemConfig(configKey, { createForm, parseJson, buildJson }) {
  const userStore = useUserStore()
  const loading = ref(false)
  const submitting = ref(false)
  const detail = ref(null)
  const form = reactive(createForm())

  function applyFormFromDetail() {
    if (detail.value?.configJson) {
      Object.assign(form, parseJson(detail.value.configJson))
    } else {
      Object.assign(form, createForm())
    }
  }

  async function loadConfig() {
    loading.value = true
    try {
      const res = await systemApi.getSystemConfig(configKey)
      detail.value = res.data.data
      applyFormFromDetail()
    } finally {
      loading.value = false
    }
  }

  function resetForm() {
    applyFormFromDetail()
  }

  async function handleSave() {
    submitting.value = true
    try {
      const res = await systemApi.saveSystemConfig({
        configKey,
        description: detail.value?.description,
        configJson: JSON.stringify(buildJson(form)),
      })
      ElMessage.success(res.data.data?.message || '配置已保存')
      await loadConfig()
    } finally {
      submitting.value = false
    }
  }

  watch(
    () => configKey,
    () => loadConfig(),
  )

  onMounted(loadConfig)

  return {
    userStore,
    loading,
    submitting,
    detail,
    form,
    loadConfig,
    handleSave,
    resetForm,
  }
}
