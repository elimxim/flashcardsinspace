<template>
  <div class="orbit-scene-stacy" :style="placeStyle">
    <div class="orbit-scene-stacy-escape" :style="escapeStyle">
      <div class="orbit-scene-stacy-float">
        <SvgImage
          path="images/mascots"
          name="Stacy.svg"
          :width="stacy.width"
          alt="Stacy the space cow"
          class="orbit-scene-stacy-image"
          non-interactive
        />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import SvgImage from '@/components/common/SvgImage.vue'
import type { OrbitScenePalette, Point, Stacy } from '@/features/control-panel/orbit/orbit-scene.ts'
import { UXConfig } from '@/shared/ux/ux-config.ts'
import { computed, ref, watch } from 'vue'

const props = defineProps<{
  stacy: Stacy
  palette: OrbitScenePalette
  scene: { width: number; height: number }
  home: Point
  pointer?: Point
}>()

// in her widths
const ESCAPE_RADIUS = 0.6
const ESCAPE_DISTANCE = 1.4
/** How near the pointer may come once she has escaped, before she escapes again */
const TOLERANCE = 0.6
/** How far from her home the pointer must be for her to return, a bit over the escape radius */
const RETURN_RADIUS = 2.3

const ESCAPE_TURNS = Array.from({ length: 24 }, (_, i) => (i % 2 ? 1 : -1) * Math.ceil(i / 2) * (Math.PI / 12))

const placeStyle = computed(() => ({
  left: `${props.stacy.x}px`,
  top: `${props.stacy.y}px`,
  '--stacy--light': props.palette.line,
}))

// where she got away to, from her home; nothing while she is there
const escaped = ref<Point>()

const inWidths = (from: Point, to: Point): Point => ({
  x: (to.x - from.x) / props.stacy.width,
  y: (to.y - from.y) / props.stacy.width,
})

function inScene({ x, y }: Point): boolean {
  const { width } = props.stacy
  const left = props.home.x + (x - 0.5) * width
  const top = props.home.y + (y - 0.5) * width
  return left >= 0 && top >= 0 && left + width <= props.scene.width && top + width <= props.scene.height
}

// straight away from the pointer, or as near to that as keeps her in the scene
function escapeFrom(pointer: Point, from: Point): Point {
  const away = Math.atan2(from.y - pointer.y, from.x - pointer.x)
  const places = ESCAPE_TURNS.map((turn) => ({
    x: from.x + Math.cos(away + turn) * ESCAPE_DISTANCE,
    y: from.y + Math.sin(away + turn) * ESCAPE_DISTANCE,
  }))
  return places.find(inScene) ?? from
}

watch(
  () => (UXConfig.interactiveStacy && props.pointer ? inWidths(props.home, props.pointer) : undefined),
  (pointer) => {
    const place = escaped.value
    if (!pointer) {
      escaped.value = undefined
    } else if (!place) {
      if (Math.hypot(pointer.x, pointer.y) < ESCAPE_RADIUS) escaped.value = escapeFrom(pointer, { x: 0, y: 0 })
    } else if (Math.hypot(pointer.x, pointer.y) >= RETURN_RADIUS) {
      escaped.value = undefined
    } else if (Math.hypot(pointer.x - place.x, pointer.y - place.y) < TOLERANCE) {
      escaped.value = escapeFrom(pointer, place)
    }
  },
)

const escapeStyle = computed(() => {
  if (!escaped.value) return undefined
  const { x, y } = escaped.value
  return { transform: `translate(${x * props.stacy.width}px, ${y * props.stacy.width}px)` }
})
</script>

<style scoped>
.orbit-scene-stacy {
  position: absolute;
  transform: translate(-50%, -50%);
}

.orbit-scene-stacy-escape {
  transition: transform 0.5s cubic-bezier(0.22, 1, 0.36, 1);
}

.orbit-scene-stacy-float {
  animation: stacy-float 6s ease-in-out infinite;
  will-change: transform;
}

.orbit-scene-stacy-image {
  transform: scaleX(-1);
  filter: drop-shadow(0 0 1px var(--stacy--light))
    drop-shadow(0 0 10px color-mix(in srgb, var(--stacy--light) 45%, transparent));
}

@keyframes stacy-float {
  0%,
  100% {
    transform: translateY(8px) rotate(-10deg);
  }
  50% {
    transform: translateY(-8px) rotate(-5deg);
  }
}

@media (prefers-reduced-motion: reduce) {
  .orbit-scene-stacy-escape {
    transform: none !important;
  }

  .orbit-scene-stacy-float {
    animation: none;
    transform: rotate(-8deg);
  }
}
</style>
