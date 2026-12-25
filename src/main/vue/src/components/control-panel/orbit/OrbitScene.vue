<template>
  <div
    ref="scene"
    class="orbit-scene"
    :style="sceneStyle"
    @pointerdown="freeTouch"
    @pointermove="aim"
    @pointerleave="pointer = undefined"
    @pointercancel="pointer = undefined"
  >
    <h2 class="orbit-scene-hidden">{{ title }}</h2>
    <button class="orbit-scene-hidden" @click="emit('launch')" @focus="focused = true" @blur="focused = false">
      {{ callLabel }}
    </button>
    <Starfield ref="stars" twinkle :density="90" :star-size="1.5" />

    <div v-if="g && planet" ref="planetLayer" class="orbit-scene-planet-layer">
      <OrbitScenePlanet :planet="planet" :palette="colors" :options="opts" />
      <svg
        class="orbit-scene-planet-face"
        :width="planet.width"
        :height="planet.height"
        :viewBox="`0 0 ${planet.width} ${planet.height}`"
      >
        <defs>
          <!-- none of the warm light on the planet itself: it would turn it brown -->
          <radialGradient id="orbit-scene-glow-lit" gradientUnits="userSpaceOnUse" :cx="planet.cx" :cy="planet.cy" :r="planet.R * opts.glowLit">
            <stop :offset="0.999 / opts.glowLit" :stop-color="colors.warm" stop-opacity="0" />
            <stop :offset="1 / opts.glowLit" :stop-color="colors.warm" stop-opacity="0.5" />
            <stop :offset="(1 + (opts.glowLit - 1) * 0.3) / opts.glowLit" :stop-color="colors.warm" stop-opacity="0.2" />
            <stop offset="1" :stop-color="colors.warm" stop-opacity="0" />
          </radialGradient>
          <radialGradient id="orbit-scene-core-lit" gradientUnits="userSpaceOnUse" :cx="planet.cx" :cy="planet.cy" :r="planet.R">
            <stop offset="0.8" :stop-color="colors.warmLight" stop-opacity="0" />
            <stop offset="0.95" :stop-color="colors.warmLight" stop-opacity="0.16" />
            <stop offset="1" :stop-color="colors.warmLight" stop-opacity="0.4" />
          </radialGradient>
          <path id="orbit-scene-call" :d="planet.call.path" />
        </defs>
        <g class="orbit-scene-fade orbit-scene-fade--slow" :class="{ 'orbit-scene-fade--on': planetLit }">
          <circle :cx="planet.cx" :cy="planet.cy" :r="planet.R * opts.glowLit" fill="url(#orbit-scene-glow-lit)" />
          <circle :cx="planet.cx" :cy="planet.cy" :r="planet.R" fill="url(#orbit-scene-core-lit)" />
        </g>
        <text
          class="orbit-scene-call"
          :class="{ 'orbit-scene-call--lit': planetLit, 'orbit-scene-call--grown': planetHovered || planetReleased }"
          :fill="colors.call"
          :style="{ '--call-size': `${planet.call.size}px` }"
        >
          <textPath href="#orbit-scene-call" :startOffset="planet.call.offset">
            {{ callLabel.toUpperCase() }}
          </textPath>
        </text>
        <circle
          class="orbit-scene-target orbit-scene-target--fill"
          :cx="planet.cx"
          :cy="planet.cy"
          :r="planet.R"
          @click="launch"
          @pointerdown="pressedBy = $event.pointerType"
          @pointerup="releasePlanet"
          @pointerenter="planetHovered = true"
          @pointerleave="planetHovered = false"
        />
      </svg>
    </div>

    <!-- the orbits' light has a layer of its own: the cards moving over it every frame
         would paint its gradients again, and they shimmer -->
    <svg v-if="g" class="orbit-scene-glows" :viewBox="`0 0 ${g.width} ${g.height}`" aria-hidden="true">
      <defs>
        <!-- a lit orbit's light starts on its line and fades upwards: a gradient shaped like the orbit -->
        <radialGradient
          v-for="(orbit, k) in g.orbits"
          :id="`orbit-scene-orbit-glow-${k}`"
          :key="k"
          gradientUnits="userSpaceOnUse"
          :cx="g.cx"
          :cy="g.cy"
          :r="orbit.glowRadius"
          :gradientTransform="`translate(${g.cx} ${g.cy}) scale(1 ${orbit.b / orbit.a}) translate(${-g.cx} ${-g.cy})`"
        >
          <stop :offset="orbit.glowStart - 0.0001" :stop-color="colors.warm" stop-opacity="0" />
          <stop :offset="orbit.glowStart" :stop-color="colors.warm" stop-opacity="0.32" />
          <stop :offset="orbit.glowStart + (1 - orbit.glowStart) * 0.3" :stop-color="colors.warm" stop-opacity="0.1" />
          <stop offset="1" :stop-color="colors.warm" stop-opacity="0" />
        </radialGradient>
      </defs>
      <g
        v-for="(orbit, k) in g.orbits"
        :key="k"
        :ref="(el) => (glowEls[k] = el as SVGGElement | undefined)"
        class="orbit-scene-fade"
        :class="{ 'orbit-scene-fade--on': isLit(k) }"
      >
        <rect
          :x="-opts.parallax"
          :y="g.cy - orbit.glowRadius * (orbit.b / orbit.a)"
          :width="g.width + opts.parallax * 2"
          :height="orbit.glowRadius * (orbit.b / orbit.a)"
          :fill="`url(#orbit-scene-orbit-glow-${k})`"
        />
      </g>
    </svg>

    <!-- the cards adrift go under the name of outer space, and the orbits' cards use their glows -->
    <svg v-if="g" class="orbit-scene-svg" :viewBox="`0 0 ${g.width} ${g.height}`" aria-hidden="true">
      <defs>
        <radialGradient id="orbit-scene-card-glow">
          <stop offset="0" :stop-color="colors.line" stop-opacity="0.45" />
          <stop offset="1" :stop-color="colors.line" stop-opacity="0" />
        </radialGradient>
        <radialGradient id="orbit-scene-card-glow-lit">
          <stop offset="0" :stop-color="colors.warm" stop-opacity="0.6" />
          <stop offset="1" :stop-color="colors.warm" stop-opacity="0" />
        </radialGradient>
      </defs>
      <g ref="floaterLayer">
        <g
          v-for="(floater, i) in floaters"
          :key="i"
          :ref="(el) => (floater.el = el as SVGGElement | undefined)"
          :opacity="floater.opacity"
          :visibility="i < g.floaters ? 'visible' : 'hidden'"
        >
          <circle
            class="orbit-scene-fade"
            :class="{ 'orbit-scene-fade--on': isLit(outerSpace) }"
            :r="g.floaterHeight * floater.size * 1.6"
            fill="url(#orbit-scene-card-glow-lit)"
          />
          <rect v-bind="cardRect(g.floaterHeight * floater.size)" :fill="floater.color" :stroke="colors.line" class="orbit-scene-card" />
        </g>
      </g>
    </svg>

    <!-- the name of outer space has a layer of its own, moved without being painted again: in
         with the cards, it would be painted every frame a little off the pixel grid, and shimmer.
         A lit name, here and on the orbits, glows from a blurred copy under it: Safari leaves
         out CSS filters on the insides of an SVG, so the glows are SVG filters -->
    <div v-if="g" ref="outerSpaceLayer" class="orbit-scene-layer">
      <svg class="orbit-scene-svg" :viewBox="`0 0 ${g.width} ${g.height}`" aria-hidden="true">
        <defs>
          <path id="orbit-scene-outer-space" :d="g.outerSpace.path" />
          <!-- a tight glow and a wide faint one -->
          <filter id="orbit-scene-outer-space-glow" x="-10%" y="-100%" width="120%" height="300%">
            <feGaussianBlur stdDeviation="2" result="near" />
            <feGaussianBlur stdDeviation="8" />
            <feComponentTransfer result="far">
              <feFuncA type="linear" slope="0.67" />
            </feComponentTransfer>
            <feMerge>
              <feMergeNode in="far" />
              <feMergeNode in="near" />
            </feMerge>
          </filter>
        </defs>
        <text
          class="orbit-scene-outer-space orbit-scene-fade"
          :class="{ 'orbit-scene-fade--on': isLit(outerSpace) }"
          :font-size="g.outerSpace.size"
          :fill="colors.warm"
          fill-opacity="0.9"
          filter="url(#orbit-scene-outer-space-glow)"
        >
          <textPath href="#orbit-scene-outer-space" :startOffset="g.outerSpace.offset">
            {{ outerSpaceLabel.toUpperCase() }}
          </textPath>
        </text>
        <text class="orbit-scene-outer-space" :font-size="g.outerSpace.size" :style="outerSpaceStyle">
          <textPath href="#orbit-scene-outer-space" :startOffset="g.outerSpace.offset">
            {{ outerSpaceLabel.toUpperCase() }}
          </textPath>
        </text>
      </svg>
    </div>

    <svg v-if="g" class="orbit-scene-svg" :viewBox="`0 0 ${g.width} ${g.height}`" aria-hidden="true">
      <defs>
        <path v-for="(orbit, k) in g.orbits" :id="`orbit-scene-orbit-${k}`" :key="k" :d="orbit.path" />
        <filter id="orbit-scene-label-glow" x="-10%" y="-100%" width="120%" height="300%">
          <feGaussianBlur stdDeviation="2" />
        </filter>
      </defs>

      <!-- each orbit's parts under the cards and over them, moved together by the parallax -->
      <g
        v-for="(orbit, k) in g.orbits"
        :key="k"
        :ref="(el) => (underEls[k] = el as SVGGElement | undefined)"
      >
        <path
          class="orbit-scene-orbit"
          :d="orbit.path"
          :style="{ stroke: isLit(k) ? colors.warmPale : colors.line, strokeOpacity: isLit(k) ? 0.9 : orbit.fade * 0.5 }"
        />
      </g>
      <g
        v-for="(orbiter, i) in orbiters"
        :key="i"
        :ref="(el) => (orbiter.el = el as SVGGElement | undefined)"
      >
        <circle :r="g.orbits[orbiter.orbit].cardHeight * 1.1" fill="url(#orbit-scene-card-glow)" />
        <circle
          class="orbit-scene-fade"
          :class="{ 'orbit-scene-fade--on': isLit(orbiter.orbit) }"
          :r="g.orbits[orbiter.orbit].cardHeight * 1.5"
          fill="url(#orbit-scene-card-glow-lit)"
        />
        <rect v-bind="cardRect(g.orbits[orbiter.orbit].cardHeight)" :fill="orbiter.color" :stroke="colors.line" class="orbit-scene-card" />
      </g>
      <g
        v-for="(orbit, k) in g.orbits"
        :key="k"
        :ref="(el) => (overEls[k] = el as SVGGElement | undefined)"
      >
        <text
          class="orbit-scene-label orbit-scene-fade"
          :class="{ 'orbit-scene-fade--on': isLit(k) }"
          :font-size="orbit.labelSize"
          :dy="-orbit.labelSize * 0.45"
          :fill="colors.warm"
          fill-opacity="0.9"
          filter="url(#orbit-scene-label-glow)"
        >
          <textPath :href="`#orbit-scene-orbit-${k}`" :startOffset="orbit.labelOffset">{{ orbit.name }}</textPath>
        </text>
        <text
          class="orbit-scene-label"
          :font-size="orbit.labelSize"
          :dy="-orbit.labelSize * 0.45"
          :style="labelStyle(k, orbit.fade)"
        >
          <textPath :href="`#orbit-scene-orbit-${k}`" :startOffset="orbit.labelOffset">{{ orbit.name }}</textPath>
        </text>
        <path
          v-if="k === g.orbits.length - 1"
          class="orbit-scene-target orbit-scene-target--fill"
          :d="g.outerSpace.hit"
          @pointerenter="hoverOrbit(outerSpace, true)"
          @pointerleave="hoverOrbit(outerSpace, false)"
          @click.stop="pick(outerSpace)"
        />
        <!-- as wide as the gap to the next orbit up, so the bands never overlap -->
        <path
          class="orbit-scene-target orbit-scene-target--stroke"
          :d="orbit.path"
          :stroke-width="orbit.gap"
          @pointerenter="hoverOrbit(k, true)"
          @pointerleave="hoverOrbit(k, false)"
          @click.stop="pick(k)"
        />
      </g>
    </svg>

    <!-- in front of it all, letting the pointer through to the orbits behind her -->
    <div v-if="g" ref="stacyLayer" class="orbit-scene-layer">
      <OrbitSceneStacy :stacy="g.stacy" :palette="colors" :scene="g" :home="stacyHome" :pointer="scenePointer" />
    </div>
  </div>
</template>

<script setup lang="ts">
import Starfield from '@/components/common/Starfield.vue'
import OrbitScenePlanet from '@/components/control-panel/orbit/OrbitScenePlanet.vue'
import OrbitSceneStacy from '@/components/control-panel/orbit/OrbitSceneStacy.vue'
import {
  buildGeometry,
  cardRect,
  DEFAULT_OPTIONS,
  DEFAULT_PALETTE,
  type Geometry,
  orbitDepth,
  type OrbitSceneOptions,
  type OrbitScenePalette,
  orbitTopAt,
  type Point,
} from '@/components/control-panel/orbit/orbit-scene.ts'
import { learningStageArray } from '@/features/flashcards/flashcard-stages.ts'
import { type ComponentPublicInstance, computed, onMounted, onUnmounted, ref, watch } from 'vue'

const props = withDefaults(
  defineProps<{
    /** The orbits' names, nearest first */
    stages?: string[]
    /** Read out to screen readers in place of the scene */
    title?: string
    /** What a click on the planet does, written above its rim */
    callLabel?: string
    outerSpaceLabel?: string
    /** Lights the planet up from outside, e.g. while the control it stands for is hovered */
    lit?: boolean
    /** Colours to change; the rest keep their defaults */
    palette?: Partial<OrbitScenePalette>
    /** Layout and motion to change; the rest keep their defaults */
    options?: Partial<OrbitSceneOptions>
  }>(),
  {
    stages: () => learningStageArray.map((stage) => stage.displayName),
    title: 'No flashcard sets yet. Create one to start your journey.',
    callLabel: 'Create a new flashcard set',
    outerSpaceLabel: 'Outer space',
    lit: false,
    palette: () => ({}),
    options: () => ({}),
  },
)

const emit = defineEmits<{
  /** The planet was clicked or tapped */
  launch: []
}>()

const colors = computed<OrbitScenePalette>(() => ({ ...DEFAULT_PALETTE, ...props.palette }))
const opts = computed<OrbitSceneOptions>(() => ({ ...DEFAULT_OPTIONS, ...props.options }))

const scene = ref<HTMLElement>()
const stars = ref<ComponentPublicInstance>()
const planetLayer = ref<HTMLElement>()
const floaterLayer = ref<SVGGElement>()
const outerSpaceLayer = ref<HTMLElement>()
const stacyLayer = ref<HTMLElement>()
const underEls: (SVGGElement | undefined)[] = []
const glowEls: (SVGGElement | undefined)[] = []
const overEls: (SVGGElement | undefined)[] = []

const width = ref(0)
const height = ref(0)
// the planet is kept from the geometry before whenever it comes out the same
const g = computed<Geometry | undefined>((previous) =>
  buildGeometry(width.value, height.value, props.stages, opts.value, previous),
)
const planet = computed(() => g.value?.planet)

const sceneStyle = computed(() => ({
  background: `linear-gradient(to bottom, ${colors.value.sky} 0%, ${colors.value.sky} 50%, ${colors.value.horizon} 100%)`,
  '--starfield--star--color': colors.value.stars,
}))

// Orbits light up while the mouse or a finger is on them. A click or a tap keeps one lit
// until the next click: on it, it goes out; on another orbit, the light moves there.
const outerSpace = props.stages.length
const hoveredOrbit = ref<number | null>(null)
const pickedOrbit = ref<number | null>(null)

function isLit(k: number): boolean {
  return hoveredOrbit.value === k || pickedOrbit.value === k
}

// a touch is held by what it started on: let go of it, so that a finger swiping
// through the scene enters and leaves the planet and the orbits as the mouse does
function freeTouch(event: PointerEvent) {
  const target = event.target as Element
  if (target.hasPointerCapture(event.pointerId)) target.releasePointerCapture(event.pointerId)
}

function hoverOrbit(k: number, on: boolean) {
  if (on) hoveredOrbit.value = k
  else if (hoveredOrbit.value === k) hoveredOrbit.value = null
}

function pick(k: number) {
  pickedOrbit.value = pickedOrbit.value === k ? null : k
}

// the orbits' own clicks stop before they reach the document
function letGo() {
  pickedOrbit.value = null
}

function labelStyle(k: number, fade: number) {
  const on = isLit(k)
  return {
    fill: on ? colors.value.warmPale : colors.value.line,
    fillOpacity: on ? 1 : fade * 0.85,
  }
}

const outerSpaceStyle = computed(() => {
  const on = isLit(outerSpace)
  return {
    fill: on ? colors.value.warmLight : colors.value.outerSpace,
    fillOpacity: on ? 0.85 : 0.2,
  }
})

const planetHovered = ref(false)
const planetReleased = ref(false)
const focused = ref(false)
const planetLit = computed(() => planetHovered.value || planetReleased.value || focused.value || props.lit)

// a finger lifted off the planet leaves it lit a moment longer, and the launch waits
// for the glow to show
const TAP_GLOW_MS = 700
const TAP_LAUNCH_DELAY_MS = 350
const reducedMotion = window.matchMedia('(prefers-reduced-motion: reduce)')
let pressedBy = ''
let glowTimer = 0
let launchTimer = 0

function releasePlanet(event: PointerEvent) {
  if (event.pointerType === 'mouse') return
  clearTimeout(glowTimer)
  planetReleased.value = true
  glowTimer = window.setTimeout(() => (planetReleased.value = false), TAP_GLOW_MS)
}

function launch() {
  clearTimeout(launchTimer)
  if (pressedBy === 'mouse' || reducedMotion.matches) emit('launch')
  else launchTimer = window.setTimeout(() => emit('launch'), TAP_LAUNCH_DELAY_MS)
}

interface Orbiter {
  orbit: number
  angle: number
  turn: number
  spin: number
  color: string
  el?: SVGGElement
}

/** x is a share of the width, y a share of the room above the last orbit at that x */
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

const between = ([min, max]: [number, number]) => min + Math.random() * (max - min)
const eitherWay = () => (Math.random() < 0.5 ? -1 : 1)
const randomColor = () => colors.value.cards[Math.floor(Math.random() * colors.value.cards.length)]

// the longer orbits further out carry a few more cards
const orbiters: Orbiter[] = props.stages.flatMap((_, orbit) => {
  const count = 7 + orbit
  return Array.from({ length: count }, (_, j) => ({
    orbit,
    angle: ((j + Math.random() * 0.7) / count) * 2 * Math.PI,
    turn: Math.random() * 360,
    spin: eitherWay() * between(opts.value.spin),
    color: randomColor(),
  }))
})

const floaters: Floater[] = Array.from({ length: opts.value.floaters }, (_, i) => ({
  x: (i + Math.random() * 0.8) / opts.value.floaters,
  y: between([0.1, 0.85]),
  drift: between([0.004, 0.012]),
  spin: eitherWay() * between([4, 16]),
  turn: Math.random() * 360,
  bob: Math.random() * 2 * Math.PI,
  size: between([0.6, 1.2]),
  opacity: between([0.35, 0.75]),
  color: randomColor(),
}))

// the pointer against the scene's centre, -1..1 each way, and the view easing after it,
// back to the centre once the pointer is gone
const pointer = ref<Point>()
const view = { x: 0, y: 0 }

function aim(event: PointerEvent) {
  if (!scene.value) return
  const box = scene.value.getBoundingClientRect()
  pointer.value = {
    x: ((event.clientX - box.left) / box.width) * 2 - 1,
    y: ((event.clientY - box.top) / box.height) * 2 - 1,
  }
}

const orbitShifts = computed(() => {
  const { parallax, depth } = opts.value
  return props.stages.map(
    (_, k) => parallax * (depth.nearOrbit + (depth.farOrbit - depth.nearOrbit) * orbitDepth(k, props.stages.length)),
  )
})

const scenePointer = computed<Point | undefined>(() => {
  if (!g.value || !pointer.value) return undefined
  return {
    x: ((pointer.value.x + 1) / 2) * g.value.width,
    y: ((pointer.value.y + 1) / 2) * g.value.height,
  }
})

// where Stacy rests once the view has caught up with the pointer
const stacyHome = computed<Point>(() => {
  const by = opts.value.parallax * opts.value.depth.stacy
  return {
    x: (g.value?.stacy.x ?? 0) - (pointer.value?.x ?? 0) * by,
    y: (g.value?.stacy.y ?? 0) - (pointer.value?.y ?? 0) * by,
  }
})

// layers go against the pointer, as if the eye moved with it
function shift(by: number): string {
  return `translate(${(-view.x * by).toFixed(2)} ${(-view.y * by).toFixed(2)})`
}

// html layers move without being painted again
function move(el: HTMLElement | undefined, by: number) {
  el?.style.setProperty('transform', `translate(${(-view.x * by).toFixed(2)}px, ${(-view.y * by).toFixed(2)}px)`)
}

function drawLayers() {
  const { parallax, depth } = opts.value
  move(stars.value?.$el as HTMLElement | undefined, parallax * depth.stars)
  move(planetLayer.value, parallax)
  floaterLayer.value?.setAttribute('transform', shift(parallax * depth.floaters))
  move(outerSpaceLayer.value, parallax * depth.outerSpace)
  move(stacyLayer.value, parallax * depth.stacy)
  orbitShifts.value.forEach((by, k) => {
    underEls[k]?.setAttribute('transform', shift(by))
    glowEls[k]?.setAttribute('transform', shift(by))
    overEls[k]?.setAttribute('transform', shift(by))
  })
}

function drawOrbiter(geometry: Geometry, o: Orbiter) {
  if (!o.el) return
  const orbit = geometry.orbits[o.orbit]
  const by = orbitShifts.value[o.orbit]
  const x = geometry.cx + orbit.a * Math.cos(o.angle) - view.x * by
  const y = geometry.cy - orbit.b * Math.sin(o.angle) - view.y * by
  const heading = (Math.atan2(orbit.b * Math.cos(o.angle), orbit.a * Math.sin(o.angle)) * 180) / Math.PI
  o.el.setAttribute('transform', `translate(${x.toFixed(1)} ${y.toFixed(1)}) rotate(${(heading + o.turn).toFixed(1)})`)
}

// the top of the last orbit at x, or the panel's bottom where it has come down already
function lastOrbitAt(geometry: Geometry, x: number): number {
  const last = geometry.orbits[geometry.orbits.length - 1]
  return orbitTopAt(geometry.cx, geometry.cy, geometry.height, last, x)
}

function drawFloater(geometry: Geometry, f: Floater, now: number) {
  if (!f.el) return
  const x = -20 + f.x * (geometry.width + 40)
  const top = opts.value.margin
  const bottom = Math.min(geometry.height, lastOrbitAt(geometry, x)) - geometry.floaterHeight * 2
  const y = top + f.y * Math.max(0, bottom - top) + Math.sin(now / 1600 + f.bob) * 4
  f.el.setAttribute('transform', `translate(${x.toFixed(1)} ${y.toFixed(1)}) rotate(${f.turn.toFixed(1)})`)
}

let frame = 0
let last = 0
const drawn = { x: NaN, y: NaN }

// eases towards the target and lands on it once less than a hundredth of a pixel is left
function settle(from: number, to: number, ease: number): number {
  const next = from + (to - from) * ease
  return Math.abs(to - next) * opts.value.parallax < 0.01 ? to : next
}

function tick(now: number) {
  frame = requestAnimationFrame(tick)
  const geometry = g.value
  if (!geometry) return
  // a hidden tab stops the frames: carry on from where it was, not with a leap
  const dt = Math.min(0.1, (now - (last || now)) / 1000)
  last = now
  const ease = 1 - Math.exp(-dt * 3)
  view.x = settle(view.x, pointer.value?.x ?? 0, ease)
  view.y = settle(view.y, pointer.value?.y ?? 0, ease)
  // a view at rest leaves the layers be: nothing of them is painted again
  if (view.x !== drawn.x || view.y !== drawn.y) {
    drawLayers()
    drawn.x = view.x
    drawn.y = view.y
  }
  for (const o of orbiters) {
    o.angle = (o.angle - geometry.orbits[o.orbit].speed * dt) % (2 * Math.PI)
    o.turn = (o.turn + o.spin * dt) % 360
    drawOrbiter(geometry, o)
  }
  for (const f of floaters) {
    f.x += f.drift * dt
    if (f.x > 1) {
      f.x -= 1
      f.y = between([0.1, 0.85])
    }
    f.turn = (f.turn + f.spin * dt) % 360
    drawFloater(geometry, f, now)
  }
}

// a new size moves everything: put it in place at once, even without motion
watch(
  g,
  (geometry) => {
    if (!geometry) return
    drawn.x = NaN
    orbiters.forEach((o) => drawOrbiter(geometry, o))
    floaters.forEach((f) => drawFloater(geometry, f, 0))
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
  document.addEventListener('click', letGo)
})

onUnmounted(() => {
  cancelAnimationFrame(frame)
  clearTimeout(glowTimer)
  clearTimeout(launchTimer)
  resizeObserver.disconnect()
  document.removeEventListener('click', letGo)
})
</script>

<style scoped>
.orbit-scene {
  position: relative;
  width: 100%;
  height: 100%;
  min-height: 360px;
  overflow: hidden;
  isolation: isolate;
  /* a finger drags the scene around, as a mouse does by hovering; pinching still zooms */
  touch-action: pinch-zoom;
  -webkit-user-select: none;
  user-select: none;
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

.orbit-scene-planet-layer {
  position: absolute;
  inset: 0;
  pointer-events: none;
  will-change: transform;
}

.orbit-scene-glows,
.orbit-scene-svg,
.orbit-scene-layer {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  overflow: visible;
  z-index: 1;
  pointer-events: none;
}

.orbit-scene-planet-face {
  position: absolute;
  top: 0;
  left: 0;
  overflow: visible;
}

.orbit-scene-glows,
.orbit-scene-layer {
  will-change: transform;
}

.orbit-scene-target {
  fill: transparent;
  stroke: transparent;
  cursor: pointer;
}

.orbit-scene-target--fill {
  pointer-events: fill;
}

.orbit-scene-target--stroke {
  fill: none;
  pointer-events: stroke;
}

/* hidden once faded out, so the glows of every card aren't painted at nothing each frame */
.orbit-scene-fade {
  opacity: 0;
  visibility: hidden;
  transition:
    opacity 0.4s ease,
    visibility 0.4s;
}

.orbit-scene-fade--on {
  opacity: 1;
  visibility: visible;
}

/* the planet's light comes as slowly as its call grows */
.orbit-scene-fade--slow {
  transition-duration: 0.6s;
}

.orbit-scene-call {
  fill-opacity: 0.7;
  font-family: var(--button--font-family);
  font-weight: 700;
  font-size: var(--call-size);
  letter-spacing: 0.2em;
  text-anchor: middle;
  transition:
    fill-opacity 0.6s ease,
    font-size 0.6s ease;
}

.orbit-scene-call--lit {
  fill-opacity: 1;
}

/* it grows in place: its arc stays put and the letters widen along it */
.orbit-scene-call--grown {
  font-size: calc(var(--call-size) * 1.15);
}

.orbit-scene-orbit {
  fill: none;
  stroke-width: 1;
  stroke-dasharray: 3 6;
}

/* the glows under the names fade as the other glows do */
.orbit-scene-orbit,
.orbit-scene-label:not(.orbit-scene-fade),
.orbit-scene-outer-space:not(.orbit-scene-fade) {
  transition:
    stroke 0.4s ease,
    stroke-opacity 0.4s ease,
    fill 0.4s ease,
    fill-opacity 0.4s ease;
}

.orbit-scene-label {
  font-family: var(--button--font-family);
  font-weight: 700;
  letter-spacing: 0.18em;
}

.orbit-scene-outer-space {
  font-family: var(--main--font-family);
  font-weight: 800;
  letter-spacing: 0.16em;
  text-anchor: middle;
}

.orbit-scene-card {
  stroke-opacity: 0.55;
  stroke-width: 1;
}
</style>
