<template>
  <article class="slot-card">
    <div class="slot-card__cover">
      <StaticImage
        v-if="game.thumbnailUrl"
        :src="game.thumbnailUrl"
        fallback="gameThumb"
        :alt="game.gameName"
      />
      <div v-else class="slot-card__placeholder">{{ initials }}</div>
      <button
        v-if="showFavorite"
        type="button"
        class="slot-card__favorite"
        :class="{ 'is-active': favorite }"
        @click.stop="$emit('toggle-favorite', game)"
      >
        {{ favorite ? '★' : '☆' }}
      </button>
    </div>

    <div class="slot-card__body">
      <h3 class="slot-card__name">{{ game.gameName || game.gameCode }}</h3>
      <div class="slot-card__meta">
        <span>{{ providerLabel }}</span>
        <span v-if="game.rtp != null">RTP {{ rtpText }}</span>
      </div>
      <div v-if="game.hasJackpot" class="slot-card__tag">Jackpot</div>
      <el-button type="primary" class="slot-card__action" :loading="entering" @click="$emit('enter', game)">
        进入游戏
      </el-button>
    </div>
  </article>
</template>

<script setup>
import { computed } from 'vue'
import StaticImage from '@/components/StaticImage.vue'
import { getProviderLabel } from '@/constants/casino'

const props = defineProps({
  game: {
    type: Object,
    required: true,
  },
  favorite: {
    type: Boolean,
    default: false,
  },
  showFavorite: {
    type: Boolean,
    default: true,
  },
  entering: {
    type: Boolean,
    default: false,
  },
})

defineEmits(['enter', 'toggle-favorite'])

const providerLabel = computed(() => getProviderLabel(props.game.providerCode))

const rtpText = computed(() => {
  const value = Number(props.game.rtp)
  if (Number.isNaN(value)) return '—'
  return value > 1 ? `${value.toFixed(2)}%` : `${(value * 100).toFixed(2)}%`
})

const initials = computed(() => {
  const name = props.game.gameName || props.game.gameCode || '?'
  return name.slice(0, 2).toUpperCase()
})
</script>

<style scoped lang="scss">
.slot-card {
  display: flex;
  flex-direction: column;
  overflow: hidden;
  background: color-mix(in srgb, var(--bg-card) 88%, transparent);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: calc(var(--border-radius) + 2px);
  transition: border-color 0.2s, transform 0.15s;

  &:hover {
    border-color: rgba(0, 231, 1, 0.25);
    transform: translateY(-2px);
  }
}

.slot-card__cover {
  position: relative;
  aspect-ratio: 4 / 3;
  background: linear-gradient(135deg, #213743, #0f212e);

  img,
  :deep(img) {
    width: 100%;
    height: 100%;
    object-fit: cover;
  }
}

.slot-card__placeholder {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 100%;
  height: 100%;
  font-size: 28px;
  font-weight: 700;
  color: rgba(255, 255, 255, 0.35);
}

.slot-card__favorite {
  position: absolute;
  top: 10px;
  right: 10px;
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 50%;
  background: rgba(0, 0, 0, 0.45);
  color: #fff;
  cursor: pointer;

  &.is-active {
    color: #ffd700;
  }
}

.slot-card__body {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 14px;
}

.slot-card__name {
  margin: 0;
  font-size: 15px;
  font-weight: 700;
  color: var(--text-primary);
}

.slot-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 12px;
  font-size: 12px;
  color: var(--text-secondary);
}

.slot-card__tag {
  align-self: flex-start;
  padding: 2px 8px;
  border-radius: 999px;
  font-size: 11px;
  color: #fbbf24;
  background: rgba(251, 191, 36, 0.12);
}

.slot-card__action {
  width: 100%;
}
</style>
