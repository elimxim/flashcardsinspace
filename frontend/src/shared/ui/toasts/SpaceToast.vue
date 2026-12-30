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
      class="space-toast space-toast-theme"
      role="alert"
      :data-toast-type="toast.type"
    >
      <Starfield twinkle vertical-drift="2px" />
      <div class="space-toast__mixin" />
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
          height="8px"
          :duration="toast.duration"
          :paused="paused"
          @done="toaster.dismiss(toast.id)"
        />
      </div>
    </div>
  </TransitionGroup>
</template>

<script setup lang="ts">
import Starfield from '../cosmos/Starfield.vue'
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
  left: 0;
  right: 0;
  bottom: 0;
  height: calc(100dvh - var(--navbar-height));
  width: 100%;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 1rem;
  padding: 1rem;
  z-index: 1000;
  pointer-events: none;
}

.space-toast-theme {
  --default-color-from: #000000;
  --default-color-via: #000000;
  --default-color-to: #000000;
  --default-color-glow: rgba(0, 0, 0, 0.3);
  --default-toast--bg: rgba(0, 0, 0, 0.8);
  --default-icon-box--color: rgba(255, 255, 255, 0.8);
  --default-icon-box--bg: rgba(0, 0, 0, 0.1);
  --default-icon-box--glow: rgba(255, 255, 255, 0.1);
  --default-title--color: rgba(0, 0, 0, 0.9);
  --default-msg--color: rgba(226, 232, 240, 0.9);
  --default-button--color: rgba(0, 0, 0, 0.9);
  --default-button--hover--color: white;
  --default-button--hover--bg: rgba(255, 255, 255, 0.1);
  --default-progressbar--bg-color: none;
  --default-starfield__star--color: white;
}

.space-toast-theme[data-toast-type='success'] {
  --color--from: var(--success-toast--from, var(--default-color-from));
  --color--via: var(--success-toast--via, var(--default-color-via));
  --color--to: var(--success-toast--to, var(--default-color-to));
  --color--glow: var(--success-toast--glow, var(--default-color-glow));
  --toast--bg: var(--space-toast--bg, var(--default-toast--bg));
  --icon-box--color: var(--space-toast--icon-box--color, var(--default-icon-box--color));
  --icon-box--bg: var(--space-toast--icon-box--bg, var(--default-icon-box--bg));
  --icon-box--glow: var(--space-toast--icon-box--glow, var(--default-icon-box--glow));
  --title--color: var(--space-toast--title--color, var(--default-title--color));
  --msg--color: var(--space-toast--msg--color, var(--default-msg--color));
  --button--color: var(--space-toast--button--color, var(--default-button--color));
  --button--hover--color: var(
    --space-toast--button--hover--color,
    var(--default-button--hover--color)
  );
  --button--hover--bg: var(--space-toast--button--hover--bg, var(--default-button--hover--bg));
  --progressbar--bg-color: var(
    --space-toast--progressbar--bg-color,
    var(--default-progressbar--bg-color)
  );
  --starfield--star--color: var(
    --space-toast--starfield__star--color,
    var(--default-starfield__star--color)
  );
}

.space-toast-theme[data-toast-type='error'] {
  --color--from: var(--error-toast--from, var(--default-color-from));
  --color--via: var(--error-toast--via, var(--default-color-via));
  --color--to: var(--error-toast--to, var(--default-color-to));
  --color--glow: var(--error-toast--glow, var(--default-color-glow));
  --toast--bg: var(--space-toast--bg, var(--default-toast--bg));
  --icon-box--color: var(--space-toast--icon-box--color, var(--default-icon-box--color));
  --icon-box--bg: var(--space-toast--icon-box--bg, var(--default-icon-box--bg));
  --icon-box--glow: var(--space-toast--icon-box--glow, var(--default-icon-box--glow));
  --title--color: var(--space-toast--title--color, var(--default-title--color));
  --msg--color: var(--space-toast--msg--color, var(--default-msg--color));
  --button--color: var(--space-toast--button--color, var(--default-button--color));
  --button--hover--color: var(
    --space-toast--button--hover--color,
    var(--default-button--hover--color)
  );
  --button--hover--bg: var(--space-toast--button--hover--bg, var(--default-button--hover--bg));
  --progressbar--bg-color: var(
    --space-toast--progressbar--bg-color,
    var(--default-progressbar--bg-color)
  );
  --starfield--star--color: var(
    --space-toast--starfield__star--color,
    var(--default-starfield__star--color)
  );
}

.space-toast-theme[data-toast-type='info'] {
  --color--from: var(--info-toast--from, var(--default-color-from));
  --color--via: var(--info-toast--via, var(--default-color-via));
  --color--to: var(--info-toast--to, var(--default-color-to));
  --color--glow: var(--info-toast--glow, var(--default-color-glow));
  --toast--bg: var(--space-toast--bg, var(--default-toast--bg));
  --icon-box--color: var(--space-toast--icon-box--color, var(--default-icon-box--color));
  --icon-box--bg: var(--space-toast--icon-box--bg, var(--default-icon-box--bg));
  --icon-box--glow: var(--space-toast--icon-box--glow, var(--default-icon-box--glow));
  --title--color: var(--space-toast--title--color, var(--default-title--color));
  --msg--color: var(--space-toast--msg--color, var(--default-msg--color));
  --button--color: var(--space-toast--button--color, var(--default-button--color));
  --button--hover--color: var(
    --space-toast--button--hover--color,
    var(--default-button--hover--color)
  );
  --button--hover--bg: var(--space-toast--button--hover--bg, var(--default-button--hover--bg));
  --progressbar--bg-color: var(
    --space-toast--progressbar--bg-color,
    var(--default-progressbar--bg-color)
  );
  --starfield--star--color: var(
    --space-toast--starfield__star--color,
    var(--default-starfield__star--color)
  );
}

.space-toast-theme[data-toast-type='warning'] {
  --color--from: var(--warning-toast--from, var(--default-color-from));
  --color--via: var(--warning-toast--via, var(--default-color-via));
  --color--to: var(--warning-toast--to, var(--default-color-to));
  --color--glow: var(--warning-toast--glow, var(--default-color-glow));
  --toast--bg: var(--space-toast--bg, var(--default-toast--bg));
  --icon-box--color: var(--space-toast--icon-box--color, var(--default-icon-box--color));
  --icon-box--bg: var(--space-toast--icon-box--bg, var(--default-icon-box--bg));
  --icon-box--glow: var(--space-toast--icon-box--glow, var(--default-icon-box--glow));
  --title--color: var(--space-toast--title--color, var(--default-title--color));
  --msg--color: var(--space-toast--msg--color, var(--default-msg--color));
  --button--color: var(--space-toast--button--color, var(--default-button--color));
  --button--hover--color: var(
    --space-toast--button--hover--color,
    var(--default-button--hover--color)
  );
  --button--hover--bg: var(--space-toast--button--hover--bg, var(--default-button--hover--bg));
  --progressbar--bg-color: var(
    --space-toast--progressbar--bg-color,
    var(--default-progressbar--bg-color)
  );
  --starfield--star--color: var(
    --space-toast--starfield__star--color,
    var(--default-starfield__star--color)
  );
}

.space-toast {
  position: relative;
  width: 320px;
  border-radius: 1rem;
  overflow: hidden;
  backdrop-filter: blur(6px);
  -webkit-backdrop-filter: blur(6px);
  background: var(--toast--bg);
  box-shadow: 0 0 0 0 var(--color--glow);
  --progressbar--from: var(--color--from);
  --progressbar--via: var(--color--via);
  --progressbar--to: var(--color--to);
  pointer-events: auto;
}

.space-toast__mixin {
  position: absolute;
  inset: -1px;
  border-radius: 1rem;
  opacity: 0.4;
  pointer-events: none;
  background-image: linear-gradient(45deg, var(--color--from), var(--color--via), var(--color--to));
}

.space-toast__content {
  position: relative;
  display: flex;
  align-items: flex-start;
  gap: 0.75rem;
  padding: 1rem;
  z-index: 10;
}

.space-toast__content__icon__box {
  flex: 99;
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 36px;
  max-height: 36px;
  min-width: 36px;
  max-width: 36px;
  font-size: 1.25rem;
  border-radius: 10px;
  color: var(--icon-box--color);
  background: var(--icon-box--bg);
  box-shadow: inset 0 0 0 1px var(--icon-box--glow);
}

.space-toast__content__body {
  flex: 100;
  display: flex;
  flex-direction: column;
  gap: 0.25rem;
}

.space-toast__content__body__title {
  color: var(--title--color);
  font-weight: 600;
}

.space-toast__content__body__msg {
  color: var(--msg--color);
}

.space-toast__content__button {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 24px;
  max-height: 24px;
  min-width: 24px;
  max-width: 24px;
  border-radius: 9999px;
  padding: 0.375rem;
  font-size: 0.9rem;
  color: var(--button--color);
  opacity: 1;
  background: transparent;
  border: none;
}

@media (hover: hover) {
  .space-toast__content__button:hover {
    color: var(--button--hover--color);
    background: var(--button--hover--bg);
  }
}

.space-toast__footer {
  position: relative;
  text-align: right;
  color: var(--msg--color);
  opacity: 0.75;
  padding: 0 1rem 0 1rem;
  font-size: 0.65rem;
}

.space-toast__progress {
  position: relative;
  --progressbar--from: var(--color--from);
  --progressbar--via: var(--color--via);
  --progressbar--to: var(--color--to);
  --progressbar--bg-color: var(--default-progressbar--bg-color);
}

/* transition> */

.toast-transition-enter-active {
  transition: all 0.4s cubic-bezier(0.175, 0.885, 0.32, 1.275);
}

.toast-transition-move {
  transition: transform 0.4s ease;
}

.toast-transition-leave-active {
  position: absolute;
  transition: all 0.4s cubic-bezier(0.6, -0.28, 0.735, 0.045);
}

.toast-transition-enter-from,
.toast-transition-leave-to {
  transform: translateX(calc(100% + 1rem)) scale(0.9);
}

/* <transition */
</style>
