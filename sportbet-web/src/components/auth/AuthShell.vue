<template>
  <div class="auth-page">
    <div class="auth-card">
      <div class="auth-brand">
        <span class="auth-logo">SportBet</span>
        <p class="auth-tagline">{{ tagline }}</p>
      </div>
      <slot />
    </div>
  </div>
</template>

<script setup>
defineProps({
  tagline: {
    type: String,
    default: 'Sportsbook · Casino · Wallet',
  },
})
</script>

<style scoped lang="scss">
.auth-page {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 24px;
  background:
    radial-gradient(ellipse at 20% 0%, rgba(0, 231, 1, 0.08), transparent 50%),
    var(--bg-primary);
}

.auth-card {
  width: 100%;
  max-width: 420px;
  padding: 36px 32px 32px;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 4px);
  box-shadow: var(--box-shadow);
  backdrop-filter: blur(12px);
}

.auth-brand {
  margin-bottom: 28px;
  text-align: center;
}

.auth-logo {
  font-size: 28px;
  font-weight: 700;
  letter-spacing: 0.5px;
  color: var(--color-success);
}

.auth-tagline {
  margin: 8px 0 0;
  font-size: 13px;
  color: var(--text-secondary);
}
</style>
