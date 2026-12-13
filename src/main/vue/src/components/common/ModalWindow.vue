<template>
  <CenteredOverlay :visible="visible" :focus-on="focusOn ?? panel" :from-origin="fromOrigin">
    <div ref="panel" class="modal-window touch-none" tabindex="-1">
      <div class="modal-window-content">
        <slot name="header" />
        <slot />
      </div>
    </div>
  </CenteredOverlay>
</template>

<script setup lang="ts">
import CenteredOverlay from '@/components/common/CenteredOverlay.vue'
import { ref } from 'vue'

withDefaults(
  defineProps<{
    visible: boolean
    focusOn?: Pick<HTMLElement, 'focus'>
    fromOrigin?: boolean
  }>(),
  {
    focusOn: undefined,
    fromOrigin: true,
  },
)

const panel = ref<HTMLDivElement>()
</script>

<style scoped>
.modal-window {
  background: #fff;
  display: flex;
  flex-direction: column;
  border-radius: 8px;
  width: clamp(240px, 92vw, 560px);
  min-width: 240px;
  height: clamp(360px, 90vh, 490px);
  min-height: 360px;
  padding: 8px;
  user-select: none;
  resize: none;
  outline: none;
}

.modal-window-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
}
</style>
