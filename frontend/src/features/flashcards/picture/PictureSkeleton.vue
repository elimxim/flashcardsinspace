<template>
  <div class="picture-skeleton-place">
    <div
      class="picture-skeleton"
      :style="{ aspectRatio: ratio, width: `min(100cqw, ${ratio * 100}cqh)` }"
      role="status"
      aria-label="Loading the picture"
    >
      <font-awesome-icon icon="fa-solid fa-image" class="picture-skeleton-icon" />
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  ratio: number
}>()
</script>

<style scoped>
.picture-skeleton-place {
  width: 100%;
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  container-type: size;
}

.picture-skeleton {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  border-radius: 12px;
  background: #e6e8f0;
}

.picture-skeleton::after {
  content: '';
  position: absolute;
  inset: 0;
  background: linear-gradient(
    100deg,
    transparent 20%,
    rgba(255, 255, 255, 0.75) 50%,
    transparent 80%
  );
  animation: picture-skeleton-shimmer 1.4s ease-in-out infinite;
}

.picture-skeleton-icon {
  font-size: min(56px, 30cqh, 30cqw);
  color: #b4b9cc;
}

@keyframes picture-skeleton-shimmer {
  from {
    transform: translateX(-100%);
  }
  to {
    transform: translateX(100%);
  }
}

@media (prefers-reduced-motion: reduce) {
  .picture-skeleton::after {
    animation: none;
    opacity: 0;
  }
}
</style>
