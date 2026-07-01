<template>
  <img
    v-if="resolvedSrc"
    :src="resolvedSrc"
    :alt="alt"
    v-bind="$attrs"
    @error="handleError"
  >
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { getDefaultStaticUrl, resolveImageUrl } from '@sportbet/shared'

const props = defineProps({
  src: {
    type: String,
    default: '',
  },
  fallback: {
    type: String,
    default: 'image',
  },
  alt: {
    type: String,
    default: '',
  },
})

const errored = ref(false)

const resolvedSrc = computed(() => {
  if (errored.value) {
    return getDefaultStaticUrl(props.fallback)
  }
  const resolved = resolveImageUrl(props.src)
  return resolved || getDefaultStaticUrl(props.fallback)
})

function handleError() {
  errored.value = true
}

watch(
  () => props.src,
  () => {
    errored.value = false
  },
)
</script>
