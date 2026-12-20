<template>
  <span class="time-picker time-picker--theme" role="group">
    <select
      :value="hour12"
      class="time-picker-select"
      aria-label="Hour"
      @change="pick(withHour12(selectedNumber($event)))"
    >
      <option
        v-for="hour in HOURS_12"
        :key="hour"
        :value="hour"
        :disabled="!isAllowed(withHour12(hour))"
      >
        {{ hour }}
      </option>
    </select>
    <span class="time-picker-colon">:</span>
    <select
      :value="minutes"
      class="time-picker-select"
      aria-label="Minutes"
      @change="pick(withMinutes(selectedNumber($event)))"
    >
      <option
        v-for="it in minuteOptions"
        :key="it"
        :value="it"
        :disabled="!isAllowed(withMinutes(it))"
      >
        {{ pad(it) }}
      </option>
    </select>
    <SplitButton
      :parts="meridiemParts"
      :selected="pm ? 'PM' : 'AM'"
      class="time-picker-meridiem"
      aria-label="AM or PM"
      @pick="(meridiem: Meridiem) => pick(withPm(meridiem === 'PM'))"
    />
  </span>
</template>

<script setup lang="ts">
import SplitButton, { type SplitButtonPart } from '@/components/common/SplitButton.vue'
import { computed } from 'vue'

const time = defineModel<string>({ required: true })

const props = withDefaults(
  defineProps<{
    stepMinutes?: number
    allowed?: (minutesOfDay: number) => boolean
  }>(),
  {
    stepMinutes: 5,
    allowed: () => true,
  },
)

const HOURS_12 = [12, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11]
const MERIDIEMS = ['AM', 'PM'] as const

type Meridiem = (typeof MERIDIEMS)[number]

const hours = computed(() => Number(time.value.slice(0, 2)))
const minutes = computed(() => Number(time.value.slice(3, 5)))
const pm = computed(() => hours.value >= 12)
const hour12 = computed(() => hours.value % 12 || 12)

const minuteOptions = computed(() =>
  Array.from({ length: Math.ceil(60 / props.stepMinutes) }, (_, i) => i * props.stepMinutes),
)

const meridiemParts = computed<SplitButtonPart<Meridiem>[]>(() =>
  MERIDIEMS.map((meridiem) => ({
    value: meridiem,
    label: meridiem,
    disabled: !isAllowed(withPm(meridiem === 'PM')),
  })),
)

function pad(value: number): string {
  return String(value).padStart(2, '0')
}

function withHour12(hour: number): number {
  return ((hour % 12) + (pm.value ? 12 : 0)) * 60 + minutes.value
}

function withMinutes(value: number): number {
  return hours.value * 60 + value
}

function withPm(value: boolean): number {
  return ((hours.value % 12) + (value ? 12 : 0)) * 60 + minutes.value
}

function isAllowed(minutesOfDay: number): boolean {
  return minutesOfDay === hours.value * 60 + minutes.value || props.allowed(minutesOfDay)
}

function pick(minutesOfDay: number) {
  if (!isAllowed(minutesOfDay)) return
  time.value = `${pad(Math.floor(minutesOfDay / 60))}:${pad(minutesOfDay % 60)}`
}

function selectedNumber(event: Event): number {
  return Number((event.target as HTMLSelectElement).value)
}
</script>

<style scoped>
.time-picker--theme {
  --tm-pckr--font-size: var(--time-picker--font-size, 13px);
  --tm-pckr--padding-y: var(--time-picker--padding-y, 7px);
  --tm-pckr--border-color: var(--time-picker--border-color, #c5c9d8);
  --tm-pckr--border-color--focus: var(--time-picker--border-color--focus, #494a6c);
  --tm-pckr--border-radius: var(--time-picker--border-radius, 8px);
  --tm-pckr--color: var(--time-picker--color, #1f2230);
  --tm-pckr--bg: var(--time-picker--bg, white);
}

.time-picker {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.time-picker-select {
  padding: var(--tm-pckr--padding-y) 8px;
  border: 1px solid var(--tm-pckr--border-color);
  border-radius: var(--tm-pckr--border-radius);
  font-size: var(--tm-pckr--font-size);
  line-height: normal;
  color: var(--tm-pckr--color);
  background: var(--tm-pckr--bg);
  cursor: pointer;
  outline: none;
}

.time-picker-select:hover,
.time-picker-select:focus-visible {
  border-color: var(--tm-pckr--border-color--focus);
}

.time-picker-colon {
  color: var(--tm-pckr--color);
  font-size: var(--tm-pckr--font-size);
}

.time-picker-meridiem {
  --split-button--part-width: 48px;
}
</style>
