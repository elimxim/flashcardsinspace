<template>
  <SmartButton
    class="glass-button"
    :class="{ 'glass-button--lit': lit }"
    :style="{ '--glass-button--x': touchPoint.x, '--glass-button--y': touchPoint.y }"
    :animate-tap="false"
    :on-click="lightUp"
    fill-width
    auto-blur
    @pointerdown="rememberTouchPoint"
  >
    <font-awesome-icon v-if="icon" :icon="icon" class="glass-button-icon" />
    {{ text }}
  </SmartButton>
</template>

<script setup lang="ts">
import SmartButton from '@/shared/ui/buttons/SmartButton.vue'
import { ref } from 'vue'

const props = withDefaults(
  defineProps<{
    text: string
    icon?: string
    onClick?: () => void | Promise<void>
  }>(),
  {
    icon: undefined,
    onClick: () => {},
  },
)

const LIGHT_UP_MS = 180

const lit = ref(false)
const touchPoint = ref({ x: '50%', y: '50%' })

function rememberTouchPoint(event: PointerEvent) {
  const rect = (event.currentTarget as HTMLElement).getBoundingClientRect()
  touchPoint.value = {
    x: `${event.clientX - rect.left}px`,
    y: `${event.clientY - rect.top}px`,
  }
}

async function lightUp() {
  lit.value = true
  try {
    await new Promise((resolve) => setTimeout(resolve, LIGHT_UP_MS))
    await props.onClick()
  } finally {
    lit.value = false
  }
}
</script>

<style scoped>
.glass-button {
  --glass-button--shine: linear-gradient(
    180deg,
    rgba(255, 255, 255, 0.09) 0%,
    rgba(255, 255, 255, 0.05) 100%
  );
  --smart-button--height: 48px;
  --smart-button--padding: 0 16px;
  --smart-button--border-radius: 0;
  --smart-button--title--font-size: 1rem;
  --smart-button--title--color: rgba(255, 255, 255, 0.85);
  --smart-button--title--color--hover: white;
  --smart-button--bg: var(--glass-button--shine), rgba(255, 255, 255, 0);
  --smart-button--bg--hover: var(--glass-button--shine), rgba(255, 255, 255, 0.12);
  --smart-button--bg--loading: var(--smart-button--bg--hover);
  text-align: left;
  box-shadow:
    inset 0 1px 0 rgba(255, 255, 255, 0.16),
    inset 0 -1px 0 rgba(0, 0, 0, 0.35);
  transition: background-color 0.2s ease;
}

.glass-button--lit {
  --smart-button--bg: var(--smart-button--bg--hover);
}

.glass-button-icon {
  width: 1.25rem;
  margin-right: 10px;
}

.glass-button::after {
  content: '';
  position: absolute;
  left: var(--glass-button--x);
  top: var(--glass-button--y);
  width: 200%;
  aspect-ratio: 1;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(255, 255, 255, 0.35) 0%, transparent 65%);
  translate: -50% -50%;
  scale: 0;
  opacity: 0;
  pointer-events: none;
}

.glass-button--lit::after {
  animation: glass-button-light 0.45s ease-out;
}

@keyframes glass-button-light {
  from {
    scale: 0;
    opacity: 1;
  }
  to {
    scale: 1;
    opacity: 0;
  }
}

@media (prefers-reduced-motion: reduce) {
  .glass-button::after {
    display: none;
  }
}
</style>
