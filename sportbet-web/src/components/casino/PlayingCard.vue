<template>
  <div
    class="playing-card"
    :class="{
      'playing-card--red': card.red,
      'playing-card--black': !card.red,
      'playing-card--hidden': hidden,
      'playing-card--deal': dealing,
    }"
  >
    <template v-if="hidden">
      <span class="playing-card__back" />
    </template>
    <template v-else>
      <span class="playing-card__rank">{{ card.rank }}</span>
      <span class="playing-card__suit">{{ card.suit }}</span>
    </template>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import { formatCardCode } from '@/constants/blackjack'

const props = defineProps({
  code: {
    type: String,
    default: '',
  },
  hidden: {
    type: Boolean,
    default: false,
  },
  dealing: {
    type: Boolean,
    default: false,
  },
})

const card = computed(() => formatCardCode(props.code))
</script>

<style scoped lang="scss">
.playing-card {
  width: 72px;
  height: 100px;
  border-radius: 8px;
  background: #fff;
  border: 1px solid rgba(0, 0, 0, 0.12);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.25);
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 4px;
  font-weight: 700;
  user-select: none;
  transition: transform 0.35s ease, opacity 0.35s ease;

  &--deal {
    animation: deal-in 0.45s ease-out;
  }

  &--red {
    color: #c62828;
  }

  &--black {
    color: #1a1a1a;
  }

  &--hidden {
    background: linear-gradient(135deg, #1e3a5f, #0d2137);
    border-color: rgba(255, 255, 255, 0.15);
  }
}

.playing-card__rank {
  font-size: 22px;
  line-height: 1;
}

.playing-card__suit {
  font-size: 26px;
  line-height: 1;
}

.playing-card__back {
  width: 48px;
  height: 64px;
  border-radius: 4px;
  background: repeating-linear-gradient(
    45deg,
    rgba(255, 255, 255, 0.08),
    rgba(255, 255, 255, 0.08) 4px,
    transparent 4px,
    transparent 8px
  );
  border: 1px solid rgba(255, 255, 255, 0.2);
}

@keyframes deal-in {
  from {
    opacity: 0;
    transform: translateY(-24px) scale(0.85);
  }
  to {
    opacity: 1;
    transform: translateY(0) scale(1);
  }
}
</style>
