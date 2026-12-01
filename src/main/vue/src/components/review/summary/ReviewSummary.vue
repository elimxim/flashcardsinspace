<template>
  <div :class="['review-summary', { 'review-summary--untitled': !title }]">
    <div v-if="title" class="review-summary-title">{{ title }}</div>
    <slot />
  </div>
</template>

<script setup lang="ts">
withDefaults(
  defineProps<{
    title?: string
  }>(),
  {
    title: undefined,
  },
)
</script>

<style scoped>
.review-summary {
  position: relative;
  width: clamp(280px, 92vw, 760px);
  height: auto;
  margin: auto;
  display: flex;
  flex-direction: column;
  border-radius: 18px;
  container-type: inline-size;
}

.review-summary-title {
  padding: clamp(8px, 1.2cqw, 12px) clamp(8px, 1.2cqw, 12px) 0;
  font-size: clamp(1rem, 3cqw, 1.4rem);
  font-weight: 500;
  letter-spacing: 0.02rem;
  text-align: center;
  text-wrap: balance;
  color: var(--review-summary--title--color, #353535);
}

@media (max-width: 600px) {
  .review-summary {
    display: grid;
    grid-template-rows: auto 1fr;
    width: calc(100% - 16px);
    min-height: calc(100% - 16px);
    margin: auto;
  }

  .review-summary--untitled {
    grid-template-rows: 1fr;
  }
}
</style>
