<template>
  <TransitionGroup
    tag="div"
    class="space-container"
    name="toast-transition"
    @before-leave="keepPlace"
    @pointerenter="pauseUnderMouse"
    @pointerleave="toaster.resume()"
  >
    <div
      v-for="toast in toasts"
      :key="toast.id"
      class="space-toast"
      role="alert"
      :data-toast-type="toast.type"
    >
      <div class="space-toast__content">
        <div class="space-toast__content__icon__box" role="img" :aria-label="toast.type">
          <font-awesome-icon
            v-if="toast.type === ToastType.SUCCESS"
            icon="fa-solid fa-circle-check"
          />
          <font-awesome-icon
            v-else-if="toast.type === ToastType.ERROR"
            icon="fa-solid fa-circle-exclamation"
          />
          <font-awesome-icon
            v-else-if="toast.type === ToastType.INFO"
            icon="fa-solid fa-circle-info"
          />
          <font-awesome-icon
            v-else-if="toast.type === ToastType.WARNING"
            icon="fa-solid fa-triangle-exclamation"
          />
          <font-awesome-icon v-else icon="fa-solid fa-circle-question" />
        </div>
        <div class="space-toast__content__body">
          <div class="space-toast__content__body__title">
            {{ toast.title }}
          </div>
          <div v-if="toast.message" class="space-toast__content__body__msg">
            {{ toast.message }}
          </div>
        </div>
        <button
          class="space-toast__content__button"
          aria-label="Dismiss"
          @click="toaster.dismiss(toast.id)"
        >
          <font-awesome-icon icon="fa-solid fa-xmark" />
        </button>
      </div>
      <div v-if="toast.footer" class="space-toast__footer">
        {{ toast.footer }}
      </div>
      <div v-if="!toast.persistent" class="space-toast__progress">
        <Progressbar
          height="3px"
          :duration="toast.duration"
          :paused="paused"
          @done="toaster.dismiss(toast.id)"
        />
      </div>
    </div>
  </TransitionGroup>
</template>

<script setup lang="ts">
import Progressbar from '@/shared/ui/gauges/Progressbar.vue'
import { storeToRefs } from 'pinia'
import { ToastType, useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'

const toaster = useSpaceToaster()
const { toasts, paused } = storeToRefs(toaster)

function pauseUnderMouse(event: PointerEvent) {
  if (event.pointerType === 'mouse') toaster.pause()
}

function keepPlace(toast: Element) {
  if (toast instanceof HTMLElement) toast.style.top = `${toast.offsetTop}px`
}
</script>

<style scoped>
.space-container {
  position: fixed;
  inset: var(--navbar-height) 0 0;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 0.75rem;
  padding: 1rem;
  z-index: 1000;
  pointer-events: none;
}

.space-toast {
  position: relative;
  width: min(340px, calc(100vw - 2rem));
  overflow: hidden;
  border-radius: 12px;
  color: var(--space-toast--color);
  background: var(--space-toast--bg);
  box-shadow: var(--space-toast--box-shadow);
  pointer-events: auto;
}

.space-toast[data-toast-type='success'] {
  --toast--color: var(--success-toast--color);
}

.space-toast[data-toast-type='error'] {
  --toast--color: var(--error-toast--color);
}

.space-toast[data-toast-type='info'] {
  --toast--color: var(--info-toast--color);
}

.space-toast[data-toast-type='warning'] {
  --toast--color: var(--warning-toast--color);
}

.space-toast__content {
  display: flex;
  align-items: flex-start;
  gap: 0.75rem;
  padding: 0.875rem;
}

.space-toast__content__icon__box {
  flex: none;
  display: flex;
  justify-content: center;
  align-items: center;
  width: 36px;
  height: 36px;
  font-size: 1.25rem;
  border-radius: 8px;
  color: var(--space-toast--icon--color);
  background: var(--toast--color);
}

.space-toast__content__body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
  overflow-wrap: break-word;
}

.space-toast__content__body__title {
  font-weight: 600;
}

.space-toast__content__body__msg {
  color: var(--space-toast--msg--color);
}

.space-toast__content__button {
  flex: none;
  display: flex;
  justify-content: center;
  align-items: center;
  width: 28px;
  height: 28px;
  margin: -4px -4px 0 0;
  padding: 0;
  font-size: 1rem;
  color: var(--space-toast--button--color);
  background: transparent;
  border: none;
  cursor: pointer;
}

@media (hover: hover) {
  .space-toast__content__button:hover {
    color: var(--space-toast--color);
  }
}

.space-toast__footer {
  padding: 0 0.875rem 0.5rem;
  text-align: right;
  font-size: 0.65rem;
  color: var(--space-toast--msg--color);
}

.space-toast__progress {
  --progressbar--from: var(--toast--color);
  --progressbar--via: var(--toast--color);
  --progressbar--to: var(--toast--color);
  --progressbar--bg-color: transparent;
}

@supports (corner-shape: squircle) {
  .space-toast {
    border-radius: 24px;
    corner-shape: squircle;
  }

  .space-toast__content__icon__box {
    border-radius: 16px;
    corner-shape: squircle;
  }
}

@media (max-width: 480px) {
  .space-container {
    align-items: center;
  }

  .space-toast {
    width: calc(100vw - 2rem);
  }
}

/* transition> */

/* `transform` belongs to the stack that moves, so a toast can appear and move at the same time */
.space-toast {
  transition:
    transform 0.45s cubic-bezier(0.22, 1, 0.36, 1),
    translate 0.45s cubic-bezier(0.22, 1, 0.36, 1),
    scale 0.45s cubic-bezier(0.22, 1, 0.36, 1),
    opacity 0.25s ease-out;
}

.toast-transition-enter-from {
  opacity: 0;
  translate: 0 -1.5rem;
  scale: 0.95;
}

.toast-transition-leave-active {
  position: absolute;
  transition-duration: 0.2s;
  transition-timing-function: ease-in;
}

.toast-transition-leave-to {
  opacity: 0;
  scale: 0.95;
}

@media (prefers-reduced-motion: reduce) {
  .space-toast {
    transition-property: opacity;
  }
}

/* <transition */
</style>
