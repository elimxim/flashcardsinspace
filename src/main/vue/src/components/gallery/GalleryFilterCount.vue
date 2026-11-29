<template>
  <span class="cp-count-box" :class="{ 'gallery-filter-count--empty': count === 0 }">
    {{ count }}
  </span>
</template>

<script setup lang="ts">
defineProps<{
  count: number
}>()
</script>

<style scoped>
.gallery-filter-count--empty {
  opacity: 0.4;
}
</style>
