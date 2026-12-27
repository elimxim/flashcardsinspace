<template>
  <span
    class="numeric-input numeric-input--theme"
    :class="{
      'numeric-input--invalid': invalid,
      'numeric-input--disabled': disabled,
    }"
  >
    <input
      :id="id"
      ref="input"
      class="numeric-input-field"
      type="text"
      inputmode="numeric"
      autocomplete="off"
      :value="text"
      :disabled="disabled"
      :aria-label="ariaLabel"
      :aria-invalid="invalid || undefined"
      :aria-valuemin="min"
      :aria-valuemax="max"
      :aria-valuenow="model"
      role="spinbutton"
      @input="onInput"
      @blur="onBlur"
      @keydown="onKeydown"
    />
    <span v-if="stepper" class="numeric-input-stepper">
      <button
        class="numeric-input-step"
        type="button"
        tabindex="-1"
        :class="{ 'numeric-input-step--pressed': pressed === 'up' }"
        :disabled="disabled || model >= max"
        aria-label="Increase"
        @pointerdown.prevent="hold('up', $event)"
        @pointerleave="release"
        @click="onStepClick($event, step)"
        @contextmenu.prevent
      >
        <font-awesome-icon icon="fa-solid fa-chevron-up" />
      </button>
      <button
        class="numeric-input-step"
        type="button"
        tabindex="-1"
        :class="{ 'numeric-input-step--pressed': pressed === 'down' }"
        :disabled="disabled || model <= min"
        aria-label="Decrease"
        @pointerdown.prevent="hold('down', $event)"
        @pointerleave="release"
        @click="onStepClick($event, -step)"
        @contextmenu.prevent
      >
        <font-awesome-icon icon="fa-solid fa-chevron-down" />
      </button>
    </span>
  </span>
</template>

<script setup lang="ts">
import { onUnmounted, ref, watch } from 'vue'

const model = defineModel<number>({ required: true })

const props = withDefaults(
  defineProps<{
    min?: number
    max?: number
    step?: number
    stepper?: boolean
    invalid?: boolean
    disabled?: boolean
    id?: string
    ariaLabel?: string
  }>(),
  {
    min: 0,
    max: Number.MAX_SAFE_INTEGER,
    step: 1,
    stepper: false,
    invalid: false,
    disabled: false,
    id: undefined,
    ariaLabel: undefined,
  },
)

const input = ref<HTMLInputElement>()
const text = ref(String(model.value))

watch(model, (value) => {
  if (Number(text.value) !== value || text.value === '') text.value = String(value)
})

const clamp = (value: number) => Math.min(props.max, Math.max(props.min, value))

function onInput(event: Event) {
  const field = event.target as HTMLInputElement
  const digits = field.value.replace(/\D/g, '')
  if (digits !== '' && Number(digits) > props.max) {
    field.value = text.value
    return
  }
  text.value = digits
  field.value = digits
  if (digits === '') return
  const value = Number(digits)
  if (value >= props.min && value !== model.value) model.value = value
}

function onBlur() {
  text.value = String(model.value)
}

function stepBy(delta: number) {
  if (props.disabled) return
  const value = clamp(model.value + delta)
  model.value = value
  text.value = String(value)
}

const PRESS_MS = 140
const pressed = ref<'up' | 'down' | null>(null)
let pressedAt = 0
let releaseTimer: ReturnType<typeof setTimeout> | undefined

function press(direction: 'up' | 'down') {
  clearTimeout(releaseTimer)
  pressed.value = direction
  pressedAt = performance.now()
}

const HOLD_DELAY_MS = 400
const REPEAT_MS = 90
const FAST_REPEAT_MS = 40
const FAST_AFTER_REPEATS = 10
let repeatTimer: ReturnType<typeof setTimeout> | undefined

const canStep = (delta: number) =>
  !props.disabled && (delta > 0 ? model.value < props.max : model.value > props.min)

function hold(direction: 'up' | 'down', event: PointerEvent) {
  if (event.button !== 0) return

  const delta = direction === 'up' ? props.step : -props.step

  if (!canStep(delta)) return

  press(direction)
  stepBy(delta)

  window.addEventListener('pointerup', release)
  window.addEventListener('pointercancel', release)

  let repeats = 0
  const repeat = () => {
    if (!canStep(delta)) return release()
    stepBy(delta)
    repeats++

    repeatTimer = setTimeout(repeat, repeats < FAST_AFTER_REPEATS ? REPEAT_MS : FAST_REPEAT_MS)
  }

  repeatTimer = setTimeout(repeat, HOLD_DELAY_MS)
}

function onStepClick(event: MouseEvent, delta: number) {
  if (event.detail === 0) stepBy(delta)
}

function release() {
  clearTimeout(repeatTimer)
  window.removeEventListener('pointerup', release)
  window.removeEventListener('pointercancel', release)
  if (pressed.value === null) return
  clearTimeout(releaseTimer)
  const left = PRESS_MS - (performance.now() - pressedAt)
  releaseTimer = setTimeout(() => (pressed.value = null), Math.max(0, left))
}

onUnmounted(() => {
  release()
  clearTimeout(releaseTimer)
})

function onKeydown(event: KeyboardEvent) {
  if (event.key !== 'ArrowUp' && event.key !== 'ArrowDown') return
  const up = event.key === 'ArrowUp'
  if (props.stepper && (up ? model.value < props.max : model.value > props.min)) {
    press(up ? 'up' : 'down')
    release()
  }
  stepBy(up ? props.step : -props.step)
  event.preventDefault()
}

defineExpose({
  focus: () => input.value?.focus(),
})
</script>

<style scoped>
.numeric-input--theme {
  --nmr-inpt--font-size: var(--numeric-input--font-size, 1rem);
  --nmr-inpt--width: var(--numeric-input--width, 64px);
  --nmr-inpt--height: var(--numeric-input--height, 38px);
  --nmr-inpt--padding-x: var(--numeric-input--padding-x, 10px);
  --nmr-inpt--border-width: var(--numeric-input--border-width, 1px);
  --nmr-inpt--border-radius: var(--numeric-input--border-radius, 8px);
  --nmr-inpt--color: var(--numeric-input--color, #45454a);
  --nmr-inpt--bg: var(--numeric-input--bg, white);
  --nmr-inpt--border-color: var(--numeric-input--border-color, #c5c9d8);
  --nmr-inpt--border-color--focus: var(--numeric-input--border-color--focus, #494a6c);
  --nmr-inpt--border-color--invalid: var(--numeric-input--border-color--invalid, #c80f0f);
  --nmr-inpt--stepper-width: var(--numeric-input--stepper-width, 26px);
  --nmr-inpt--stepper-color: var(--numeric-input--stepper-color, #494a6c);
  --nmr-inpt--stepper-bg--hover: var(--numeric-input--stepper-bg--hover, #eef0f5);
  --nmr-inpt--stepper-color--pressed: var(--numeric-input--stepper-color--pressed, white);
  --nmr-inpt--stepper-bg--pressed: var(--numeric-input--stepper-bg--pressed, #494a6c);
}

.numeric-input {
  display: inline-flex;
  align-items: stretch;
  gap: 4px;
  height: var(--nmr-inpt--height);
}

.numeric-input-field {
  box-sizing: border-box;
  width: var(--nmr-inpt--width);
  height: 100%;
  margin: 0;
  padding: 0 var(--nmr-inpt--padding-x);
  font-size: var(--nmr-inpt--font-size);
  font-variant-numeric: tabular-nums;
  text-align: center;
  color: var(--nmr-inpt--color);
  background: var(--nmr-inpt--bg);
  border: var(--nmr-inpt--border-width) solid var(--nmr-inpt--border-color);
  border-radius: var(--nmr-inpt--border-radius);
  outline: none;
}

.numeric-input-field:focus,
.numeric-input:not(.numeric-input--disabled):hover .numeric-input-field {
  border-color: var(--nmr-inpt--border-color--focus);
}

.numeric-input-stepper {
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  width: var(--nmr-inpt--stepper-width);
  border: var(--nmr-inpt--border-width) solid var(--nmr-inpt--border-color);
  border-radius: var(--nmr-inpt--border-radius);
  background: var(--nmr-inpt--bg);
  overflow: hidden;
}

.numeric-input-step {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 0;
  margin: 0;
  border: none;
  background: transparent;
  color: var(--nmr-inpt--stepper-color);
  font-size: 0.7rem;
  cursor: pointer;
  touch-action: manipulation;
  user-select: none;
  -webkit-user-select: none;
  -webkit-touch-callout: none;
  -webkit-tap-highlight-color: transparent;
  transition:
    background-color 0.12s ease,
    color 0.12s ease;
}

.numeric-input-step + .numeric-input-step {
  border-top: var(--nmr-inpt--border-width) solid var(--nmr-inpt--border-color);
}

@media (hover: hover) {
  .numeric-input-step:hover:not(:disabled) {
    background: var(--nmr-inpt--stepper-bg--hover);
  }
}

.numeric-input-step--pressed:not(:disabled),
.numeric-input-step--pressed:not(:disabled):hover {
  color: var(--nmr-inpt--stepper-color--pressed);
  background: var(--nmr-inpt--stepper-bg--pressed);
  transition: none;
}

.numeric-input-step:disabled {
  opacity: 0.35;
  cursor: default;
}

.numeric-input--invalid .numeric-input-field {
  border-color: var(--nmr-inpt--border-color--invalid);
}

.numeric-input--disabled {
  opacity: 0.5;
}
</style>
