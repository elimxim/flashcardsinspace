<template>
  <g class="pad-tower">
    <path d="M231 188V74M247 188V74M231 80l16 20-16 20 16 20-16 20 16 20" />
    <path d="M226 74h26M239 74V62" />
    <circle class="pad-tower-lamp" cx="239" cy="60" r="3" />
  </g>
</template>

<script setup lang="ts">
/** The tower next to the pad; a part of an SVG */
</script>

<style scoped>
.pad-tower path {
  fill: none;
  stroke: #b8c4d6;
  stroke-width: 3;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.pad-tower-lamp {
  fill: #e0245e;
  animation: pad-tower-blink 1s step-end infinite;
}

@keyframes pad-tower-blink {
  0% {
    opacity: 1;
  }
  50% {
    opacity: 0.25;
  }
}

@media (prefers-reduced-motion: reduce) {
  .pad-tower-lamp {
    animation: none;
  }
}
</style>
