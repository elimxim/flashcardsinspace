<template>
  <p class="note-paragraph select-text">
    <slot />
  </p>
</template>

<style scoped>
.note-paragraph {
  margin: 0;
  padding: 10px 14px;
  font-size: 0.95rem;
  line-height: 1.5;
  text-wrap: pretty;
  color: var(--note-paragraph--color);
  background: var(--note-paragraph--bg-color);
  border-radius: var(--note-paragraph--border-radius);
}
</style>
