<template>
  <div class="film-countdown" aria-hidden="true">
    <div class="film-countdown-frame">
      <div :key="secondsLeft" class="film-countdown-hand" />
    </div>
    <div class="film-countdown-circle film-countdown-circle--outer" />
    <div class="film-countdown-circle film-countdown-circle--inner" />
    <span class="film-countdown-number">{{ secondsLeft }}</span>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted } from 'vue'

const secondsLeft = defineModel<number>({ required: true })

const emit = defineEmits<{ done: [] }>()

const total = secondsLeft.value

let endsAt = 0
let timer: number | undefined

function tick() {
  const msLeft = endsAt - Date.now()
  if (msLeft <= 0) {
    emit('done')
    return
  }
  secondsLeft.value = Math.ceil(msLeft / 1000)
  timer = window.setTimeout(tick, msLeft % 1000 || 1000)
}

onMounted(() => {
  endsAt = Date.now() + total * 1000
  tick()
})

onBeforeUnmount(() => clearTimeout(timer))
</script>

<style scoped>
@property --film-countdown--angle {
  syntax: '<angle>';
  inherits: false;
  initial-value: 0deg;
}

.film-countdown {
  position: relative;
  width: min(100%, 360px);
  aspect-ratio: 4 / 3;
  color: var(--film-countdown--color);
}

.film-countdown-frame {
  position: absolute;
  inset: 0;
  overflow: hidden;
  border-radius: var(--border-radius);
  background:
    linear-gradient(currentColor, currentColor) center / 100% 2px no-repeat,
    linear-gradient(currentColor, currentColor) center / 2px 100% no-repeat,
    var(--film-countdown--bg);
}

.film-countdown-hand {
  position: absolute;
  inset: -50%;
  background: conic-gradient(
    var(--film-countdown--shade) var(--film-countdown--angle),
    var(--film-countdown--hand) calc(var(--film-countdown--angle) + 0.3deg),
    var(--film-countdown--hand) calc(var(--film-countdown--angle) + 1deg),
    transparent calc(var(--film-countdown--angle) + 1.3deg)
  );
  animation: film-countdown-turn 1s linear both;
}

.film-countdown-circle {
  position: absolute;
  top: 50%;
  left: 50%;
  aspect-ratio: 1;
  border: 3px solid currentColor;
  border-radius: 50%;
  transform: translate(-50%, -50%);
}

.film-countdown-circle--outer {
  height: 86%;
}

.film-countdown-circle--inner {
  height: 74%;
}

.film-countdown-number {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: clamp(5rem, 30vw, 8rem);
  font-weight: 700;
  line-height: 1;
  font-variant-numeric: tabular-nums;
}

@keyframes film-countdown-turn {
  to {
    --film-countdown--angle: 360deg;
  }
}

@media (prefers-reduced-motion: reduce) {
  .film-countdown-hand {
    display: none;
  }
}
</style>
