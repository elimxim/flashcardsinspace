<template>
  <div class="user-info-skeleton">
    <div class="skeleton user-info-row-skeleton" />
    <div class="skeleton user-info-row-skeleton" />
    <div class="skeleton user-info-row-skeleton" />
    <div class="skeleton user-info-save-skeleton" />
    <div class="skeleton user-info-row-skeleton--thin" />
    <div class="skeleton user-info-row-skeleton--thin user-info-row-skeleton--short" />
  </div>
</template>

<script setup lang="ts"></script>

<style scoped>
.user-info-skeleton {
  flex: 0 0 auto;
  display: grid;
  grid-template-columns: 1fr;
  grid-template-rows: repeat(6, auto);
  grid-auto-flow: column;
  gap: 10px;
  max-width: 600px;
}

.user-info-row-skeleton {
  height: 46px;
  width: 100%;
}

.user-info-row-skeleton--thin {
  height: 16px;
}

.user-info-row-skeleton--short {
  width: 50%;
}

.user-info-save-skeleton {
  height: 40px;
  margin-left: calc(40px + 1rem);
  margin-bottom: 10px;
}
</style>
