<template>
  <div class="flipping-card" :class="{ 'flipping-card--playing': playing }" aria-hidden="true">
    <span class="flipping-card-inner">
      <span class="flipping-card-face">?</span>
      <span class="flipping-card-face flipping-card-face--back">✓</span>
    </span>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    playing?: boolean
    duration?: number
  }>(),
  {
    playing: false,
    duration: 5,
  },
)

const durationSeconds = computed(() => `${props.duration}s`)
</script>

<style scoped>
.flipping-card {
  position: relative;
  width: 100%;
  height: 100%;
  perspective: 600px;
  container-type: size;
}

.flipping-card-inner {
  position: absolute;
  left: 32%;
  top: 14%;
  width: 36%;
  height: 58%;
  transform-style: preserve-3d;
}

.flipping-card--playing .flipping-card-inner {
  animation: flipping-card-flip v-bind(durationSeconds) ease-in-out infinite;
}

.flipping-card--playing .flipping-card-face {
  animation: flipping-card-front-colors v-bind(durationSeconds) linear infinite;
}

.flipping-card--playing .flipping-card-face--back {
  animation-name: flipping-card-back-colors;
}

.flipping-card-face {
  position: absolute;
  inset: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12%/8%;
  background: #033270;
  color: white;
  font-size: 30cqh;
  font-weight: 700;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.25);
  backface-visibility: hidden;
}

.flipping-card-face--back {
  transform: rotateY(180deg);
}

@keyframes flipping-card-flip {
  0%,
  17.5% {
    transform: rotateY(0);
  }
  25%,
  42.5% {
    transform: rotateY(180deg);
  }
  50%,
  67.5% {
    transform: rotateY(360deg);
  }
  75%,
  92.5% {
    transform: rotateY(540deg);
  }
  100% {
    transform: rotateY(720deg);
  }
}

@keyframes flipping-card-front-colors {
  0%,
  30% {
    background: #033270;
  }
  33%,
  80% {
    background: #4091c9;
  }
  83%,
  100% {
    background: #033270;
  }
}

@keyframes flipping-card-back-colors {
  0%,
  55% {
    background: #1368aa;
  }
  58%,
  100% {
    background: #9dcee2;
  }
}

@media (prefers-reduced-motion: reduce) {
  .flipping-card--playing .flipping-card-inner,
  .flipping-card--playing .flipping-card-face {
    animation: none;
  }
}
</style>
