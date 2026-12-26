<template>
  <div class="dealing-deck" :class="{ 'dealing-deck--playing': playing }" aria-hidden="true">
    <span
      v-for="color in COLORS"
      :key="color"
      class="dealing-deck-card"
      :style="{ background: color }"
    />
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const COLORS = ['#033270', '#1368aa', '#4091c9', '#9dcee2']

const props = withDefaults(
  defineProps<{
    playing?: boolean
    duration?: number
  }>(),
  {
    playing: false,
    duration: 4,
  },
)

const durationSeconds = computed(() => `${props.duration}s`)
</script>

<style scoped>
.dealing-deck {
  position: relative;
  width: 100%;
  height: 100%;
}

.dealing-deck-card {
  position: absolute;
  left: 32%;
  top: 14%;
  width: 36%;
  height: 58%;
  border-radius: 12%/8%;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.25);
  transform-origin: 50% 100%;
}

/* at rest the deck is fanned like the logo; a stopped deck snaps back to it */
.dealing-deck-card:nth-child(1) {
  transform: translateX(22%) rotate(20deg);
  z-index: 1;
}

.dealing-deck-card:nth-child(2) {
  transform: translateX(8%) rotate(5deg);
  z-index: 2;
}

.dealing-deck-card:nth-child(3) {
  transform: translateX(-8%) rotate(-15deg);
  z-index: 3;
}

.dealing-deck-card:nth-child(4) {
  transform: translateX(-22%) rotate(-35deg);
  z-index: 4;
}

.dealing-deck--playing .dealing-deck-card {
  animation: dealing-deck-deal v-bind(durationSeconds) ease-in-out infinite;
}

.dealing-deck--playing .dealing-deck-card:nth-child(2) {
  animation-delay: calc(v-bind(durationSeconds) * -0.25);
}

.dealing-deck--playing .dealing-deck-card:nth-child(3) {
  animation-delay: calc(v-bind(durationSeconds) * -0.5);
}

.dealing-deck--playing .dealing-deck-card:nth-child(4) {
  animation-delay: calc(v-bind(durationSeconds) * -0.75);
}

@keyframes dealing-deck-deal {
  0% {
    transform: translateX(22%) rotate(20deg);
    opacity: 1;
    z-index: 1;
  }
  25% {
    transform: translateX(8%) rotate(5deg);
    z-index: 2;
  }
  50% {
    transform: translateX(-8%) rotate(-15deg);
    z-index: 3;
  }
  75% {
    transform: translateX(-22%) rotate(-35deg);
    opacity: 1;
    z-index: 4;
  }
  86% {
    transform: translateX(-70%) rotate(-60deg);
    opacity: 0;
    z-index: 4;
  }
  96% {
    transform: translateX(22%) rotate(20deg);
    opacity: 0;
    z-index: 1;
  }
  100% {
    transform: translateX(22%) rotate(20deg);
    opacity: 1;
    z-index: 1;
  }
}

@media (prefers-reduced-motion: reduce) {
  .dealing-deck--playing .dealing-deck-card {
    animation: none;
  }
}
</style>
