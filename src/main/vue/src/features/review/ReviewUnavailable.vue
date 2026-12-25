<template>
  <div :class="['review-unavailable', { 'review-unavailable--outer-space': outerSpace }]">
    <div class="review-unavailable-ufo">
      <UfoLoader label="Review is unavailable" />
    </div>
    <h2 class="review-unavailable-title">We couldn't take off</h2>
    <p class="review-unavailable-text">
      The review didn't start, so your flashcards are just as you left them. Please go back and try
      again in a moment.
    </p>
  </div>
</template>

<script setup lang="ts">
import UfoLoader from '@/components/common/spinners/UfoLoader.vue'

withDefaults(
  defineProps<{
    outerSpace?: boolean
  }>(),
  {
    outerSpace: false,
  },
)
</script>

<style scoped>
.review-unavailable {
  display: flex;
  flex-direction: column;
  align-items: center;
  max-width: 440px;
  padding: 20px;
  text-align: center;
  color: #3f4368;
}

.review-unavailable--outer-space {
  color: #ffffff;
}

.review-unavailable-ufo {
  position: relative;
  width: 200px;
  height: 140px;
}

.review-unavailable-title {
  margin: 12px 0 8px;
  font-size: 22px;
}

.review-unavailable-text {
  margin: 0;
  font-size: 1rem;
  line-height: 1.5;
}
</style>
