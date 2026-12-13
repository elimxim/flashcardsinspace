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
    <!-- the planet is under everything in orbit. The parallax moves its layer whole -->
    <div v-if="geometry" ref="planetLayer" class="orbit-scene-planet-layer">
      <!-- drawn once: its craters are never painted again -->
      <svg
        class="orbit-scene-planet-surface"
        :viewBox="`0 0 ${geometry.width} ${geometry.height}`"
      >
        <defs>
          <!-- the light it sheds, fading out far into space -->
          <radialGradient
            id="orbit-scene-glow-planet"
            gradientUnits="userSpaceOnUse"
            :cx="geometry.cx"
            :cy="geometry.cy"
            :r="geometry.R * GLOW"
          >
            <stop :offset="1 / GLOW" :stop-color="PLANET.glow" stop-opacity="0.32" />
            <stop :offset="(1 + (GLOW - 1) * 0.35) / GLOW" :stop-color="PLANET.glow" stop-opacity="0.1" />
            <stop offset="1" :stop-color="PLANET.glow" stop-opacity="0" />
          </radialGradient>
          <!-- the face turned to the Sun, which is behind the eye: brightest where it faces
               us, dimmer towards the rim, where it turns away -->
          <radialGradient
            id="orbit-scene-planet"
            gradientUnits="userSpaceOnUse"
            :cx="geometry.cx"
            :cy="geometry.cy"
            :r="geometry.R"
          >
            <stop offset="0.55" :stop-color="PLANET.lit" />
            <stop offset="1" :stop-color="PLANET.rim" />
          </radialGradient>
          <!-- A crater is a hollow lit from the left: its wall nearest the Sun lies in
               shadow, the far one catches the light. Craters turn with the curve of the
               planet, so the light falls on each from its own angle: one gradient for each
               of a few turns, the nearest one serving. -->
          <linearGradient
            v-for="(light, b) in CRATER_LIGHTS"
            :id="`orbit-scene-crater-${b}`"
            :key="`crater-light-${b}`"
            :x1="0.5 + 0.5 * light.x"
            :y1="0.5 + 0.5 * light.y"
            :x2="0.5 - 0.5 * light.x"
            :y2="0.5 - 0.5 * light.y"
          >
            <stop offset="0" :stop-color="PLANET.night" stop-opacity="0.45" />
            <stop offset="0.5" :stop-color="PLANET.night" stop-opacity="0.12" />
            <stop offset="0.75" :stop-color="PLANET.shine" stop-opacity="0" />
            <stop offset="1" :stop-color="PLANET.shine" stop-opacity="0.25" />
          </linearGradient>
          <!-- Moon dust: broad, soft seas of darker dust, flattened along the planet's
               latitudes as it curves away, and a fine grain over all of it -->
          <clipPath id="orbit-scene-planet-clip">
            <circle :cx="geometry.cx" :cy="geometry.cy" :r="geometry.R" />
          </clipPath>
          <filter id="orbit-scene-seas" x="0" y="0" width="1" height="1" color-interpolation-filters="sRGB">
            <feTurbulence
              type="fractalNoise"
              :baseFrequency="`${DUST.seas / geometry.R} ${(DUST.seas * 2.2) / geometry.R}`"
              numOctaves="4"
              :seed="DUST.seed"
            />
            <feColorMatrix
              type="matrix"
              :values="`0 0 0 0 ${DUST.sea[0]}  0 0 0 0 ${DUST.sea[1]}  0 0 0 0 ${DUST.sea[2]}  4 0 0 0 -1.7`"
            />
          </filter>
          <filter id="orbit-scene-grain" x="0" y="0" width="1" height="1" color-interpolation-filters="sRGB">
            <feTurbulence type="fractalNoise" baseFrequency="0.8 1.6" numOctaves="2" :seed="DUST.seed + 1" />
            <feColorMatrix type="matrix" values="0 0 0 0 1  0 0 0 0 1  0 0 0 0 1  0 0 0 -2.2 1.25" />
          </filter>
          <!-- darker towards the edge, where the ball turns away -->
          <radialGradient
            id="orbit-scene-limb"
            gradientUnits="userSpaceOnUse"
            :cx="geometry.cx"
            :cy="geometry.cy"
            :r="geometry.R"
          >
            <stop offset="0.9" :stop-color="PLANET.night" stop-opacity="0" />
            <stop offset="1" :stop-color="PLANET.night" stop-opacity="0.25" />
          </radialGradient>
        </defs>
        <circle
          :cx="geometry.cx"
          :cy="geometry.cy"
          :r="geometry.R * GLOW"
          fill="url(#orbit-scene-glow-planet)"
        />
        <circle
          :cx="geometry.cx"
          :cy="geometry.cy"
          :r="geometry.R"
          fill="url(#orbit-scene-planet)"
        />
        <g clip-path="url(#orbit-scene-planet-clip)">
          <rect v-bind="dustBox(geometry)" :opacity="DUST.seaOpacity" filter="url(#orbit-scene-seas)" />
          <rect v-bind="dustBox(geometry)" :opacity="DUST.grainOpacity" filter="url(#orbit-scene-grain)" />
        </g>
        <ellipse
          v-for="(crater, i) in geometry.craters"
          :key="`crater-${i}`"
          :rx="crater.rx"
          :ry="crater.ry"
          :transform="`translate(${crater.x} ${crater.y}) rotate(${crater.turn})`"
          :fill="`url(#orbit-scene-crater-${crater.light})`"
        />
        <circle
          :cx="geometry.cx"
          :cy="geometry.cy"
          :r="geometry.R"
          fill="url(#orbit-scene-limb)"
        />
      </svg>
      <!-- what changes: the light on hover, the call, and the planet to click -->
      <svg class="orbit-scene-planet-face" :viewBox="`0 0 ${geometry.width} ${geometry.height}`">
        <defs>
          <radialGradient
            id="orbit-scene-glow-lit"
            gradientUnits="userSpaceOnUse"
            :cx="geometry.cx"
            :cy="geometry.cy"
            :r="geometry.R * GLOW_LIT"
          >
            <!-- none on the planet itself: the warm light would turn it brown -->
            <stop :offset="0.999 / GLOW_LIT" :stop-color="ORBIT_GLOW" stop-opacity="0" />
            <stop :offset="1 / GLOW_LIT" :stop-color="ORBIT_GLOW" stop-opacity="0.5" />
            <stop
              :offset="(1 + (GLOW_LIT - 1) * 0.3) / GLOW_LIT"
              :stop-color="ORBIT_GLOW"
              stop-opacity="0.2"
            />
            <stop offset="1" :stop-color="ORBIT_GLOW" stop-opacity="0" />
          </radialGradient>
          <!-- and the same light inside the rim, brightest at the edge -->
          <radialGradient
            id="orbit-scene-core-lit"
            gradientUnits="userSpaceOnUse"
            :cx="geometry.cx"
            :cy="geometry.cy"
            :r="geometry.R"
          >
            <stop offset="0.8" :stop-color="PLANET.inner" stop-opacity="0" />
            <stop offset="0.95" :stop-color="PLANET.inner" stop-opacity="0.16" />
            <stop offset="1" :stop-color="PLANET.inner" stop-opacity="0.4" />
          </radialGradient>
          <path id="orbit-scene-call" :d="geometry.call.path" />
        </defs>
        <circle
          class="orbit-scene-lit"
          :cx="geometry.cx"
          :cy="geometry.cy"
          :r="geometry.R * GLOW_LIT"
          fill="url(#orbit-scene-glow-lit)"
        />
        <circle
          class="orbit-scene-lit"
          :cx="geometry.cx"
          :cy="geometry.cy"
          :r="geometry.R"
          fill="url(#orbit-scene-core-lit)"
        />
        <!-- what a click on the planet does, just above its rim -->
        <text
          class="orbit-scene-call"
          :class="{ 'orbit-scene-call--grown': planetHovered || planetPressed }"
          :style="{ '--call-size': `${geometry.call.size}px` }">
          <textPath href="#orbit-scene-call" :startOffset="geometry.call.offset">
            CREATE A NEW FLASHCARD SET
          </textPath>
        </text>
        <circle
          class="orbit-scene-planet"
          :cx="geometry.cx"
          :cy="geometry.cy"
          :r="geometry.R"
          fill="transparent"
          @click="startJourney"
          @pointerdown="pressPlanet"
          @pointerup="releasePlanet"
          @pointercancel="releasePlanet"
          @pointerenter="hoverPlanet($event, true)"
          @pointerleave="hoverPlanet($event, false)"
        />
      </svg>
    </div>
    <svg
      v-if="geometry"
      class="orbit-scene-svg"
      :viewBox="`0 0 ${geometry.width} ${geometry.height}`"
      aria-hidden="true"
    >
      <defs>
        <radialGradient id="orbit-scene-glow">
          <stop offset="0%" stop-color="#9dcee2" stop-opacity="0.45" />
          <stop offset="100%" stop-color="#9dcee2" stop-opacity="0" />
        </radialGradient>
        <radialGradient id="orbit-scene-glow-warm">
          <stop offset="0%" :stop-color="ORBIT_GLOW" stop-opacity="0.6" />
          <stop offset="100%" :stop-color="ORBIT_GLOW" stop-opacity="0" />
        </radialGradient>
        <!-- an orbit's light rises from its line and fades out upwards: a gradient shaped
             like the orbit, starting on it -->
        <radialGradient
          v-for="(orbit, k) in geometry.orbits"
          :id="`orbit-scene-orbit-glow-${k}`"
          :key="`glow-${k}`"
          gradientUnits="userSpaceOnUse"
          :cx="geometry.cx"
          :cy="geometry.cy"
          :r="orbit.a + (orbit.glow * orbit.a) / orbit.b"
          :gradientTransform="`translate(${geometry.cx} ${geometry.cy}) scale(1 ${orbit.b / orbit.a}) translate(${-geometry.cx} ${-geometry.cy})`"
        >
          <stop :offset="orbitGlowStart(orbit) - 0.0001" :stop-color="ORBIT_GLOW" stop-opacity="0" />
          <stop :offset="orbitGlowStart(orbit)" :stop-color="ORBIT_GLOW" stop-opacity="0.32" />
          <stop :offset="orbitGlowStart(orbit) + (1 - orbitGlowStart(orbit)) * 0.3" :stop-color="ORBIT_GLOW" stop-opacity="0.1" />
          <stop offset="1" :stop-color="ORBIT_GLOW" stop-opacity="0" />
        </radialGradient>
        <path
          v-for="(orbit, k) in geometry.orbits"
          :id="`orbit-scene-orbit-${k}`"
          :key="`def-${k}`"
          :d="orbit.path"
        />
        <path id="orbit-scene-outer-space" :d="geometry.outerSpace.path" />
      </defs>

      <g ref="floaterLayer">
        <g
          v-for="(floater, i) in floaters"
          :key="`floater-${i}`"
          :ref="(el) => (floater.el = el as SVGGElement | undefined)"
          :opacity="floater.opacity"
          :visibility="i < geometry.floaters ? 'visible' : 'hidden'"
        >
          <circle
            class="orbit-scene-card-glow"
            :class="{ 'orbit-scene-card-glow--on': isLit(OUTER_SPACE) }"
            :r="geometry.floaterHeight * floater.size * 1.6"
            fill="url(#orbit-scene-glow-warm)"
          />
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
        <text
          class="orbit-scene-outer-space"
          :class="{ 'orbit-scene-outer-space--on': isLit(OUTER_SPACE) }"
          :font-size="geometry.outerSpace.size"
        >
          <textPath href="#orbit-scene-outer-space" :startOffset="geometry.outerSpace.offset">
            OUTER SPACE
          </textPath>
        </text>
      </g>

      <rect
        v-for="(orbit, k) in geometry.orbits"
        :key="`orbit-glow-${k}`"
        :ref="(el) => (glowEls[k] = el as SVGRectElement | undefined)"
        class="orbit-scene-orbit-glow"
        :class="{ 'orbit-scene-orbit-glow--on': isLit(k) }"
        :x="-PARALLAX"
        :y="geometry.cy - orbit.b - orbit.glow"
        :width="geometry.width + PARALLAX * 2"
        :height="orbit.b + orbit.glow"
        :fill="`url(#orbit-scene-orbit-glow-${k})`"
      />
      <path
        v-for="(orbit, k) in geometry.orbits"
        :key="`orbit-${k}`"
        :ref="(el) => (orbitEls[k] = el as SVGPathElement | undefined)"
        class="orbit-scene-orbit"
        :class="{ 'orbit-scene-orbit--on': isLit(k) }"
        :d="orbit.path"
        :style="{ '--orbit-opacity': orbit.fade * 0.5 }"
      />
      <g
        v-for="(orbiter, i) in orbiters"
        :key="`card-${i}`"
        :ref="(el) => (orbiter.el = el as SVGGElement | undefined)"
      >
        <circle :r="cardHeightOn(orbiter) * 1.1" fill="url(#orbit-scene-glow)" />
        <circle
          class="orbit-scene-card-glow"
          :class="{ 'orbit-scene-card-glow--on': isLit(orbiter.orbit) }"
          :r="cardHeightOn(orbiter) * 1.5"
          fill="url(#orbit-scene-glow-warm)"
        />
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
        :class="{ 'orbit-scene-label--on': isLit(k) }"
        :font-size="orbit.labelSize"
        :style="{ '--label-opacity': orbit.fade * 0.85 }"
        :dy="-orbit.labelSize * 0.45"
      >
        <textPath :href="`#orbit-scene-orbit-${k}`" :startOffset="orbit.labelOffset">
          {{ orbit.name }}
        </textPath>
      </text>
      <!-- outer space is lit like an orbit: all the dark above the last one -->
      <path
        ref="outerSpaceHit"
        class="orbit-scene-outer-space-hit"
        :d="geometry.outerSpace.hit"
        @pointerenter="hoverOrbit($event, OUTER_SPACE, true)"
        @pointerleave="hoverOrbit($event, OUTER_SPACE, false)"
        @click.stop="pick(OUTER_SPACE)"
      />
      <!-- on top of everything, a band along each orbit to point at or tap: as wide as the
           gap to the next orbit, so the bands never overlap -->
      <path
        v-for="(orbit, k) in geometry.orbits"
        :key="`orbit-hit-${k}`"
        :ref="(el) => (hitEls[k] = el as SVGPathElement | undefined)"
        class="orbit-scene-orbit-hit"
        :d="orbit.path"
        :stroke-width="orbit.gap"
        @pointerenter="hoverOrbit($event, k, true)"
        @pointerleave="hoverOrbit($event, k, false)"
        @click.stop="pick(k)"
      />
    </svg>
  </div>
</template>

<script setup lang="ts">
import Starfield from '@/components/common/Starfield.vue'
import { learningStageArray } from '@/core-logic/stage-logic.ts'
import { useToggleStore } from '@/stores/toggle-store.ts'
import { mulberry32 } from '@/utils/utils.ts'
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

// The planet: scattered with craters, its face turned to the Sun. Its colours: where it
// faces us and towards its rim, the shadow in its craters and at its very edge, the light
// on the far walls of its craters, and the light it sheds into space.
const PLANET = {
  lit: '#64728f',
  rim: '#333d57',
  night: '#0a0e1a',
  shine: '#c9d0e0',
  // its light inside the rim, when it is lit: a bright orange, so it doesn't turn brown
  inner: '#ffb870',
  glow: '#6aa8ff',
}

// The dust on its face, like the Moon's: the colour of its darker seas, how many across
// the planet, how much they show, and how much a fine light grain shows over all of it.
// Drawn once, so its filters cost nothing while the scene moves.
const DUST = {
  sea: [0.14, 0.16, 0.22],
  seas: 1.4,
  seaOpacity: 0.6,
  grainOpacity: 0.12,
  seed: 7,
}

// the part of the planet the dust needs to cover: what the panel can show of it, with the
// parallax's reach to spare
function dustBox(g: Geometry) {
  const x = Math.max(g.cx - g.R, -PARALLAX)
  const y = g.cy - g.R
  return {
    x,
    y,
    width: Math.min(g.cx + g.R, g.width + PARALLAX) - x,
    height: Math.min(g.cy + g.R, g.height + PARALLAX) - y,
  }
}

// Craters, scattered at random over the whole planet: how many, how wide the biggest are
// (in planet radii), and the seed of their scatter. Most are small, a few are big.
const CRATERS = { count: 900, size: 0.09, seed: 11 }

// the Sun, a little to the left of the eye, as each crater turned with the curve of the planet sees it
const LIGHT = { x: -0.87, y: -0.5 }
const CRATER_TURNS = 24
const CRATER_LIGHTS = Array.from({ length: CRATER_TURNS }, (_, b) => {
  const turn = (b * 2 * Math.PI) / CRATER_TURNS
  return {
    x: Math.cos(-turn) * LIGHT.x - Math.sin(-turn) * LIGHT.y,
    y: Math.sin(-turn) * LIGHT.x + Math.cos(-turn) * LIGHT.y,
  }
})

interface Spot {
  x: number
  y: number
  // across the curve and along it, foreshortened as the ball turns away
  rx: number
  ry: number
  // degrees, so the foreshortened side points to the ball's centre
  turn: number
}

// A spot on the ball's surface where its normal points (nx, ny, nz), d across: seen face
// on, it shows as an ellipse squashed towards the centre by how much it faces away.
function spotOn(cx: number, cy: number, R: number, nx: number, ny: number, nz: number, d: number) {
  const x = cx + nx * R
  const y = cy - ny * R
  const turn = Math.atan2(-nx, -ny)
  return { x, y, rx: d / 2, ry: Math.max(0.08, nz) * (d / 2), turn: (turn * 180) / Math.PI }
}

// how far the planet's glow reaches, in planet radii from its centre: at rest, and lit
const GLOW = 1.3
const GLOW_LIT = 1.42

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
  // how far it is to the next orbit up, and how high its light rises when it is lit
  gap: number
  glow: number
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
  outerSpace: { path: string; offset: number; size: number; y: number; hit: string }
  call: { path: string; offset: number; size: number }
  craters: (Spot & { light: number })[]
  cardHeight: number
  floaterHeight: number
  floaters: number
}

interface Orbiter {
  orbit: number
  angle: number
  // its own tumble, in degrees, and how fast it tumbles, in degrees a second
  turn: number
  spin: number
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
const planetLayer = ref<HTMLElement>()
const orbitEls: (SVGPathElement | undefined)[] = []
const glowEls: (SVGRectElement | undefined)[] = []
const hitEls: (SVGPathElement | undefined)[] = []
const outerSpaceHit = ref<SVGPathElement>()
const labelEls: (SVGTextElement | undefined)[] = []
const width = ref(0)
const height = ref(0)

// the planet lights up when the journey is about to start
// outer space lights up like one more orbit, past the last
const OUTER_SPACE = STAGES

// An orbit lights up while the mouse is on it. A click or a tap lights it until the next
// click, wherever it lands: on the same orbit it puts the light out, on another it moves
// the light there.
const hoveredOrbit = ref<number | null>(null)
const pickedOrbit = ref<number | null>(null)

function isLit(k: number): boolean {
  return hoveredOrbit.value === k || pickedOrbit.value === k
}

function pick(k: number) {
  pickedOrbit.value = pickedOrbit.value === k ? null : k
}

// a click anywhere else on the page: the orbits' own clicks stop before they get here
function letGo() {
  pickedOrbit.value = null
}

function hoverOrbit(event: PointerEvent, k: number, on: boolean) {
  if (event.pointerType !== 'mouse') return
  if (on) hoveredOrbit.value = k
  else if (hoveredOrbit.value === k) hoveredOrbit.value = null
}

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
    const gap = heightOf(k + 1) - heightOf(k)
    return {
      ...e,
      gap,
      glow: gap * ORBIT_GLOW_RISE,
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
  // where it can be pointed at: above the last orbit's band, past the panel's edges by
  // the parallax's reach
  const last = orbits[STAGES - 1]
  const hitB = last.b + last.gap / 2
  const hitA = (last.a * hitB) / last.b
  const P = PARALLAX
  const outerSpaceHit =
    `M ${-P} ${-P} L ${W + P} ${-P} L ${W + P} ${cy} L ${cx + hitA} ${cy} ` +
    `A ${hitA} ${hitB} 0 0 0 ${cx - hitA} ${cy} L ${-P} ${cy} Z`

  // the call runs just above the rim, centred over the dome in view: from the panel's
  // left side to where the planet meets the bottom edge
  const callSize = Math.min(15, Math.max(11, R * 0.024))
  const domeRight = Math.min(W, cx + Math.sqrt(Math.max(0, R * R - (cy - H) ** 2)))
  const callRadius = R + callSize * 0.9
  const call = arc({ a: callRadius, b: callRadius }, domeRight / 2)

  // craters scattered evenly over the planet's area, the same scatter every time; only
  // those facing the eye and inside the panel are drawn
  const random = mulberry32(CRATERS.seed)
  const pad = PARALLAX + CRATERS.size * R
  const craters = []
  for (let i = 0; i < CRATERS.count; i++) {
    const ny = random() * 2 - 1
    const around = random() * 2 * Math.PI
    const size = CRATERS.size * (0.15 + 0.85 * random() ** 3)
    const ring = Math.sqrt(1 - ny * ny)
    const nx = ring * Math.cos(around)
    const nz = ring * Math.sin(around)
    if (nz <= 0.02) continue
    const x = cx + nx * R
    const y = cy - ny * R
    if (x < -pad || x > W + pad || y > H + pad) continue
    const spot = spotOn(cx, cy, R, nx, ny, nz, size * R)
    const turn = ((spot.turn % 360) + 360) % 360
    craters.push({ ...spot, light: Math.round((turn / 360) * CRATER_TURNS) % CRATER_TURNS })
  }
  const cardHeight = Math.min(30, Math.max(14, R * 0.04))
  return {
    width: W,
    height: H,
    cx,
    cy,
    R,
    orbits,
    outerSpace: { ...outerSpace, size: outerSpaceSize, hit: outerSpaceHit },
    call: { path: call.path, offset: call.offset, size: callSize },
    craters,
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

// the warm light of a lit orbit, its name and its cards, and how high it rises from the
// orbit, as a share of the gap to the next one
const ORBIT_GLOW = '#ff9f43'
const ORBIT_GLOW_RISE = 0.8

// where the light starts in an orbit's gradient: on the orbit itself
function orbitGlowStart(o: Orbit): number {
  return o.a / (o.a + (o.glow * o.a) / o.b)
}

// how fast the cards tumble as they go round, in degrees a second, either way
const ORBITER_SPIN = { min: 6, max: 30 }

// the longer orbits further out carry a few more cards
const orbiters: Orbiter[] = Array.from({ length: STAGES }, (_, orbit) => {
  const count = 7 + orbit
  return Array.from({ length: count }, (_, j) => ({
    orbit,
    angle: ((j + Math.random() * 0.7) / count) * 2 * Math.PI,
    turn: Math.random() * 360,
    spin: (Math.random() < 0.5 ? -1 : 1) * (ORBITER_SPIN.min + Math.random() * (ORBITER_SPIN.max - ORBITER_SPIN.min)),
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
  // the way it is going, along the ellipse, and its own tumble on top
  const heading = (Math.atan2(orbit.b * Math.cos(o.angle), orbit.a * Math.sin(o.angle)) * 180) / Math.PI
  const turn = heading + o.turn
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

// an html layer, moved without painting it again
function move(el: HTMLElement | undefined, by: number) {
  el?.style.setProperty(
    'transform',
    `translate(${(-view.x * by).toFixed(2)}px, ${(-view.y * by).toFixed(2)}px)`,
  )
}

function drawLayers() {
  move(stars.value?.$el as HTMLElement | undefined, PARALLAX * DEPTH.stars)
  move(planetLayer.value, PARALLAX * DEPTH.planet)
  floaterLayer.value?.setAttribute('transform', shift(PARALLAX * DEPTH.floaters))
  outerSpaceLayer.value?.setAttribute('transform', shift(PARALLAX * DEPTH.outerSpace))
  for (let k = 0; k < STAGES; k++) {
    orbitEls[k]?.setAttribute('transform', shift(orbitShift(k)))
    glowEls[k]?.setAttribute('transform', shift(orbitShift(k)))
    hitEls[k]?.setAttribute('transform', shift(orbitShift(k)))
    labelEls[k]?.setAttribute('transform', shift(orbitShift(k)))
  }
  outerSpaceHit.value?.setAttribute('transform', shift(orbitShift(STAGES - 1)))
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
    o.turn = (o.turn + o.spin * dt) % 360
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
  document.addEventListener('click', letGo)
})

onUnmounted(() => {
  cancelAnimationFrame(frame)
  clearTimeout(glowTimer)
  clearTimeout(openTimer)
  resizeObserver.disconnect()
  document.removeEventListener('click', letGo)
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
  /* outer space is the night of the navbar above it, a little deeper towards the planet */
  background: linear-gradient(to bottom, #1a1f2e 0%, #1a1f2e 50%, #192238 80%, #1b2a42 100%);
}

.orbit-scene-planet-layer {
  position: absolute;
  inset: 0;
  pointer-events: none;
  will-change: transform;
}

.orbit-scene-planet-surface,
.orbit-scene-planet-face {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  overflow: visible;
}

/* a layer of its own: the face changing on hover doesn't paint the surface again */
.orbit-scene-planet-surface {
  will-change: transform;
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
  pointer-events: fill;
  cursor: pointer;
}

.orbit-scene-lit {
  opacity: 0;
  transition: opacity 0.6s ease;
}

.orbit-scene--lit .orbit-scene-lit {
  opacity: 1;
}

.orbit-scene-call {
  fill: #f5f5f5;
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

.orbit-scene--lit .orbit-scene-call {
  fill-opacity: 1;
}

/* it grows in place: its arc stays put and the letters widen along it */
.orbit-scene-call--grown {
  font-size: calc(var(--call-size) * 1.15);
}

.orbit-scene-orbit {
  fill: none;
  stroke: #9dcee2;
  stroke-opacity: var(--orbit-opacity);
  stroke-width: 1;
  stroke-dasharray: 3 6;
  transition: stroke 0.4s ease, stroke-opacity 0.4s ease;
}

.orbit-scene-orbit--on {
  stroke: #ffd2a1;
  stroke-opacity: 0.9;
}

.orbit-scene-orbit-glow,
.orbit-scene-card-glow {
  opacity: 0;
  transition: opacity 0.4s ease;
}

.orbit-scene-orbit-glow--on,
.orbit-scene-card-glow--on {
  opacity: 1;
}

.orbit-scene-outer-space-hit {
  fill: transparent;
  pointer-events: fill;
  cursor: pointer;
}

.orbit-scene-outer-space.orbit-scene-outer-space--on {
  fill: #ffb870;
  fill-opacity: 0.85;
  filter: drop-shadow(0 0 4px rgb(255 159 67 / 0.9)) drop-shadow(0 0 16px rgb(255 159 67 / 0.6));
}

.orbit-scene-orbit-hit {
  fill: none;
  stroke: transparent;
  pointer-events: stroke;
  cursor: pointer;
}

.orbit-scene-label {
  fill: #9dcee2;
  fill-opacity: var(--label-opacity);
  font-family: var(--button--font-family);
  font-weight: 700;
  letter-spacing: 0.18em;
  transition: fill 0.4s ease, fill-opacity 0.4s ease, filter 0.4s ease;
}

.orbit-scene-label--on {
  fill: #ffe2c2;
  fill-opacity: 1;
  filter: drop-shadow(0 0 4px rgb(255 159 67 / 0.9));
}

.orbit-scene-outer-space {
  fill: #4091c9;
  fill-opacity: 0.2;
  transition: fill 0.4s ease, fill-opacity 0.4s ease, filter 0.4s ease;
  font-family: var(--main--font-family);
  font-weight: 800;
  letter-spacing: 0.16em;
  text-anchor: middle;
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
