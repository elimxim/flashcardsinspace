<template>
  <svg
    class="orbit-scene-planet"
    :width="planet.width"
    :height="planet.height"
    :viewBox="`0 0 ${planet.width} ${planet.height}`"
    aria-hidden="true"
  >
    <defs>
      <radialGradient id="orbit-scene-planet-glow" gradientUnits="userSpaceOnUse" :cx="planet.cx" :cy="planet.cy" :r="planet.R * options.glow">
        <stop :offset="1 / options.glow" :stop-color="palette.planetGlow" stop-opacity="0.32" />
        <stop
          :offset="(1 + (options.glow - 1) * 0.35) / options.glow"
          :stop-color="palette.planetGlow"
          stop-opacity="0.1"
        />
        <stop offset="1" :stop-color="palette.planetGlow" stop-opacity="0" />
      </radialGradient>
      <radialGradient id="orbit-scene-planet-face" gradientUnits="userSpaceOnUse" :cx="planet.cx" :cy="planet.cy" :r="planet.R">
        <stop offset="0.55" :stop-color="palette.planetFace" />
        <stop offset="1" :stop-color="palette.planetRim" />
      </radialGradient>
      <radialGradient id="orbit-scene-planet-limb" gradientUnits="userSpaceOnUse" :cx="planet.cx" :cy="planet.cy" :r="planet.R">
        <stop offset="0.9" :stop-color="palette.planetShadow" stop-opacity="0" />
        <stop offset="1" :stop-color="palette.planetShadow" stop-opacity="0.25" />
      </radialGradient>
      <!-- a crater's wall nearest the sun is in shadow and the far one catches the light;
           each crater takes the gradient for the turn closest to its own -->
      <linearGradient
        v-for="(light, i) in CRATER_LIGHTS"
        :id="`orbit-scene-crater-${i}`"
        :key="i"
        :x1="0.5 + 0.5 * light.x"
        :y1="0.5 + 0.5 * light.y"
        :x2="0.5 - 0.5 * light.x"
        :y2="0.5 - 0.5 * light.y"
      >
        <stop offset="0" :stop-color="palette.planetShadow" stop-opacity="0.45" />
        <stop offset="0.5" :stop-color="palette.planetShadow" stop-opacity="0.12" />
        <stop offset="0.75" :stop-color="palette.planetShine" stop-opacity="0" />
        <stop offset="1" :stop-color="palette.planetShine" stop-opacity="0.25" />
      </linearGradient>
      <clipPath id="orbit-scene-planet-clip">
        <circle :cx="planet.cx" :cy="planet.cy" :r="planet.R" />
      </clipPath>
      <!-- seas of dust flattened along the latitudes as the planet curves away -->
      <filter id="orbit-scene-planet-seas" x="0" y="0" width="1" height="1" color-interpolation-filters="sRGB">
        <feTurbulence
          type="fractalNoise"
          :baseFrequency="`${options.dustSeas / planet.R} ${(options.dustSeas * 2.2) / planet.R}`"
          numOctaves="4"
          :seed="options.dustSeed"
        />
        <feColorMatrix type="matrix" values="0 0 0 0 0  0 0 0 0 0  0 0 0 0 0  4 0 0 0 -1.7" result="seas" />
        <feFlood :flood-color="palette.planetDust" />
        <feComposite in2="seas" operator="in" />
      </filter>
      <filter id="orbit-scene-planet-grain" x="0" y="0" width="1" height="1" color-interpolation-filters="sRGB">
        <feTurbulence type="fractalNoise" baseFrequency="0.8 1.6" numOctaves="2" :seed="options.dustSeed + 1" />
        <feColorMatrix type="matrix" values="0 0 0 0 1  0 0 0 0 1  0 0 0 0 1  0 0 0 -2.2 1.25" />
      </filter>
    </defs>
    <circle :cx="planet.cx" :cy="planet.cy" :r="planet.R * options.glow" fill="url(#orbit-scene-planet-glow)" />
    <circle :cx="planet.cx" :cy="planet.cy" :r="planet.R" fill="url(#orbit-scene-planet-face)" />
    <g clip-path="url(#orbit-scene-planet-clip)">
      <rect v-bind="planet.dustBox" :opacity="options.dustOpacity" filter="url(#orbit-scene-planet-seas)" />
      <rect v-bind="planet.dustBox" :opacity="options.grainOpacity" filter="url(#orbit-scene-planet-grain)" />
    </g>
    <ellipse
      v-for="(crater, i) in planet.craters"
      :key="i"
      :rx="crater.rx"
      :ry="crater.ry"
      :transform="`translate(${crater.x} ${crater.y}) rotate(${crater.turn})`"
      :fill="`url(#orbit-scene-crater-${crater.light})`"
    />
    <circle :cx="planet.cx" :cy="planet.cy" :r="planet.R" fill="url(#orbit-scene-planet-limb)" />
  </svg>
</template>

<script setup lang="ts">
import {
  CRATER_LIGHTS,
  type OrbitSceneOptions,
  type OrbitScenePalette,
  type Planet,
} from '@/components/control-panel/orbit/orbit-scene.ts'

/** The planet's surface: drawn once per size of the planet, its filters never painted again */
defineProps<{
  planet: Planet
  palette: OrbitScenePalette
  options: OrbitSceneOptions
}>()
</script>

<style scoped>
.orbit-scene-planet {
  position: absolute;
  top: 0;
  left: 0;
  overflow: visible;
  will-change: transform;
}
</style>
