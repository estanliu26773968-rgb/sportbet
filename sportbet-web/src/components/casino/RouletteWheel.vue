<template>
  <div class="roulette-wheel" :class="{ 'roulette-wheel--spinning': spinning }">
    <div class="roulette-wheel__outer">
      <div
        class="roulette-wheel__rotor"
        :style="{ transform: `rotate(${rotationDeg}deg)` }"
      >
        <div
          v-for="(num, index) in wheelOrder"
          :key="num"
          class="roulette-wheel__pocket"
          :class="{
            'roulette-wheel__pocket--red': redNumbers.has(num),
            'roulette-wheel__pocket--green': num === 0,
          }"
          :style="{ transform: `rotate(${(360 / wheelOrder.length) * index}deg)` }"
        >
          <span>{{ num }}</span>
        </div>
      </div>
      <div class="roulette-wheel__hub">{{ displayNumber ?? '?' }}</div>
      <div class="roulette-wheel__pointer" />
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { EUROPEAN_WHEEL_ORDER, RED_NUMBERS } from '@/constants/roulette'

const props = defineProps({
  spinning: {
    type: Boolean,
    default: false,
  },
  resultNumber: {
    type: Number,
    default: null,
  },
})

const wheelOrder = EUROPEAN_WHEEL_ORDER
const redNumbers = RED_NUMBERS
const rotationDeg = ref(0)
const displayNumber = ref(null)

watch(
  () => props.resultNumber,
  (num) => {
    if (num == null) return
    const index = wheelOrder.indexOf(num)
    if (index < 0) return
    const slice = 360 / wheelOrder.length
    const target = 360 * 5 + (360 - index * slice)
    rotationDeg.value = target
    setTimeout(() => {
      displayNumber.value = num
    }, props.spinning ? 2800 : 0)
  },
  { immediate: true },
)

watch(
  () => props.spinning,
  (active) => {
    if (active) {
      displayNumber.value = null
      rotationDeg.value = rotationDeg.value + 360 * 3
    }
  },
)
</script>

<style scoped lang="scss">
.roulette-wheel {
  display: flex;
  justify-content: center;
  padding: 16px 0;
}

.roulette-wheel__outer {
  position: relative;
  width: 280px;
  height: 280px;
}

.roulette-wheel__rotor {
  width: 100%;
  height: 100%;
  border-radius: 50%;
  border: 6px solid #b8860b;
  background: #1a472a;
  position: relative;
  transition: transform 3s cubic-bezier(0.17, 0.67, 0.12, 0.99);
  box-shadow: inset 0 0 24px rgba(0, 0, 0, 0.5), 0 8px 24px rgba(0, 0, 0, 0.35);
}

.roulette-wheel--spinning .roulette-wheel__rotor {
  transition-duration: 2.8s;
}

.roulette-wheel__pocket {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 28px;
  height: 28px;
  margin: -14px 0 0 -14px;
  transform-origin: 14px -106px;
  display: flex;
  align-items: center;
  justify-content: center;

  span {
    font-size: 10px;
    font-weight: 700;
    color: #fff;
    text-shadow: 0 1px 2px rgba(0, 0, 0, 0.6);
  }

  &--red span {
    color: #ffcdd2;
  }

  &--green span {
    color: #a5d6a7;
  }
}

.roulette-wheel__hub {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 64px;
  height: 64px;
  margin: -32px 0 0 -32px;
  border-radius: 50%;
  background: linear-gradient(145deg, #ffd54f, #ff8f00);
  border: 3px solid #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  font-weight: 800;
  color: #1a1a1a;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.35);
  z-index: 2;
}

.roulette-wheel__pointer {
  position: absolute;
  top: -4px;
  left: 50%;
  margin-left: -8px;
  width: 0;
  height: 0;
  border-left: 8px solid transparent;
  border-right: 8px solid transparent;
  border-top: 16px solid #ffd54f;
  z-index: 3;
  filter: drop-shadow(0 2px 4px rgba(0, 0, 0, 0.4));
}
</style>
