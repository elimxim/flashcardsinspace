<template>
  <div
    class="launching-cards"
    :class="{
      'launching-cards--playing': playing,
      'launching-cards--held': !playing && !launched,
      'launching-cards--launched': !playing && launched,
    }"
    :style="{ '--power': launched ? 1 : progress }"
    aria-hidden="true"
  >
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
        v-for="(color, index) in cardColors"
        :key="color"
        ref="cards"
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

      <g @animationiteration="emitSteam">
        <circle
          v-for="n in STEAM_PARTICLES"
          :key="n"
          class="launching-cards-particle launching-cards-particle--steam"
          cx="170"
          cy="177"
          :r="STEAM_RADIUS"
          :fill="n <= STEAM_PARTICLES / 2 ? STEAM_SHADE : STEAM_LIGHT"
          :style="{ '--phase': phase(n, STEAM_PARTICLES) }"
        />
      </g>
      <g @animationiteration="emitFire">
        <circle
          v-for="n in FIRE_PARTICLES"
          :key="n"
          class="launching-cards-particle launching-cards-particle--fire"
          cx="170"
          cy="171"
          :r="FIRE_RADIUS"
          :style="{ '--phase': phase(n, FIRE_PARTICLES) }"
        />
      </g>
    </svg>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, ref } from 'vue'

const COLORS = ['#033270', '#1368aa', '#4091c9', '#9dcee2']
const STEAM_SHADE = '#cfe0eb'
const STEAM_LIGHT = '#e6f0f6'

// left behind by the rising card; start is the share of one launch after which the puff appears
const TRAIL = [
  { x: 166, y: 146, r: 13, start: 0.57, color: STEAM_SHADE },
  { x: 175, y: 118, r: 11, start: 0.6, color: STEAM_LIGHT },
  { x: 167, y: 90, r: 9, start: 0.63, color: STEAM_SHADE },
  { x: 173, y: 64, r: 7, start: 0.66, color: STEAM_LIGHT },
]

// the engine: each particle runs in an endless loop and is thrown anew, with
// the power of that moment, every time its loop starts over
const STEAM_PARTICLES = 80
const STEAM_RADIUS = 15
const STEAM_REACH = 145
const FIRE_PARTICLES = 16
const FIRE_RADIUS = 4
const FIRE_REACH = 42
// the pad still smokes a little with the engine off
const IDLE_STEAM = 0.08

/**
 * Flashcards taking off from a launch pad. Either plays whole launches one after another
 * (playing), or holds one card on the pad with the engine at the given progress until
 * launch() lets it go.
 */
const props = withDefaults(
  defineProps<{
    playing?: boolean
    // 0..1: how much steam and fire the held card makes
    progress?: number
    // seconds per launched card
    duration?: number
  }>(),
  {
    playing: false,
    progress: 0,
    duration: 3.4,
  },
)

// the flight of a held card, as a share of a whole launch
const FLIGHT_SHARE = 0.48

const launchSeconds = computed(() => `${props.duration}s`)
const roundSeconds = computed(() => `${props.duration * COLORS.length}s`)
const flightSeconds = computed(() => `${props.duration * FLIGHT_SHARE}s`)

// a random color goes first, the others follow in their usual order
const firstColor = Math.floor(Math.random() * COLORS.length)
const cardColors = [...COLORS.slice(firstColor), ...COLORS.slice(0, firstColor)]

const cards = ref<SVGGElement[]>([])
const launched = ref(false)

// spreads the particles over their loop, in a shuffled order
function phase(n: number, total: number): number {
  return ((n * 17) % total) / total
}

// when things happen in a whole launch, as shares of it; the keyframes keep to the same moments
const HISS_AT = 0.24
const IGNITION_AT = 0.42
const LIFTOFF_AT = 0.5
const HISS_POWER = 0.65

// 0..1; after the liftoff the engine is on for the given share of the flight only
function enginePower(share: number): number {
  if (!props.playing && !launched.value) return props.progress

  // the card's own clock, so the engine can't drift away from the flight
  const time = Number(cards.value[0]?.getAnimations()[0]?.currentTime ?? 0) / 1000
  const moment = props.playing ? (time / props.duration) % 1 : LIFTOFF_AT + time / props.duration

  if (moment < HISS_AT) return 0
  if (moment < IGNITION_AT) return HISS_POWER * rise(moment, HISS_AT, IGNITION_AT)
  if (moment < LIFTOFF_AT) {
    return HISS_POWER + (1 - HISS_POWER) * rise(moment, IGNITION_AT, LIFTOFF_AT)
  }
  return Math.max(0, 1 - (moment - LIFTOFF_AT) / (FLIGHT_SHARE * share))
}

function rise(moment: number, from: number, to: number): number {
  return (moment - from) / (to - from)
}

function emit(event: AnimationEvent, x: number, y: number, size: number) {
  const { style } = event.target as SVGElement
  style.setProperty('--x', `${x}px`)
  style.setProperty('--y', `${y}px`)
  style.setProperty('--size', `${size}`)
}

// taken in turns, as random sides would leave the cloud lopsided
let steamSide = 1
let fireSide = 1

function emitSteam(event: AnimationEvent) {
  const power = Math.max(IDLE_STEAM, enginePower(0.7))
  const shown = Math.random() < 0.3 + power
  const size = shown ? (0.25 + 0.75 * power) * (0.7 + 0.6 * Math.random()) : 0
  const reach = STEAM_REACH * (0.12 + 0.88 * power) * (0.15 + 0.85 * Math.random())
  // rolls along the ground, the bigger the puff the higher its center
  const y = 13 - STEAM_RADIUS * size - 5 * power * Math.random()
  steamSide = -steamSide
  emit(event, steamSide * reach, y, size)
}

function emitFire(event: AnimationEvent) {
  const power = enginePower(0.35)
  const size = power > 0.02 ? (0.3 + 0.7 * power) * (0.7 + 0.6 * Math.random()) : 0
  // most flames stay close to the nozzle
  const reach = FIRE_REACH * (0.2 + 0.8 * power) * Math.random() ** 1.5
  fireSide = -fireSide
  emit(event, fireSide * reach, 4 + 8 * Math.random(), size)
}

// resolves once the card is gone; at once with reduced motion, as nothing flies then
async function launch() {
  launched.value = true
  await nextTick()
  const flights = cards.value.flatMap((card) => card.getAnimations())
  await Promise.allSettled(flights.map((flight) => flight.finished))
}

defineExpose({ launch })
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

/* held on the pad: everything follows the engine power */
.launching-cards--held .launching-cards-card:not(.launching-cards-card + .launching-cards-card) {
  /* about the point where the card stands on the pad */
  transform-origin: 170px 167px;
  animation: launching-cards-shake 0.24s linear infinite;
}

.launching-cards--held .launching-cards-plume {
  transform: scale(calc(0.6 + 0.3 * var(--power)), calc(0.5 * var(--power)));
  transition: transform 0.2s ease-out;
}

.launching-cards--held .launching-cards-arm {
  transform: scaleX(calc(1 - 0.8 * min(1, 2 * var(--power))));
  transition: transform 0.2s ease-out;
}

.launching-cards-particle {
  transform-box: fill-box;
  transform-origin: center;
  transform: scale(0);
}

.launching-cards-particle--steam {
  animation: launching-cards-roll 1.6s linear infinite;
  animation-delay: calc(var(--phase) * -1.6s);
}

.launching-cards-particle--fire {
  fill: #f5a524;
  animation: launching-cards-spit 0.42s linear infinite;
  animation-delay: calc(var(--phase) * -0.42s);
}

.launching-cards--held .launching-cards-flicker,
.launching-cards--launched .launching-cards-flicker {
  animation: launching-cards-flicker 0.14s ease-in-out infinite alternate;
}

.launching-cards--held .launching-cards-lamp,
.launching-cards--launched .launching-cards-lamp {
  animation: launching-cards-blink 1s step-end infinite;
}

/* let go: the same flight as in a whole launch, from the ignited pad */
.launching-cards--launched {
  --flight: v-bind(flightSeconds);
}

.launching-cards--launched
  .launching-cards-card:not(.launching-cards-card + .launching-cards-card) {
  animation: launching-cards-lift var(--flight) both;
}

.launching-cards--launched .launching-cards-plume {
  animation: launching-cards-burn var(--flight) linear both;
}

.launching-cards--launched .launching-cards-arm {
  transform: scaleX(0.2);
}

.launching-cards--launched .launching-cards-puff {
  animation: launching-cards-billow v-bind(launchSeconds) backwards;
  animation-delay: calc(v-bind(launchSeconds) * (var(--start) - 0.5));
}

@keyframes launching-cards-shake {
  0%,
  100% {
    transform: none;
  }
  20% {
    transform: translate(calc(var(--power) * -1.8px), calc(var(--power) * -0.8px))
      rotate(calc(var(--power) * -0.9deg));
  }
  40% {
    transform: translate(calc(var(--power) * 1.5px), 0) rotate(calc(var(--power) * 0.7deg));
  }
  60% {
    transform: translate(calc(var(--power) * -1.2px), 0) rotate(calc(var(--power) * -0.5deg));
  }
  80% {
    transform: translate(calc(var(--power) * 1.8px), calc(var(--power) * -0.8px))
      rotate(calc(var(--power) * 0.9deg));
  }
}

@keyframes launching-cards-roll {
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

/* down from the nozzle, then along the pad */
@keyframes launching-cards-spit {
  0% {
    fill: #ffe3a6;
    transform: translate(0, 0) scale(calc(var(--size, 0) * 0.5));
  }
  30% {
    fill: #ffe3a6;
    transform: translate(calc(var(--x, 0px) * 0.45), var(--y, 0px)) scale(var(--size, 0));
  }
  50% {
    fill: #f5a524;
  }
  100% {
    fill: #f5a524;
    transform: translate(var(--x, 0px), var(--y, 0px)) scale(0);
  }
}

@keyframes launching-cards-lift {
  0% {
    transform: none;
    animation-timing-function: cubic-bezier(0.55, 0, 0.9, 0.5);
  }
  62.5% {
    transform: translateY(-360px);
    animation-timing-function: linear;
  }
  100% {
    transform: translateY(-1200px);
  }
}

@keyframes launching-cards-burn {
  0%,
  8% {
    transform: scale(0.9, 0.5);
  }
  25%,
  100% {
    transform: scale(1);
  }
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
  .launching-cards * {
    animation: none !important;
    transition: none !important;
  }
}
</style>
