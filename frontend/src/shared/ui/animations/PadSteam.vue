<template>
  <g @animationiteration="emit">
    <circle
      v-for="n in PARTICLES"
      :key="n"
      class="pad-steam-particle"
      :cx="x"
      :cy="ground - 13"
      :r="RADIUS"
      :fill="n <= PARTICLES / 2 ? STEAM_SHADE : STEAM_LIGHT"
      :style="{ '--phase': ((n * 17) % PARTICLES) / PARTICLES }"
    />
  </g>
</template>

<script lang="ts">
export const STEAM_SHADE = '#cfe0eb'
export const STEAM_LIGHT = '#e6f0f6'
</script>

<script setup lang="ts">
// each particle runs in an endless loop and is thrown anew, with the power of that
// moment, every time its loop starts over
const PARTICLES = 80
const RADIUS = 15
const REACH = 145

/** The steam that an engine blows along the ground; a part of an SVG */
const props = defineProps<{
  x: number
  ground: number
  // 0 for none, 1 for the engine at full power
  power: () => number
}>()

// taken in turns, as random sides would leave the cloud lopsided
let side = 1

function emit(event: AnimationEvent) {
  const power = props.power()
  const shown = power > 0 && Math.random() < 0.3 + power
  const size = shown ? (0.25 + 0.75 * power) * (0.7 + 0.6 * Math.random()) : 0
  const reach = REACH * (0.12 + 0.88 * power) * (0.15 + 0.85 * Math.random())
  // rolls along the ground, the bigger the puff the higher its center
  const y = 13 - RADIUS * size - 5 * power * Math.random()
  side = -side
  const { style } = event.target as SVGElement
  style.setProperty('--x', `${side * reach}px`)
  style.setProperty('--y', `${y}px`)
  style.setProperty('--size', `${size}`)
}
</script>

<style scoped>
.pad-steam-particle {
  transform-box: fill-box;
  transform-origin: center;
  transform: scale(0);
  animation: pad-steam-roll 1.6s linear infinite;
  animation-delay: calc(var(--phase) * -1.6s);
}

@keyframes pad-steam-roll {
  0% {
    transform: translate(0, 0) scale(0);
  }
  12% {
    transform: translate(calc(var(--x, 0px) * 0.25), calc(var(--y, 0px) * 0.5))
      scale(calc(var(--size, 0) * 0.65));
  }
  40% {
    transform: translate(calc(var(--x, 0px) * 0.7), var(--y, 0px)) scale(var(--size, 0));
  }
  100% {
    transform: translate(var(--x, 0px), calc(var(--y, 0px) - 4px)) scale(0);
  }
}

@media (prefers-reduced-motion: reduce) {
  .pad-steam-particle {
    animation: none;
  }
}
</style>
