<template>
  <view class="roulette-wheel" :class="{ 'roulette-wheel--spinning': spinning }">
    <view class="roulette-wheel__outer">
      <view class="roulette-wheel__rotor" :style="{ transform: `rotate(${rotationDeg}deg)` }">
        <view
          v-for="(num, index) in wheelOrder"
          :key="num"
          class="roulette-wheel__pocket"
          :class="{
            'roulette-wheel__pocket--red': redNumbers.has(num),
            'roulette-wheel__pocket--green': num === 0,
          }"
          :style="{ transform: `rotate(${(360 / wheelOrder.length) * index}deg)` }"
        >
          <text>{{ num }}</text>
        </view>
      </view>
      <view class="roulette-wheel__hub">{{ displayNumber ?? '?' }}</view>
      <view class="roulette-wheel__pointer" />
    </view>
  </view>
</template>

<script setup>
import { ref, watch } from 'vue'
import { EUROPEAN_WHEEL_ORDER, RED_NUMBERS } from '@/constants/roulette.js'

const props = defineProps({
  spinning: { type: Boolean, default: false },
  resultNumber: { type: Number, default: null },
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
  padding: 24rpx 0;
}

.roulette-wheel__outer {
  position: relative;
  width: 420rpx;
  height: 420rpx;
}

.roulette-wheel__rotor {
  width: 100%;
  height: 100%;
  border-radius: 50%;
  border: 8rpx solid #b8860b;
  background: #1a472a;
  position: relative;
  transition: transform 3s cubic-bezier(0.17, 0.67, 0.12, 0.99);
  box-shadow: inset 0 0 24rpx rgba(0, 0, 0, 0.5), 0 8rpx 24rpx rgba(0, 0, 0, 0.35);
}

.roulette-wheel--spinning .roulette-wheel__rotor {
  transition-duration: 2.8s;
}

.roulette-wheel__pocket {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 36rpx;
  height: 36rpx;
  margin: -18rpx 0 0 -18rpx;
  transform-origin: 18rpx -160rpx;
  display: flex;
  align-items: center;
  justify-content: center;

  text {
    font-size: 18rpx;
    font-weight: 700;
    color: #fff;
  }

  &--red text {
    color: #ffcdd2;
  }

  &--green text {
    color: #a5d6a7;
  }
}

.roulette-wheel__hub {
  position: absolute;
  top: 50%;
  left: 50%;
  width: 96rpx;
  height: 96rpx;
  margin: -48rpx 0 0 -48rpx;
  border-radius: 50%;
  background: linear-gradient(145deg, #ffd54f, #ff8f00);
  border: 4rpx solid #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 36rpx;
  font-weight: 800;
  color: #1a1a1a;
  z-index: 2;
}

.roulette-wheel__pointer {
  position: absolute;
  top: -6rpx;
  left: 50%;
  margin-left: -12rpx;
  width: 0;
  height: 0;
  border-left: 12rpx solid transparent;
  border-right: 12rpx solid transparent;
  border-top: 24rpx solid #ffd54f;
  z-index: 3;
}
</style>
