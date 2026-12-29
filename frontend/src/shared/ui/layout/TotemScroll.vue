<template>
  <div class="totem-scroll totem-scroll--theme">
    <div ref="viewport" class="scroll-viewport" @scroll="handleScroll">
      <div ref="contentRef" class="scroll-content">
        <slot />
      </div>
    </div>

    <div v-show="isScrollable" class="scroll-track-wrapper" :style="{ width: `${trackWidth}px` }">
      <button
        v-if="UXConfig.showNavButtons"
        class="scroll-nav-btn top"
        aria-label="Scroll up"
        :style="buttonStyle"
        @click.stop="scrollStep(-1)"
      >
        <svg viewBox="0 0 24 24" fill="currentColor">
          <path
            d="M12 5.5c-0.8 0-1.5 0.5-2 1.5L4.5 16.5c-0.8 1.5 0.2 3.5 2 3.5h11c1.8 0 2.8-2 2-3.5L14 7c-0.5-1-1.2-1.5-2-1.5z"
          />
        </svg>
      </button>
      <div class="scroll-track" :style="{ gap: `${spacing}px` }">
        <div
          v-for="(_, index) in dotCount"
          :key="index"
          class="scroll-track-dot"
          :class="{ 'is-active': isDotActive(index) }"
          :style="dotStyle"
          @click.stop="scrollToSection(index)"
        />
      </div>
      <button
        v-if="UXConfig.showNavButtons"
        class="scroll-nav-btn bottom"
        aria-label="Scroll down"
        :style="buttonStyle"
        @click.stop="scrollStep(1)"
      >
        <svg viewBox="0 0 24 24" fill="currentColor">
          <path
            d="M12 18.5c0.8 0 1.5-0.5 2-1.5l5.5-9.5c0.8-1.5-0.2-3.5-2-3.5H6.5c-1.8 0-2.8 2-2 3.5l5.5 9.5c0.5 1 1.2 1.5 2 1.5z"
          />
        </svg>
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount, computed, nextTick } from 'vue'
import { UXConfig } from '@/shared/ui/ux-config.ts'

const props = withDefaults(
  defineProps<{
    dotCount?: number
    dotSize?: number
    trackWidth?: number
    buttonSize?: number
    spacing?: number
  }>(),
  {
    dotCount: 4,
    dotSize: 14,
    trackWidth: 32,
    buttonSize: 22,
    spacing: 10,
  },
)

const viewport = ref<HTMLElement | null>(null)
const contentRef = ref<HTMLElement | null>(null)
const isScrollable = ref(false)
const thumbSize = ref(1)
const thumbStart = ref(0)

let resizeObserver: ResizeObserver | null = null
let mutationObserver: MutationObserver | null = null

const dotStyle = computed(() => ({
  width: `${props.dotSize}px`,
  height: `${props.dotSize}px`,
}))

const buttonStyle = computed(() => ({
  width: `${props.buttonSize}px`,
  height: `${props.buttonSize}px`,
}))

const updateMetrics = () => {
  if (!viewport.value) return

  // 1. Source of truth: viewport
  const { scrollTop, clientHeight, scrollHeight } = viewport.value
  const maxScroll = scrollHeight - clientHeight

  // 2. Determine scrollability
  // Use a slightly loose tolerance (1px) to prevent sub-pixel flicker
  const shouldBeScrollable = maxScroll > 1

  // the track is positioned absolutely, so showing it doesn't change the viewport: the thumb
  // can be set in the same pass, and the track appears already right instead of fixing itself
  // a frame later (which the dot transitions would show as a blink)
  isScrollable.value = shouldBeScrollable

  if (!shouldBeScrollable) {
    thumbSize.value = props.dotCount
    thumbStart.value = 0
    return
  }

  // 3. Update Thumb Size & Position
  const visibleRatio = clientHeight / scrollHeight
  let size = 1
  if (visibleRatio > 0.75) {
    size = 3
  } else if (visibleRatio > 0.5) {
    size = 2
  }
  thumbSize.value = Math.min(size, props.dotCount)

  const trackLength = props.dotCount - thumbSize.value
  if (trackLength <= 0) {
    thumbStart.value = 0
  } else {
    const scrollPercentage = maxScroll > 0 ? scrollTop / maxScroll : 0
    thumbStart.value = Math.round(scrollPercentage * trackLength)
  }
}

const handleScroll = () => {
  requestAnimationFrame(updateMetrics)
}

const handleResizeOrMutation = () => {
  nextTick(() => {
    requestAnimationFrame(updateMetrics)
  })
}

const isDotActive = (index: number) => {
  return index >= thumbStart.value && index < thumbStart.value + thumbSize.value
}

const scrollStep = (direction: number) => {
  if (!viewport.value) return
  const { scrollTop, scrollHeight, clientHeight } = viewport.value
  const step = clientHeight * 0.5
  const maxScroll = scrollHeight - clientHeight
  const targetPos = scrollTop + direction * step
  const normalizedTargetPos = Math.max(0, Math.min(targetPos, maxScroll))
  if (Math.abs(normalizedTargetPos - scrollTop) < 1) return
  viewport.value.scrollTo({ top: normalizedTargetPos, behavior: 'smooth' })
}

const scrollToSection = (index: number) => {
  if (!viewport.value) return
  const { scrollHeight, clientHeight } = viewport.value
  const maxScroll = scrollHeight - clientHeight
  const targetRatio = index / (props.dotCount - 1)
  viewport.value.scrollTo({ top: targetRatio * maxScroll, behavior: 'smooth' })
}

onMounted(() => {
  updateMetrics()
  if (viewport.value) {
    resizeObserver = new ResizeObserver(handleResizeOrMutation)
    resizeObserver.observe(viewport.value)
  }
  if (contentRef.value) {
    mutationObserver = new MutationObserver(handleResizeOrMutation)
    mutationObserver.observe(contentRef.value, {
      childList: true,
      subtree: true,
      characterData: true,
    })
  }
})

onBeforeUnmount(() => {
  if (resizeObserver) {
    resizeObserver.disconnect()
  }

  if (mutationObserver) {
    mutationObserver.disconnect()
  }
})
</script>

<style scoped>
.totem-scroll--theme {
  --scroll--color--main: var(--totem-scroll--color--main, #9f9f9f);
  --scroll--color--active: var(--totem-scroll--color--active, #9f9f9f);
  --scroll--color--hover: var(--totem-scroll--color--hover, #686868);
}

.totem-scroll {
  position: relative;
  height: 100%;
  width: 100%;
  display: flex;
  overflow: hidden;
}

.scroll-viewport {
  flex: 1;
  height: 100%;
  overflow-x: hidden;
  overflow-y: auto;
  touch-action: pan-y pinch-zoom;
  scrollbar-width: none;
  -ms-overflow-style: none;
  display: flex;
  flex-direction: column;
  overscroll-behavior: none;
}

.scroll-viewport::-webkit-scrollbar {
  display: none;
}

.scroll-content {
  height: 100%;
  min-height: 0;
  box-sizing: border-box;
}

.scroll-track-wrapper {
  position: absolute;
  top: 0;
  bottom: 0;
  right: 0;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: v-bind('spacing + "px"');
  padding: 10px 0;
  user-select: none;
  color: var(--scroll--color--main);
  transition: color 0.3s ease;
}

@media (hover: hover) {
  .scroll-track-wrapper:hover {
    --scroll--color--main: var(--scroll--color--hover);
    --scroll--color--active: var(--scroll--color--hover);
    color: var(--scroll--color--hover);
  }
}

.scroll-track {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: v-bind('spacing + "px"');
}

.scroll-track-dot {
  border-radius: 50%;
  border: 1px solid var(--scroll--color--main);
  box-sizing: border-box;
  background-color: transparent;
  cursor: pointer;
  transition:
    background-color 0.2s ease,
    border-color 0.2s ease,
    transform 0.2s cubic-bezier(0.25, 0.46, 0.45, 0.94);
}

.scroll-track-dot.is-active {
  background-color: var(--scroll--color--active);
  border-color: var(--scroll--color--active);
}

.scroll-nav-btn {
  background: transparent;
  border: none;
  padding: 0;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  color: inherit;
  transition:
    transform 0.2s ease,
    color 0.2s ease;
}

@media (hover: hover) {
  .scroll-track-dot:hover {
    transform: scale(1.25);
  }

  .scroll-nav-btn:hover {
    transform: scale(1.25);
  }
}

.scroll-nav-btn:active {
  transform: scale(0.95);
}

.scroll-nav-btn svg {
  width: 100%;
  height: 100%;
  display: block;
}
</style>
