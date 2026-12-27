<template>
  <CenteredOverlay :visible="visible" :focus-on="focusOn ?? panel" :from-origin="fromOrigin">
    <div ref="panel" class="modal-window touch-none" :class="`modal-window--${size}`" tabindex="-1">
      <div class="modal-window-content">
        <slot name="header" />
        <slot />
      </div>
    </div>
  </CenteredOverlay>
</template>

<script lang="ts">
export type ModalSize = 'S' | 'M' | 'L'
</script>

<script setup lang="ts">
import CenteredOverlay from '@/shared/ui/overlays/CenteredOverlay.vue'
import { ref } from 'vue'

withDefaults(
  defineProps<{
    visible: boolean
    focusOn?: Pick<HTMLElement, 'focus'>
    fromOrigin?: boolean
    size?: ModalSize
  }>(),
  {
    focusOn: undefined,
    fromOrigin: true,
    size: 'M',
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
  height: clamp(var(--mdl-wndw--min-height), 90vh, var(--mdl-wndw--max-height));
  min-height: var(--mdl-wndw--min-height);
  padding: 8px;
  user-select: none;
  resize: none;
  outline: none;
}

.modal-window--S {
  --mdl-wndw--min-height: 260px;
  --mdl-wndw--max-height: 420px;
}

.modal-window--M {
  --mdl-wndw--min-height: 360px;
  --mdl-wndw--max-height: 520px;
}

.modal-window--L {
  --mdl-wndw--min-height: 460px;
  --mdl-wndw--max-height: 620px;
}

.modal-window-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  min-height: 0;
}
</style>
