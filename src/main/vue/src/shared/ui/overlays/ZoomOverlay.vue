<template>
  <Teleport to="body">
    <CenteredOverlay :visible="open" :z-index="zIndex" :on-backdrop-click="close">
      <slot />
    </CenteredOverlay>
  </Teleport>
</template>

<script setup lang="ts">
import CenteredOverlay from '@/shared/ui/overlays/CenteredOverlay.vue'
import { onBeforeUnmount, watch } from 'vue'
import { useToggleStore } from '@/stores/toggle-store.ts'

const open = defineModel<boolean>('open', { required: true })

const props = withDefaults(
  defineProps<{
    zIndex?: number
    closeOnEscape?: boolean
  }>(),
  {
    zIndex: 1000,
    closeOnEscape: true,
  },
)

const toggleStore = useToggleStore()
const overlay = Symbol('ZoomOverlay')

function close() {
  open.value = false
}

function onKeydown(event: KeyboardEvent) {
  if (event.key === 'Escape' && props.closeOnEscape && toggleStore.isInnermostZoomOverlay(overlay)) {
    event.preventDefault()
    event.stopPropagation()
    close()
  }
}

// Capture phase so we intercept Escape before a surrounding Modal's window
// listener and stop it there - otherwise Escape closes the modal too.
watch(
  open,
  (isOpen) => {
    if (isOpen) {
      toggleStore.openZoomOverlay(overlay)
      window.addEventListener('keydown', onKeydown, { capture: true })
    } else {
      toggleStore.closeZoomOverlay(overlay)
      window.removeEventListener('keydown', onKeydown, { capture: true })
    }
  },
  { immediate: true },
)

onBeforeUnmount(() => {
  toggleStore.closeZoomOverlay(overlay)
  window.removeEventListener('keydown', onKeydown, { capture: true })
})
</script>
