<template>
  <Teleport to="#app">
    <component
      :is="frame"
      :visible="visible"
      :focus-on="focusOn"
      :aria-label="label || title || undefined"
      v-bind="frameProps"
    >
      <template #header>
        <div class="modal-topline">
          <div class="modal-controls modal-controls--left">
            <slot name="controls-left" />
          </div>
          <div class="modal-controls modal-controls--center">
            <slot name="controls-center" />
          </div>
          <div class="modal-controls modal-controls--right">
            <slot name="controls-right" />
            <AwesomeButton icon="fa-solid fa-circle-xmark" label="Close" :on-click="pressExit" />
          </div>
        </div>
      </template>
      <div v-if="title" class="modal-title select-text">
        {{ title }}
      </div>
      <div class="modal-body" :style="{ overflow }">
        <slot />
      </div>
    </component>
  </Teleport>
</template>

<script setup lang="ts">
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import SmartButton from '@/shared/ui/buttons/SmartButton.vue'
import ModalSheet from '@/shared/ui/overlays/ModalSheet.vue'
import ModalWindow, { type ModalSize } from '@/shared/ui/overlays/ModalWindow.vue'
import { computed, onUnmounted, onMounted, ref, watch } from 'vue'
import { UXConfig } from '@/shared/ui/ux-config.ts'
import { isTextField } from '@/shared/ui/overlays/text-field.ts'
import { useOpenOverlay } from '@/shared/ui/overlays/overlay-store.ts'

const props = withDefaults(
  defineProps<{
    visible: boolean
    title?: string
    label?: string
    focusOn?: Pick<HTMLElement, 'focus'>
    overflow?: string
    exitButton?: Pick<InstanceType<typeof SmartButton>, 'click'>
    enterButton?: Pick<InstanceType<typeof SmartButton>, 'click'>
    deleteButton?: Pick<InstanceType<typeof SmartButton>, 'hold' | 'release'>
    onExit?: () => void
    fromOrigin?: boolean
    size?: ModalSize
  }>(),
  {
    title: '',
    label: undefined,
    focusOn: undefined,
    overflow: 'auto',
    exitButton: undefined,
    enterButton: undefined,
    deleteButton: undefined,
    onExit: () => {},
    fromOrigin: true,
    size: 'M',
  },
)

const { isTopmost } = useOpenOverlay(() => props.visible)

// The frame is picked while the modal is closed and kept while it's open:
// switching it on a rotation would rebuild the content and lose what's in it
const sheetFits = computed(() => UXConfig.showSheetModals)
const isSheet = ref(sheetFits.value)
watch([() => props.visible, sheetFits], ([visible, fits]) => {
  if (!visible) isSheet.value = fits
})

const frame = computed(() => (isSheet.value ? ModalSheet : ModalWindow))
const frameProps = computed(() =>
  isSheet.value ? { onDismiss: pressExit } : { fromOrigin: props.fromOrigin, size: props.size },
)

function pressExit() {
  props.exitButton?.click()
  props.onExit()
}

function pressEnter() {
  props.enterButton?.click()
}

function holdDelete(event: Event) {
  props.deleteButton?.hold(event)
}

function releaseDelete() {
  props.deleteButton?.release()
}

onMounted(() => {
  window.addEventListener('keydown', handleKeydown)
  window.addEventListener('keyup', handleKeyUp)
})

onUnmounted(() => {
  window.removeEventListener('keydown', handleKeydown)
  window.removeEventListener('keyup', handleKeyUp)
})

function handleKeydown(event: KeyboardEvent) {
  if (!props.visible || !isTopmost()) return

  if (event.key === 'Escape') {
    event.preventDefault()
    event.stopPropagation()
    pressExit()
  } else if (event.key === 'Enter') {
    if (event.target instanceof HTMLButtonElement) return
    if (event.ctrlKey || !(event.target instanceof HTMLTextAreaElement)) {
      event.preventDefault()
      event.stopPropagation()
      pressEnter()
    }
  } else if (event.key === 'Delete' && !isTextField(event.target)) {
    event.preventDefault()
    event.stopPropagation()
    holdDelete(event)
  }
}

function handleKeyUp(event: KeyboardEvent) {
  if (event.key === 'Delete') releaseDelete()
}
</script>

<style scoped>
.modal-topline {
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  gap: 10px;
  padding: 2px;
}

.modal-controls {
  display: flex;
  align-items: center;
  gap: 8px;
}

.modal-controls--left {
  justify-content: left;
}

.modal-controls--center {
  justify-content: center;
}

.modal-controls--right {
  justify-content: right;
}

.modal-title {
  text-align: center;
  font-size: 1.5em;
  font-weight: bold;
  margin-bottom: 10px;
}

.modal-body {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: 0;
  min-width: 0;
  padding: 2px;
  scrollbar-width: none;
}

.modal-body::-webkit-scrollbar {
  display: none;
}
</style>
