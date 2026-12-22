<template>
  <CenteredOverlay :visible="visible" :from-origin="false">
    <div class="modal-window-offer touch-none" tabindex="-1">
      <div class="modal-window-offer-content">
        <slot />
      </div>
    </div>
  </CenteredOverlay>
</template>

<script setup lang="ts">
import CenteredOverlay from '@/components/common/CenteredOverlay.vue'

defineProps<{
  visible: boolean
}>()
</script>

<style scoped>
.modal-window-offer {
  background: #fff;
  display: flex;
  flex-direction: column;
  border-radius: 8px;
  width: fit-content;
  min-width: 240px;
  max-width: min(92vw, 560px);
  max-height: 90vh;
  padding: 8px;
  user-select: none;
  resize: none;
  outline: none;
}

.modal-window-offer-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
}
</style>
