<template>
  <div
    ref="scene"
    class="orbit-scene"
    :class="{ 'orbit-scene--lit': lit }"
    @pointermove="aim"
    @pointerleave="pointer = { x: 0, y: 0 }"
    @pointercancel="pointer = { x: 0, y: 0 }"
  >
    <h2 class="orbit-scene-hidden">No flashcard sets yet. Create one to start your journey.</h2>
    <button
      class="orbit-scene-hidden"
      @click="toggleStore.toggleFlashcardSetCreationInPlace()"
      @focus="focused = true"
      @blur="focused = false"
    >
      Create a flashcard set
    </button>
    <!-- between the sky and the svg: behind the planet and everything in orbit -->
    <Starfield ref="stars" twinkle :density="90" :star-size="1.5" />
    <svg
      v-if="geometry"
      class="orbit-scene-svg"
      :viewBox="`0 0 ${geometry.width} ${geometry.height}`"
      aria-hidden="true"
    >
      <defs>
        <radialGradient
          id="orbit-scene-dawn"
          gradientUnits="userSpaceOnUse"
          :cx="geometry.cx"
          :cy="geometry.cy - geometry.R"
          :r="geometry.R * 1.1"
        >
          <stop offset="0%" stop-color="#4091c9" stop-opacity="0.45" />
          <stop offset="100%" stop-color="#4091c9" stop-opacity="0" />
        </radialGradient>
        <linearGradient
          id="orbit-scene-planet"
          gradientUnits="userSpaceOnUse"
          x1="0"
          :y1="geometry.cy - geometry.R"
          x2="0"
          :y2="geometry.height"
        >
          <stop offset="0%" stop-color="#4091c9" />
          <stop offset="100%" stop-color="#1368aa" />
        </linearGradient>
        <radialGradient
          id="orbit-scene-atmosphere"
          gradientUnits="userSpaceOnUse"
          :cx="geometry.cx"
          :cy="geometry.cy"
          :r="geometry.R * 1.12"
        >
          <stop :offset="1 / 1.12" stop-color="#9dcee2" stop-opacity="0.4" />
          <stop offset="1" stop-color="#9dcee2" stop-opacity="0" />
        </radialGradient>
        <radialGradient
          id="orbit-scene-atmosphere-lit"
          gradientUnits="userSpaceOnUse"
          :cx="geometry.cx"
          :cy="geometry.cy"
          :r="geometry.R * 1.16"
        >
          <stop :offset="1 / 1.16" stop-color="#9dcee2" stop-opacity="0.2" />
          <stop offset="1" stop-color="#9dcee2" stop-opacity="0" />
        </radialGradient>
        <!-- lit from within: brightest under the rim, fading towards the core -->
        <radialGradient
          id="orbit-scene-core-lit"
          gradientUnits="userSpaceOnUse"
          :cx="geometry.cx"
          :cy="geometry.cy"
          :r="geometry.R"
        >
          <stop offset="0.55" stop-color="#9dcee2" stop-opacity="0" />
          <stop offset="0.92" stop-color="#9dcee2" stop-opacity="0.15" />
          <stop offset="1" stop-color="#9dcee2" stop-opacity="0.3" />
        </radialGradient>
        <radialGradient id="orbit-scene-glow">
          <stop offset="0%" stop-color="#9dcee2" stop-opacity="0.45" />
          <stop offset="100%" stop-color="#9dcee2" stop-opacity="0" />
        </radialGradient>
        <path
          v-for="(orbit, k) in geometry.orbits"
          :id="`orbit-scene-orbit-${k}`"
          :key="`def-${k}`"
          :d="orbit.path"
        />
        <path id="orbit-scene-outer-space" :d="geometry.outerSpace.path" />
        <path id="orbit-scene-call" :d="geometry.call.path" />
      </defs>

      <g ref="floaterLayer">
        <g
          v-for="(floater, i) in floaters"
          :key="`floater-${i}`"
          :ref="(el) => (floater.el = el as SVGGElement | undefined)"
          :opacity="floater.opacity"
          :visibility="i < geometry.floaters ? 'visible' : 'hidden'"
        >
          <rect
            class="orbit-scene-card"
            :x="(-geometry.floaterHeight * floater.size * 0.72) / 2"
            :y="(-geometry.floaterHeight * floater.size) / 2"
            :width="geometry.floaterHeight * floater.size * 0.72"
            :height="geometry.floaterHeight * floater.size"
            :rx="geometry.floaterHeight * floater.size * 0.1"
            :fill="floater.color"
          />
        </g>
      </g>

      <g ref="outerSpaceLayer">
        <text class="orbit-scene-outer-space" :font-size="geometry.outerSpace.size">
          <textPath href="#orbit-scene-outer-space" :startOffset="geometry.outerSpace.offset">
            OUTER SPACE
          </textPath>
        </text>
      </g>

      <g ref="planetLayer">
        <!-- bigger than the panel, so a shift never shows its edge -->
        <rect
          :x="-PARALLAX"
          :y="-PARALLAX"
          :width="geometry.width + PARALLAX * 2"
          :height="geometry.height + PARALLAX * 2"
          fill="url(#orbit-scene-dawn)"
        />
        <circle
          :cx="geometry.cx"
          :cy="geometry.cy"
          :r="geometry.R * 1.12"
          fill="url(#orbit-scene-atmosphere)"
        />
        <circle
          class="orbit-scene-atmosphere-lit"
          :cx="geometry.cx"
          :cy="geometry.cy"
          :r="geometry.R * 1.16"
          fill="url(#orbit-scene-atmosphere-lit)"
        />
        <circle
          class="orbit-scene-planet"
          :cx="geometry.cx"
          :cy="geometry.cy"
          :r="geometry.R"
          fill="url(#orbit-scene-planet)"
          @click="startJourney"
          @pointerdown="pressPlanet"
          @pointerup="releasePlanet"
          @pointercancel="releasePlanet"
          @pointerenter="hoverPlanet($event, true)"
          @pointerleave="hoverPlanet($event, false)"
        />
        <circle
          class="orbit-scene-core-lit"
          :cx="geometry.cx"
          :cy="geometry.cy"
          :r="geometry.R"
          fill="url(#orbit-scene-core-lit)"
        />
        <text class="orbit-scene-call" :font-size="geometry.call.size">
          <textPath href="#orbit-scene-call" :startOffset="geometry.call.offset">
            CREATE A NEW FLASHCARD SET
          </textPath>
        </text>
      </g>

      <path
        v-for="(orbit, k) in geometry.orbits"
        :key="`orbit-${k}`"
        :ref="(el) => (orbitEls[k] = el as SVGPathElement | undefined)"
        class="orbit-scene-orbit"
        :d="orbit.path"
        :stroke-opacity="orbit.fade * 0.5"
      />
      <g
        v-for="(orbiter, i) in orbiters"
        :key="`card-${i}`"
        :ref="(el) => (orbiter.el = el as SVGGElement | undefined)"
      >
        <circle :r="cardHeightOn(orbiter) * 1.1" fill="url(#orbit-scene-glow)" />
        <rect
          class="orbit-scene-card"
          :x="(-cardHeightOn(orbiter) * 0.72) / 2"
          :y="-cardHeightOn(orbiter) / 2"
          :width="cardHeightOn(orbiter) * 0.72"
          :height="cardHeightOn(orbiter)"
          :rx="cardHeightOn(orbiter) * 0.1"
          :fill="orbiter.color"
        />
      </g>
      <!-- after the cards: a card passing by goes under its orbit's name -->
      <text
        v-for="(orbit, k) in geometry.orbits"
        :key="`label-${k}`"
        :ref="(el) => (labelEls[k] = el as SVGTextElement | undefined)"
        class="orbit-scene-label"
        :font-size="orbit.labelSize"
        :fill-opacity="orbit.fade * 0.85"
        :dy="-orbit.labelSize * 0.45"
      >
        <textPath :href="`#orbit-scene-orbit-${k}`" :startOffset="orbit.labelOffset">
          {{ orbit.name }}
        </textPath>
      </text>
    </svg>
  </div>
</template>

<script setup lang="ts">
import Starfield from '@/components/common/Starfield.vue'
import { learningStageArray } from '@/core-logic/stage-logic.ts'
import { useToggleStore } from '@/stores/toggle-store.ts'
import { type ComponentPublicInstance, computed, onMounted, onUnmounted, ref, watch } from 'vue'

const COLORS = ['#9dcee2', '#4091c9', '#1368aa', '#033270']
const STAGES = 7
const MARGIN = 24

// The planet rises from the bottom, big: its centre is this far below the panel (in
// radii), and the left edge cuts off this much of it.
const PLANET_SIZE = 0.9
const PLANET_CENTER_BELOW = 0.7
const PLANET_CUT_LEFT = 0.8

// The orbits are ellipses around the planet's center that start above its top, so they
// hug it without ever crossing it. Further out means further back: the gaps between them
// shrink, they flatten, and what is on them gets smaller and fainter.
const GAP_SHRINK = 0.86
const FIRST_FLATTENING = 1.02
const LAST_FLATTENING = 1.42
const FAR_SCALE = 0.4
const FAR_LABEL_SCALE = 0.65
const FAR_FADE = 0.8

// how fast a card goes along the first and the last orbit, in planet radii a second
const FIRST_SPEED = 0.1
const LAST_SPEED = 0.01

// cards adrift in outer space, above the last orbit: all of them in a panel this wide,
// fewer in a narrower one, where outer space is a thin strip
const FLOATERS = 16
const FLOATERS_WIDTH = 900

// how far the nearest layer, the planet, shifts in px with the pointer at the scene's
// edge; the layers behind it shift less, by their share of it
const PARALLAX = 48
const DEPTH = {
  stars: 0.1,
  floaters: 0.2,
  outerSpace: 0.16,
  farOrbit: 0.3,
  nearOrbit: 0.7,
  planet: 1,
}

interface Ellipse {
  a: number
  b: number
}

interface Orbit extends Ellipse {
  name: string
  path: string
  labelOffset: number
  labelSize: number
  fade: number
  // how big things on it are, against the nearest orbit
  scale: number
  // radians a second
  speed: number
}

interface Geometry {
  width: number
  height: number
  cx: number
  cy: number
  R: number
  orbits: Orbit[]
  outerSpace: { path: string; offset: number; size: number; y: number }
  call: { path: string; offset: number; size: number }
  cardHeight: number
  floaterHeight: number
  floaters: number
}

interface Orbiter {
  orbit: number
  angle: number
  color: string
  el?: SVGGElement
}

// where a floater is: x as a share of the width, y as a share of the room above the last
// orbit at that x
interface Floater {
  x: number
  y: number
  drift: number
  spin: number
  turn: number
  bob: number
  size: number
  opacity: number
  color: string
  el?: SVGGElement
}

const toggleStore = useToggleStore()

const scene = ref<HTMLElement>()
const stars = ref<ComponentPublicInstance>()
const floaterLayer = ref<SVGGElement>()
const outerSpaceLayer = ref<SVGGElement>()
const planetLayer = ref<SVGGElement>()
const orbitEls: (SVGPathElement | undefined)[] = []
const labelEls: (SVGTextElement | undefined)[] = []
const width = ref(0)
const height = ref(0)

// the planet lights up when the journey is about to start
const planetHovered = ref(false)
const planetPressed = ref(false)
const focused = ref(false)
const lit = computed(
  () =>
    planetHovered.value ||
    planetPressed.value ||
    focused.value ||
    toggleStore.newFlashcardSetHovered,
)

// a touch has no hover: the planet lights up under the finger and stays lit a moment
// after, and the modal waits for the glow to show
const TAP_GLOW_MS = 700
const TAP_OPEN_DELAY_MS = 350
let pressedBy = ''
let glowTimer = 0
let openTimer = 0

function hoverPlanet(event: PointerEvent, hovered: boolean) {
  if (event.pointerType === 'mouse') planetHovered.value = hovered
}

function pressPlanet(event: PointerEvent) {
  pressedBy = event.pointerType
  if (pressedBy === 'mouse') return
  clearTimeout(glowTimer)
  planetPressed.value = true
}

function releasePlanet() {
  clearTimeout(glowTimer)
  glowTimer = window.setTimeout(() => (planetPressed.value = false), TAP_GLOW_MS)
}

function startJourney() {
  if (pressedBy === 'mouse' || reducedMotion.matches) {
    toggleStore.toggleFlashcardSetCreationInPlace()
    return
  }
  clearTimeout(openTimer)
  openTimer = window.setTimeout(() => toggleStore.toggleFlashcardSetCreationInPlace(), TAP_OPEN_DELAY_MS)
}

// the pointer against the scene's center, -1..1 each way, and where the layers are on
// their way to it
const pointer = ref({ x: 0, y: 0 })
const view = { x: 0, y: 0 }

// a mouse moves the scene by hovering, a finger by dragging across it
function aim(event: PointerEvent) {
  if (!scene.value) return
  const box = scene.value.getBoundingClientRect()
  pointer.value = {
    x: ((event.clientX - box.left) / box.width) * 2 - 1,
    y: ((event.clientY - box.top) / box.height) * 2 - 1,
  }
}

// layers go against the pointer, as if the eye moved with it
function shift(by: number): string {
  return `translate(${(-view.x * by).toFixed(2)} ${(-view.y * by).toFixed(2)})`
}

function orbitShift(k: number): number {
  return PARALLAX * (DEPTH.nearOrbit + (DEPTH.farOrbit - DEPTH.nearOrbit) * depth(k))
}

// share of the way from the nearest orbit (0) to the furthest one (1)
function depth(k: number): number {
  return k / (STAGES - 1)
}

const geometry = computed<Geometry | undefined>(() => {
  const W = width.value
  const H = height.value
  if (W <= 0 || H <= 0) return undefined

  const R = Math.min(PLANET_SIZE * W, PLANET_SIZE * H)
  const cx = (1 - PLANET_CUT_LEFT) * R
  const cy = H + PLANET_CENTER_BELOW * R
  // the name of outer space is big, but it rises into the dark above it: the orbits keep
  // only a strip of it
  const outerSpaceSize = Math.min(60, Math.max(28, W * 0.055))
  const outerSpaceRoom = Math.min(56, Math.max(28, W * 0.048))

  // the room between the planet's top and the name of outer space holds 8 gaps, each a
  // little narrower than the one below: the 7 orbits and outer space beyond them
  const room = cy - R - MARGIN - outerSpaceRoom
  const firstGap = (room * (1 - GAP_SHRINK)) / (1 - Math.pow(GAP_SHRINK, STAGES + 1))
  const heightOf = (k: number) =>
    R + (firstGap * (1 - Math.pow(GAP_SHRINK, k + 1))) / (1 - GAP_SHRINK)
  const ellipse = (k: number): Ellipse => {
    const b = heightOf(k)
    const flattening = FIRST_FLATTENING + (LAST_FLATTENING - FIRST_FLATTENING) * (k / STAGES)
    return { a: b * flattening, b }
  }

  // The top half of an ellipse, left to right so the text on it stands upright, and how far
  // along it the point is that sits x right of the panel's left side.
  const arc = (e: Ellipse, x: number) => {
    const path = `M ${cx - e.a} ${cy} A ${e.a} ${e.b} 0 0 1 ${cx + e.a} ${cy}`
    const mark = Math.acos(Math.max(-1, Math.min(1, (x - cx) / e.a)))
    const steps = 400
    let offset = 0
    let prev = { x: cx - e.a, y: cy }
    for (let i = 1; i <= steps; i++) {
      const t = Math.PI - ((Math.PI - mark) * i) / steps
      const p = { x: cx + e.a * Math.cos(t), y: cy - e.b * Math.sin(t) }
      offset += Math.hypot(p.x - prev.x, p.y - prev.y)
      prev = p
    }
    return { path, offset, y: cy - e.b * Math.sin(mark) }
  }

  const orbits = Array.from({ length: STAGES }, (_, k) => {
    const e = ellipse(k)
    const scale = 1 - (1 - FAR_SCALE) * depth(k)
    const along = FIRST_SPEED * Math.pow(LAST_SPEED / FIRST_SPEED, depth(k))
    const label = arc(e, MARGIN)
    return {
      ...e,
      name: learningStageArray[k].displayName.toUpperCase(),
      path: label.path,
      labelOffset: label.offset,
      labelSize:
        Math.min(14, Math.max(11, R * 0.02)) * (1 - (1 - FAR_LABEL_SCALE) * depth(k)),
      fade: 1 - (1 - FAR_FADE) * depth(k),
      scale,
      speed: (along * R) / e.a,
    }
  })

  // outer space is named right in the middle of the panel
  const outerSpace = arc(ellipse(STAGES), W / 2)

  // the call runs just inside the rim, centred over the dome in view: from the panel's
  // left side to where the planet meets the bottom edge
  const callSize = Math.min(16, Math.max(11, R * 0.026))
  const domeRight = Math.min(W, cx + Math.sqrt(Math.max(0, R * R - (cy - H) ** 2)))
  const call = arc({ a: R - callSize * 2.2, b: R - callSize * 2.2 }, domeRight / 2)
  const cardHeight = Math.min(30, Math.max(14, R * 0.04))
  return {
    width: W,
    height: H,
    cx,
    cy,
    R,
    orbits,
    outerSpace: { ...outerSpace, size: outerSpaceSize },
    call: { path: call.path, offset: call.offset, size: callSize },
    cardHeight,
    // further away than the last orbit
    floaterHeight: cardHeight * FAR_SCALE * 0.85,
    floaters: Math.round(FLOATERS * Math.min(1, W / FLOATERS_WIDTH)),
  }
})

function cardHeightOn(o: Orbiter): number {
  const g = geometry.value
  return g ? g.cardHeight * g.orbits[o.orbit].scale : 0
}

function randomColor(): string {
  return COLORS[Math.floor(Math.random() * COLORS.length)]
}

// the longer orbits further out carry a few more cards
const orbiters: Orbiter[] = Array.from({ length: STAGES }, (_, orbit) => {
  const count = 7 + orbit
  return Array.from({ length: count }, (_, j) => ({
    orbit,
    angle: ((j + Math.random() * 0.7) / count) * 2 * Math.PI,
    color: randomColor(),
  }))
}).flat()

const floaters: Floater[] = Array.from({ length: FLOATERS }, (_, i) => ({
  x: (i + Math.random() * 0.8) / FLOATERS,
  y: 0.1 + Math.random() * 0.75,
  drift: 0.004 + Math.random() * 0.008,
  spin: (Math.random() < 0.5 ? -1 : 1) * (4 + Math.random() * 12),
  turn: Math.random() * 360,
  bob: Math.random() * 2 * Math.PI,
  size: 0.6 + Math.random() * 0.6,
  opacity: 0.35 + Math.random() * 0.4,
  color: randomColor(),
}))

function drawOrbiter(g: Geometry, o: Orbiter) {
  if (!o.el) return
  const orbit = g.orbits[o.orbit]
  const by = orbitShift(o.orbit)
  const x = g.cx + orbit.a * Math.cos(o.angle) - view.x * by
  const y = g.cy - orbit.b * Math.sin(o.angle) - view.y * by
  // the way it is going, along the ellipse
  const turn = (Math.atan2(orbit.b * Math.cos(o.angle), orbit.a * Math.sin(o.angle)) * 180) / Math.PI
  o.el.setAttribute('transform', `translate(${x.toFixed(1)} ${y.toFixed(1)}) rotate(${turn.toFixed(1)})`)
}

// the top of the last orbit at x, or the panel's bottom where it has come down already
function lastOrbitAt(g: Geometry, x: number): number {
  const { a, b } = g.orbits[STAGES - 1]
  const u = (x - g.cx) / a
  return Math.abs(u) < 1 ? g.cy - b * Math.sqrt(1 - u * u) : g.height
}

function drawFloater(g: Geometry, f: Floater, now: number) {
  if (!f.el) return
  const x = -20 + f.x * (g.width + 40)
  const top = MARGIN
  const bottom = Math.min(g.height, lastOrbitAt(g, x)) - g.floaterHeight * 2
  const y = top + f.y * Math.max(0, bottom - top) + Math.sin(now / 1600 + f.bob) * 4
  f.el.setAttribute('transform', `translate(${x.toFixed(1)} ${y.toFixed(1)}) rotate(${f.turn.toFixed(1)})`)
}

function drawLayers() {
  const starsEl = stars.value?.$el as HTMLElement | undefined
  starsEl?.style.setProperty(
    'transform',
    `translate(${(-view.x * PARALLAX * DEPTH.stars).toFixed(2)}px, ${(-view.y * PARALLAX * DEPTH.stars).toFixed(2)}px)`,
  )
  floaterLayer.value?.setAttribute('transform', shift(PARALLAX * DEPTH.floaters))
  outerSpaceLayer.value?.setAttribute('transform', shift(PARALLAX * DEPTH.outerSpace))
  planetLayer.value?.setAttribute('transform', shift(PARALLAX * DEPTH.planet))
  for (let k = 0; k < STAGES; k++) {
    orbitEls[k]?.setAttribute('transform', shift(orbitShift(k)))
    labelEls[k]?.setAttribute('transform', shift(orbitShift(k)))
  }
}

let frame = 0
let last = 0

function tick(now: number) {
  frame = requestAnimationFrame(tick)
  const g = geometry.value
  if (!g) return
  // a hidden tab stops the frames: carry on from where it was, not with a leap
  const dt = Math.min(0.1, (now - (last || now)) / 1000)
  last = now
  // ease after the pointer rather than jump with it
  const ease = 1 - Math.exp(-dt * 3)
  view.x += (pointer.value.x - view.x) * ease
  view.y += (pointer.value.y - view.y) * ease
  drawLayers()
  for (const o of orbiters) {
    // over the top from left to right
    o.angle = (o.angle - g.orbits[o.orbit].speed * dt) % (2 * Math.PI)
    drawOrbiter(g, o)
  }
  for (const f of floaters) {
    f.x += f.drift * dt
    if (f.x > 1) {
      f.x -= 1
      f.y = 0.1 + Math.random() * 0.75
    }
    f.turn = (f.turn + f.spin * dt) % 360
    drawFloater(g, f, now)
  }
}

const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)')

// a new size moves everything: put it back in place at once, even without motion
watch(
  geometry,
  (g) => {
    if (!g) return
    orbiters.forEach((o) => drawOrbiter(g, o))
    floaters.forEach((f) => drawFloater(g, f, 0))
  },
  { flush: 'post' },
)

const resizeObserver = new ResizeObserver(([entry]) => {
  width.value = entry.contentRect.width
  height.value = entry.contentRect.height
})

onMounted(() => {
  if (scene.value) resizeObserver.observe(scene.value)
  if (!reducedMotion.matches) frame = requestAnimationFrame(tick)
})

onUnmounted(() => {
  cancelAnimationFrame(frame)
  clearTimeout(glowTimer)
  clearTimeout(openTimer)
  resizeObserver.disconnect()
})
</script>

<style scoped>
.orbit-scene {
  --starfield--star--color: #9dcee2;
  position: relative;
  width: 100%;
  height: 100%;
  min-height: 360px;
  overflow: hidden;
  isolation: isolate;
  /* a finger drags the scene around, as a mouse does by hovering; pinching still zooms */
  touch-action: pinch-zoom;
  /* outer space is the night of the navbar above it, and turns blue towards the planet */
  background: linear-gradient(to bottom, #1a1f2e 0%, #1a1f2e 25%, #0d2550 65%, #033270 100%);
}

.orbit-scene-svg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  z-index: 1;
  pointer-events: none;
}

.orbit-scene-hidden {
  position: absolute;
  width: 1px;
  height: 1px;
  margin: -1px;
  padding: 0;
  overflow: hidden;
  clip-path: inset(50%);
  white-space: nowrap;
  border: 0;
}

.orbit-scene-planet {
  stroke: #9dcee2;
  stroke-opacity: 0.7;
  stroke-width: 1.5;
  pointer-events: visiblePainted;
  cursor: pointer;
  transition: filter 0.6s ease;
}

.orbit-scene-atmosphere-lit,
.orbit-scene-core-lit {
  opacity: 0;
  pointer-events: none;
  transition: opacity 0.6s ease;
}

.orbit-scene--lit .orbit-scene-planet {
  filter: brightness(1.04);
}

.orbit-scene--lit .orbit-scene-atmosphere-lit,
.orbit-scene--lit .orbit-scene-core-lit {
  opacity: 1;
}

.orbit-scene-call {
  fill: #f5f5f5;
  fill-opacity: 0.7;
  font-family: var(--button--font-family);
  font-weight: 700;
  letter-spacing: 0.2em;
  text-anchor: middle;
  pointer-events: none;
  transition: fill-opacity 0.6s ease;
}

.orbit-scene--lit .orbit-scene-call {
  fill-opacity: 1;
}

.orbit-scene-orbit {
  fill: none;
  stroke: #9dcee2;
  stroke-width: 1;
  stroke-dasharray: 3 6;
}

.orbit-scene-label {
  fill: #9dcee2;
  font-family: var(--button--font-family);
  font-weight: 700;
  letter-spacing: 0.18em;
}

.orbit-scene-outer-space {
  fill: #4091c9;
  fill-opacity: 0.4;
  font-family: var(--main--font-family);
  font-weight: 800;
  letter-spacing: 0.16em;
  text-anchor: middle;
  animation: orbit-scene-breathe 9s ease-in-out infinite;
}

@keyframes orbit-scene-breathe {
  50% {
    opacity: 0.55;
  }
}

.orbit-scene-card {
  stroke: #9dcee2;
  stroke-opacity: 0.55;
  stroke-width: 1;
}

@media (prefers-reduced-motion: reduce) {
  .orbit-scene-outer-space {
    animation: none;
  }
}
</style>
