<template>
  <p class="note-paragraph select-text">
    <slot />
  </p>
</template>

<style scoped>
.note-paragraph {
  margin: 0;
  padding: 6px;
  font-size: 0.9rem;
  line-height: 1.4;
  color: var(--note-paragraph--color);
  background: var(--note-paragraph--bg-color);
  border-radius: 6px;
  border-left: 3px solid var(--note-paragraph--border-color);
  border-right: 3px solid var(--note-paragraph--border-color);
}
</style>
