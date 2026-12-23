<template>
  <div class="launching-cards" :class="{ 'launching-cards--playing': playing }" aria-hidden="true">
    <svg class="launching-cards-svg" viewBox="0 0 340 200" preserveAspectRatio="xMidYMax meet">
      <g class="launching-cards-tower">
        <path d="M231 188V74M247 188V74M231 80l16 20-16 20 16 20-16 20 16 20" />
        <path d="M226 74h26M239 74V62" />
        <circle class="launching-cards-lamp" cx="239" cy="60" r="3" />
        <rect class="launching-cards-arm" x="192" y="117" width="39" height="3" rx="1.5" />
      </g>

      <circle
        v-for="(puff, index) in TRAIL"
        :key="`trail-${index}`"
        class="launching-cards-puff"
        :cx="puff.x"
        :cy="puff.y"
        :r="puff.r"
        :fill="puff.color"
        :style="{ '--x': '0px', '--y': '6px', '--start': puff.start }"
      />

      <g
        v-for="(color, index) in COLORS"
        :key="color"
        class="launching-cards-card"
        :style="{ '--index': index }"
      >
        <g class="launching-cards-plume">
          <g class="launching-cards-flicker">
            <path fill="#f5a524" d="M154 165h32c2 18-7 32-16 50c-9-18-18-32-16-50z" />
            <path fill="#ffe3a6" d="M161 165h18c1 11-4 19-9 29c-5-10-10-18-9-29z" />
          </g>
        </g>
        <rect x="148" y="105" width="44" height="62" rx="5" :fill="color" />
      </g>

      <g>
        <path fill="#494a6c" d="M151 167h6v10h-6zM183 167h6v10h-6z" />
        <path fill="#32334a" d="M118 175h104l6 15H112z" />
        <circle v-for="n in 7" :key="n" :cx="114 + n * 14" cy="182" r="3" fill="#9dcee2" />
        <rect x="-300" y="188" width="940" height="4" rx="2" fill="#494a6c" />
      </g>

      <circle
        v-for="(puff, index) in STEAM"
        :key="`steam-${index}`"
        class="launching-cards-puff"
        cx="170"
        cy="177"
        :r="puff.r"
        :fill="puff.color"
        :style="{ '--x': `${puff.x}px`, '--y': `${puff.y}px`, '--start': puff.start }"
      />
    </svg>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const COLORS = ['#033270', '#1368aa', '#4091c9', '#9dcee2']
const STEAM_SHADE = '#cfe0eb'
const STEAM_LIGHT = '#e6f0f6'

// start is the share of one launch after which the puff appears; the card ignites at 0.42
const STEAM = [
  // the vents hiss before the ignition
  { x: 46, y: 4, r: 5, start: 0.3, color: STEAM_LIGHT },
  { x: 60, y: 6, r: 6, start: 0.34, color: STEAM_LIGHT },
  // the clouds roll out from under the card: the farther they go, the later they start
  { x: 62, y: -14, r: 20, start: 0.44, color: STEAM_SHADE },
  { x: 92, y: -8, r: 18, start: 0.47, color: STEAM_SHADE },
  { x: 118, y: 2, r: 13, start: 0.5, color: STEAM_SHADE },
  { x: 16, y: 0, r: 16, start: 0.42, color: STEAM_LIGHT },
  { x: 44, y: -2, r: 18, start: 0.45, color: STEAM_LIGHT },
  { x: 76, y: 0, r: 17, start: 0.48, color: STEAM_LIGHT },
  { x: 104, y: 2, r: 14, start: 0.51, color: STEAM_LIGHT },
].flatMap((puff) => [puff, { ...puff, x: -puff.x }])

// left behind by the rising card
const TRAIL = [
  { x: 166, y: 146, r: 13, start: 0.57, color: STEAM_SHADE },
  { x: 175, y: 118, r: 11, start: 0.6, color: STEAM_LIGHT },
  { x: 167, y: 90, r: 9, start: 0.63, color: STEAM_SHADE },
  { x: 173, y: 64, r: 7, start: 0.66, color: STEAM_LIGHT },
]

const props = withDefaults(
  defineProps<{
    playing?: boolean
    // seconds per launched card
    duration?: number
  }>(),
  {
    playing: false,
    duration: 3.4,
  },
)

const launchSeconds = computed(() => `${props.duration}s`)
const roundSeconds = computed(() => `${props.duration * COLORS.length}s`)
</script>

<style scoped>
.launching-cards {
  width: 100%;
  height: 100%;
}

.launching-cards-svg {
  display: block;
  width: 100%;
  height: 100%;
}

.launching-cards-tower path {
  fill: none;
  stroke: #b8c4d6;
  stroke-width: 3;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.launching-cards-arm {
  fill: #b8c4d6;
  transform-box: fill-box;
  transform-origin: 100% 50%;
}

.launching-cards-lamp {
  fill: #e0245e;
}

/* at rest the first card waits on the pad and the others are out of sight */
.launching-cards-card + .launching-cards-card {
  transform: translateX(-340px);
}

.launching-cards-plume,
.launching-cards-flicker {
  transform-box: fill-box;
  transform-origin: 50% 0;
}

.launching-cards-plume,
.launching-cards-puff {
  transform: scale(0);
}

.launching-cards-puff {
  transform-box: fill-box;
  transform-origin: center;
}

/* the cards take turns: each one flies once per round, everything else repeats per launch */
.launching-cards--playing .launching-cards-card {
  animation: launching-cards-fly v-bind(roundSeconds) infinite both;
  animation-delay: calc(v-bind(launchSeconds) * (var(--index) - 4));
}

.launching-cards--playing .launching-cards-plume {
  animation: launching-cards-ignite v-bind(launchSeconds) ease-out infinite;
}

.launching-cards--playing .launching-cards-flicker {
  animation: launching-cards-flicker 0.14s ease-in-out infinite alternate;
}

.launching-cards--playing .launching-cards-arm {
  animation: launching-cards-release v-bind(launchSeconds) ease-in-out infinite;
}

.launching-cards--playing .launching-cards-lamp {
  animation: launching-cards-blink 1s step-end infinite;
}

.launching-cards--playing .launching-cards-puff {
  animation: launching-cards-billow v-bind(launchSeconds) infinite;
  animation-delay: calc(v-bind(launchSeconds) * var(--start));
}

@keyframes launching-cards-fly {
  0% {
    transform: translateX(-340px);
    animation-timing-function: cubic-bezier(0.2, 0.7, 0.3, 1);
  }
  5.5%,
  10% {
    transform: none;
  }
  10.4%,
  11.2%,
  12% {
    transform: translateX(-0.6px);
  }
  10.8%,
  11.6% {
    transform: translateX(0.6px);
  }
  12.5% {
    transform: none;
    animation-timing-function: cubic-bezier(0.55, 0, 0.9, 0.5);
  }
  20% {
    transform: translateY(-360px);
    animation-timing-function: linear;
  }
  /* far enough to leave a tall phone sheet too */
  24.5%,
  99.99% {
    transform: translateY(-1200px);
  }
  100% {
    transform: translateX(-340px);
  }
}

@keyframes launching-cards-ignite {
  0%,
  42% {
    transform: scale(0.6, 0);
  }
  /* short until the card is high enough, or the flame would reach below the ground */
  47% {
    transform: scale(0.8, 0.4);
  }
  54% {
    transform: scale(0.9, 0.5);
    animation-timing-function: linear;
  }
  62%,
  98% {
    transform: scale(1);
  }
  99%,
  100% {
    transform: scale(0.6, 0);
  }
}

@keyframes launching-cards-flicker {
  from {
    transform: scale(1);
  }
  to {
    transform: scale(0.92, 0.84);
  }
}

@keyframes launching-cards-release {
  0%,
  22% {
    transform: scaleX(0.2);
  }
  27%,
  38% {
    transform: scaleX(1);
  }
  44%,
  100% {
    transform: scaleX(0.2);
  }
}

@keyframes launching-cards-blink {
  0% {
    opacity: 1;
  }
  50% {
    opacity: 0.25;
  }
}

@keyframes launching-cards-billow {
  /* the same functions in every step: a bare scale(0) can't be blended with a translate,
     so the puffs would pop up in place instead of rolling out */
  0% {
    transform: translate(0, 0) scale(0);
    animation-timing-function: ease-out;
  }
  4% {
    transform: translate(calc(var(--x) * 0.2), calc(var(--y) * 0.2)) scale(0.55);
    animation-timing-function: cubic-bezier(0.2, 0.6, 0.4, 1);
  }
  22% {
    transform: translate(var(--x), var(--y)) scale(1);
    animation-timing-function: ease-in;
  }
  45%,
  100% {
    transform: translate(calc(var(--x) * 1.12), calc(var(--y) - 10px)) scale(0);
  }
}

@media (prefers-reduced-motion: reduce) {
  .launching-cards--playing * {
    animation: none !important;
  }
}
</style>
