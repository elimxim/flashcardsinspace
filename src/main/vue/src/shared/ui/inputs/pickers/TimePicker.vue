<template>
  <span
    class="time-picker time-picker--theme"
    :class="{ 'time-picker--rollers': rollers }"
    role="group"
    aria-label="Time"
  >
    <template v-if="rollers">
      <ScrollRoller
        :model-value="hour12"
        :items="hourItems"
        aria-label="Hour"
        @update:model-value="(hour: number) => pick(withHour12(hour))"
      />
      <TossButton
        ref="meridiemCoin"
        :model-value="pm ? 'PM' : 'AM'"
        :faces="meridiemFaces"
        class="time-picker-meridiem"
        aria-label="AM or PM"
        @update:model-value="(meridiem: Meridiem) => pick(withPm(meridiem === 'PM'))"
      />
      <ScrollRoller
        :model-value="minutes"
        :items="minuteItems"
        aria-label="Minutes"
        @update:model-value="(value: number) => pick(withMinutes(value))"
      />
      <span class="time-picker-slot">
        <slot />
      </span>
    </template>
    <template v-else>
      <GridPicker
        :model-value="hour12"
        :items="hourItems"
        :columns="4"
        aria-label="Hour"
        @update:model-value="(hour: number) => pick(withHour12(hour))"
      />
      <span class="time-picker-colon">:</span>
      <GridPicker
        :model-value="minutes"
        :items="minuteItems"
        :columns="minuteColumns"
        aria-label="Minutes"
        @update:model-value="(value: number) => pick(withMinutes(value))"
      />
      <SplitButton
        :parts="meridiemFaces"
        :selected="pm ? 'PM' : 'AM'"
        class="time-picker-meridiem"
        aria-label="AM or PM"
        @pick="(meridiem: Meridiem) => pick(withPm(meridiem === 'PM'))"
      />
      <slot />
    </template>
  </span>
</template>

<script setup lang="ts">
import GridPicker, { type GridPickerItem } from '@/shared/ui/inputs/pickers/GridPicker.vue'
import ScrollRoller from '@/shared/ui/inputs/pickers/ScrollRoller.vue'
import SplitButton from '@/shared/ui/buttons/SplitButton.vue'
import TossButton, { type TossButtonFace } from '@/shared/ui/buttons/TossButton.vue'
import { UXConfig } from '@/shared/ui/ux-config.ts'
import { computed, onMounted, ref } from 'vue'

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

const rollers = computed(() => UXConfig.showTimeRollers)

const hours = computed(() => Number(time.value.slice(0, 2)))
const minutes = computed(() => Number(time.value.slice(3, 5)))
const pm = computed(() => hours.value >= 12)
const hour12 = computed(() => hours.value % 12 || 12)

const minuteOptions = computed(() =>
  Array.from({ length: Math.ceil(60 / props.stepMinutes) }, (_, i) => i * props.stepMinutes),
)

const minuteItems = computed(() =>
  minuteOptions.value.map((value) => ({
    value,
    label: pad(value),
    disabled: !isAllowed(withMinutes(value)),
  })),
)

// as square as it gets: 6 minutes in 3 columns, 12 in 4, more in 6
const minuteColumns = computed(() => {
  const count = minuteOptions.value.length
  return count <= 6 ? 3 : count <= 12 ? 4 : 6
})

const hourItems = computed<GridPickerItem<number>[]>(() =>
  HOURS_12.map((hour) => ({
    value: hour,
    label: String(hour),
    disabled: !isAllowed(withHour12(hour)),
  })),
)

const meridiemFaces = computed(
  () =>
    MERIDIEMS.map((meridiem) => ({
      value: meridiem,
      label: meridiem,
      disabled: !isAllowed(withPm(meridiem === 'PM')),
    })) as [TossButtonFace<Meridiem>, TossButtonFace<Meridiem>],
)

const meridiemCoin = ref<{ spin: () => void }>()

// a spin as it appears shows that AM/PM can be tossed (the coin is on touch screens only)
onMounted(() => meridiemCoin.value?.spin())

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
  --tm-pckr--control-size: var(--time-picker--control-size, 32px);
}

.time-picker {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  --grid-picker--font-size: var(--tm-pckr--font-size);
  --grid-picker--padding-y: var(--tm-pckr--padding-y);
  --grid-picker--border-color: var(--tm-pckr--border-color);
  --grid-picker--border-color--focus: var(--tm-pckr--border-color--focus);
  --grid-picker--border-radius: var(--tm-pckr--border-radius);
  --grid-picker--color: var(--tm-pckr--color);
  --grid-picker--bg: var(--tm-pckr--bg);
  --grid-picker--cell-bg--selected: var(--tm-pckr--border-color--focus);
  --split-button--font-size: var(--tm-pckr--font-size);
  --split-button--part-padding-y: var(--tm-pckr--padding-y);
  --split-button--part-width: 44px;
  --split-button--border-color: var(--tm-pckr--border-color);
  --split-button--border-radius: var(--tm-pckr--border-radius);
  --split-button--bg--selected: var(--tm-pckr--border-color--focus);
  --toss-button--font-size: var(--tm-pckr--font-size);
  --toss-button--padding-y: var(--tm-pckr--padding-y);
  --toss-button--padding-x: 0;
  --toss-button--width: var(--tm-pckr--control-size);
  --toss-button--border-radius: var(--tm-pckr--border-radius);
  --toss-button--bg: var(--tm-pckr--border-color--focus);
  --scroll-roller--border-color: var(--tm-pckr--border-color);
  --scroll-roller--window-height: var(--tm-pckr--control-size);
  --scroll-roller--border-radius: var(--tm-pckr--border-radius);
  --scroll-roller--window-bg: var(--tm-pckr--border-color--focus);
  --scroll-roller--bg: var(--tm-pckr--bg);
}

.time-picker--rollers {
  flex: 1 1 auto;
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: center;
  min-width: 0;
}

.time-picker-slot {
  display: flex;
  justify-content: center;
}

.time-picker-colon {
  color: var(--tm-pckr--color);
  font-size: var(--tm-pckr--font-size);
}
</style>
