<template>
  <div
    class="landing-card"
    :class="{
      'landing-card--held': !landing,
      'landing-card--reached': approach === 1,
      'landing-card--landing': landing,
    }"
    :style="{ '--approach': approach, '--reach': reach }"
    aria-hidden="true"
  >
    <svg class="landing-card-svg" viewBox="0 0 340 200" preserveAspectRatio="xMidYMax meet">
      <PadTower />

      <g ref="card" class="landing-card-card">
        <g class="landing-card-sway">
          <g class="landing-card-plume">
            <g class="landing-card-flicker">
              <path fill="#f5a524" d="M154 163h32c2 18-7 32-16 50c-9-18-18-32-16-50z" />
              <path fill="#ffe3a6" d="M161 163h18c1 11-4 19-9 29c-5-10-10-18-9-29z" />
            </g>
          </g>
          <rect x="148" y="103" width="44" height="62" rx="5" :fill="color" />
        </g>
      </g>

      <g class="landing-card-bridge">
        <rect class="landing-card-arm" x="145" y="117" width="86" height="3" rx="1.5" />
        <rect
          class="landing-card-grip landing-card-grip--far"
          x="145"
          y="107"
          width="9"
          height="23"
          rx="1.5"
        />
        <rect class="landing-card-grip" x="186" y="107" width="9" height="23" rx="1.5" />
      </g>

      <g>
        <path fill="#32334a" d="M118 175h104l6 15H112z" />
        <circle v-for="n in 7" :key="n" :cx="114 + n * 14" cy="182" r="3" fill="#9dcee2" />
        <rect x="-300" y="188" width="940" height="4" rx="2" fill="#494a6c" />
      </g>

      <PadSteam :x="170" :ground="190" :power="steamPower" />
    </svg>
  </div>
</template>

<script setup lang="ts">
import PadSteam from '@/shared/ui/animations/PadSteam.vue'
import PadTower from '@/shared/ui/animations/PadTower.vue'
import { computed, nextTick, ref } from 'vue'

const COLORS = ['#033270', '#1368aa', '#4091c9', '#9dcee2']
const LANDING_SECONDS = 2.6
const landingDuration = `${LANDING_SECONDS}s`

/**
 * The opposite of LaunchingCards: the higher the progress, the closer a flashcard comes on its
 * engine and the farther the bridge of the tower reaches around it. land() lets it settle there.
 */
const props = withDefaults(
  defineProps<{
    // 0..1
    progress?: number
  }>(),
  {
    progress: 0,
  },
)

const color = COLORS[Math.floor(Math.random() * COLORS.length)]

// the card and the bridge meet a little before the end, which is left for the grips to close
const MEET_AT = 0.9
const approach = computed(() => part(0, MEET_AT))

// how much of the bridge is out of the tower
const reach = computed(() => 0.09 + 0.91 * part(0.2, MEET_AT))

// how much of the slide between the two points is done, 0..1
function part(from: number, to: number): number {
  return Math.min(1, Math.max(0, (props.progress - from) / (to - from)))
}

const card = ref<SVGGElement>()
const landing = ref(false)

// the progress at which the engine is close enough to raise steam
const STEAM_FROM = 0.3
const APPROACH_STEAM = 0.7
const LANDING_STEAM = 1.4
// a share of the landing; the keyframes keep to the same moment
const CAUGHT_AT = 0.35

function steamPower(): number {
  if (!landing.value) {
    return Math.max(0, (APPROACH_STEAM * (props.progress - STEAM_FROM)) / (1 - STEAM_FROM))
  }
  // the card's own clock, so the steam can't drift away from the flight; it's gone when the window closes
  const time = Number(card.value?.getAnimations().at(-1)?.currentTime ?? Infinity) / 1000
  return time < CAUGHT_AT * LANDING_SECONDS ? LANDING_STEAM : 0
}

// resolves once the card hangs still; at once with reduced motion
async function land() {
  landing.value = true
  await nextTick()
  const flights = card.value?.getAnimations() ?? []
  await Promise.allSettled(flights.map((flight) => flight.finished))
}

defineExpose({ land })
</script>

<style scoped>
.landing-card {
  width: 100%;
  height: 100%;
}

.landing-card-svg {
  display: block;
  width: 100%;
  height: 100%;
}

/* still on their way when a quick slide is let go */
.landing-card-card,
.landing-card-arm {
  transition: transform 0.4s ease-out;
}

.landing-card-bridge {
  fill: #b8c4d6;
}

.landing-card-arm,
.landing-card-grip {
  transform-box: fill-box;
  transform-origin: 100% 50%;
}

.landing-card-arm {
  transform: scaleX(var(--reach));
}

/*
 * Both grips ride on the end of the arm, which is 86px long, and look like one.
 * The near one stays at its side of the card, the far one goes on to the other side.
 */
.landing-card-grip {
  translate: max(0px, 39px - 86px * var(--reach));
  /* as thin as the arm, until the card is there */
  scale: 0.333 1;
  transition:
    translate 0.4s ease-out,
    scale 0.1s;
}

.landing-card-grip--far {
  transform-origin: 0 50%;
  translate: calc(86px * (1 - var(--reach)));
}

/* they close over the edges of the card */
.landing-card--reached .landing-card-grip {
  scale: 1;
  transition:
    translate 0.4s ease-out,
    scale 0.25s ease-out 0.3s;
}

.landing-card-card,
.landing-card-sway {
  /* the middle of the card */
  transform-origin: 170px 134px;
}

.landing-card-plume,
.landing-card-flicker {
  transform-box: fill-box;
  transform-origin: 50% 0;
}

.landing-card-flicker {
  animation: landing-card-flicker 0.14s ease-in-out infinite alternate;
}

/* on its way: the card follows the progress */
.landing-card--held .landing-card-card {
  transform: translate(calc(-80px * (1 - var(--approach))), calc(-90px + 82px * var(--approach)))
    rotate(calc(14deg * (1 - var(--approach))));
}

.landing-card--held .landing-card-sway {
  animation: landing-card-hover 2.4s ease-in-out infinite;
}

.landing-card--held .landing-card-plume {
  transform: scale(0.85, calc(0.55 + 0.13 * var(--approach)));
  transition: transform 0.2s ease-out;
}

/* these move with translate, as the transform belongs to the slide */
.landing-card--landing .landing-card-card {
  transform: translate(0, -8px) rotate(0);
  animation: landing-card-land v-bind(landingDuration) both;
}

.landing-card--landing .landing-card-bridge {
  animation: landing-card-catch v-bind(landingDuration) both;
}

.landing-card--landing .landing-card-plume {
  transform: scale(0);
  animation: landing-card-cutoff v-bind(landingDuration) linear both;
}

@keyframes landing-card-land {
  0% {
    translate: 0 0;
    animation-timing-function: cubic-bezier(0.5, 0, 0.8, 0.8);
  }
  /* the engine is off, and the bridge gives way a little under the weight */
  35% {
    translate: 0 10px;
    animation-timing-function: ease-out;
  }
  43% {
    translate: 0 7px;
  }
  52%,
  100% {
    translate: 0 8px;
  }
}

@keyframes landing-card-catch {
  0%,
  31% {
    translate: 0 0;
  }
  35% {
    translate: 0 2px;
    animation-timing-function: ease-out;
  }
  43% {
    translate: 0 -1px;
  }
  52%,
  100% {
    translate: 0 0;
  }
}

@keyframes landing-card-cutoff {
  0% {
    transform: scale(0.85, 0.68);
  }
  28% {
    transform: scale(0.85, 0.5);
  }
  35%,
  100% {
    transform: scale(0.5, 0);
  }
}

/* calms down on the way */
@keyframes landing-card-hover {
  0%,
  100% {
    transform: translateY(calc(-1.5px * (1 - var(--approach))))
      rotate(calc(-0.8deg * (1 - var(--approach))));
  }
  50% {
    transform: translateY(calc(1.5px * (1 - var(--approach))))
      rotate(calc(0.8deg * (1 - var(--approach))));
  }
}

@keyframes landing-card-flicker {
  from {
    transform: scale(1);
  }
  to {
    transform: scale(0.92, 0.84);
  }
}

@media (prefers-reduced-motion: reduce) {
  .landing-card * {
    animation: none !important;
    transition: none !important;
  }
}
</style>
