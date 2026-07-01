<template>

  <div class="quick-entry">

    <router-link

      v-for="item in entries"

      :key="item.path"

      class="entry-card"

      :to="item.path"

    >

      <span class="entry-icon">{{ item.icon }}</span>

      <span class="entry-label">{{ item.label }}</span>

      <span class="entry-desc">{{ item.desc }}</span>

    </router-link>

  </div>

</template>



<script setup>

const entries = [

  { label: '体育赛事', desc: '赛前盘 · 滚球', path: '/sports', icon: '⚽' },

  { label: '娱乐场', desc: '真人 · 老虎机', path: '/casino/slots', icon: '♠' },

  { label: '彩票', desc: '双色球 · 追号', path: '/lottery', icon: '🎱' },

  { label: '钱包', desc: '充值 · 提现', path: '/wallet', icon: '¥' },

]

</script>



<style scoped lang="scss">

.quick-entry {

  display: grid;

  grid-template-columns: repeat(4, 1fr);

  gap: 12px;

}



.entry-card {

  display: flex;

  flex-direction: column;

  align-items: flex-start;

  gap: 4px;

  padding: 16px;

  background: color-mix(in srgb, var(--bg-card) 88%, transparent);

  border: 1px solid rgba(255, 255, 255, 0.08);

  border-radius: var(--border-radius);

  text-decoration: none;

  transition: border-color 0.2s, background 0.2s, transform 0.15s;



  &:hover {

    background: var(--bg-hover);

    border-color: rgba(0, 231, 1, 0.25);

    transform: translateY(-2px);

  }

}



.entry-icon {

  font-size: 22px;

  line-height: 1;

}



.entry-label {

  font-size: 15px;

  font-weight: 600;

  color: var(--text-primary);

}



.entry-desc {

  font-size: 12px;

  color: var(--text-secondary);

}



@media (max-width: 900px) {

  .quick-entry {

    grid-template-columns: repeat(2, 1fr);

  }

}



@media (max-width: 480px) {

  .quick-entry {

    grid-template-columns: 1fr;

  }

}

</style>


