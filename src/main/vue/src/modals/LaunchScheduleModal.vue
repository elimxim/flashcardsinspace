<template>
  <Modal
    class="launch-schedule-modal"
    title="Launch Schedule"
    :visible="launchScheduleOpen"
    :exit-button="cancelButton"
    :enter-button="saveButton"
    :delete-button="task ? removeButton : undefined"
  >
    <template #controls-left>
      <span
        class="launch-schedule-frozen-mark"
        :class="{ 'launch-schedule-frozen-mark--on': frozen }"
        aria-hidden="true"
      >
        <font-awesome-icon icon="fa-solid fa-snowflake" />
      </span>
    </template>
    <div class="modal-main-area">
      <NoteParagraph>
        Moves new flashcards from the Waiting Room to Stage 1 on the days and times you pick. Set
        how many and in what order, and it runs on its own.
      </NoteParagraph>

      <section class="launch-schedule-section">
        <div class="launch-schedule-section launch-schedule-section--row launch-schedule-when">
          <SwipeSplitButton
            v-if="!everyDay"
            :parts="dayParts"
            :selected="days"
            class="launch-schedule-days"
            aria-label="Days"
            fill-width
            @change="(values: Weekday[]) => (days = values)"
          />
          <ChipButton text="Every day" :selected="everyDay" toggle @click="toggleEveryDay" />
          <span class="launch-schedule-text">at</span>
          <ChipButton
            v-for="(time, index) in times"
            :key="time"
            :text="timeText(time)"
            icon="fa-solid fa-xmark"
            icon-position="right"
            selected
            class="launch-schedule-time"
            :class="{ 'launch-schedule-time--invalid': !timeValidAt(index) }"
            :aria-label="`Remove ${timeText(time)}`"
            @click="removeTime(index)"
          />
          <ChipButton
            v-if="picking && canAddTime"
            :text="timeText(draft)"
            icon="fa-solid fa-xmark"
            icon-position="right"
            selected
            class="launch-schedule-time launch-schedule-time--draft"
            :aria-label="`Discard ${timeText(draft)}`"
            aria-expanded="true"
            @click="togglePicker"
          />
          <ChipButton
            v-else-if="canAddTime"
            text="Time"
            icon="fa-solid fa-plus"
            aria-expanded="false"
            @click="togglePicker"
          />
        </div>
        <div
          v-if="picking && canAddTime"
          class="launch-schedule-time-picker"
          @keydown.enter.stop.prevent="addDraft"
        >
          <TimePicker
            v-model="draft"
            :step-minutes="stepMinutes"
            :allowed="(mod: number) => fitsAt(times.length, mod)"
          >
            <ChipButton
              icon="fa-solid fa-check"
              class="launch-schedule-add-time"
              aria-label="Add the time"
              :disabled="!draftFits"
              @click="addDraft"
            />
          </TimePicker>
        </div>
      </section>

      <section class="launch-schedule-section">
        <div class="launch-schedule-section launch-schedule-section--row">
          <label class="launch-schedule-text" for="launch-schedule-count">Move</label>
          <NumericInput
            id="launch-schedule-count"
            class="launch-schedule-numeric-input"
            v-model="count"
            :min="MIN_COUNT"
            :max="MAX_COUNT"
            stepper
          />
          <label class="launch-schedule-text" for="launch-schedule-count">flashcards</label>
        </div>
        <SliderLine
          v-model="count"
          class="launch-schedule-slider"
          :min="MIN_COUNT"
          :max="SLIDER_MAX_COUNT"
          :step="1"
          :ticks="1"
          snap
          label="Flashcards to move"
        />
      </section>

      <span v-if="times.length > maxPerDay" class="launch-schedule-error">
        At most {{ maxPerDay }} {{ maxPerDay === 1 ? 'time' : 'times' }} a day: remove a time
      </span>

      <section class="launch-schedule-section launch-schedule-section--row" aria-label="Order">
        <ChipButton
          v-for="option in launchOrderOptions"
          :key="option.name"
          :text="option.name"
          :selected="sameLaunchOrder(order, option.order)"
          toggle
          @click="order = option.order"
        />
      </section>

      <section class="launch-schedule-section">
        <div class="launch-schedule-section launch-schedule-section--row">
          <Toggle v-model="s1LimitEnabled" size="L" track-length="XS">
            <span class="launch-schedule-text">Skip when S1 has more than</span>
          </Toggle>
          <NumericInput
            v-model="s1Limit"
            class="launch-schedule-numeric-input"
            :min="0"
            :max="MAX_S1_LIMIT"
            :disabled="!s1LimitEnabled"
            aria-label="S1 limit"
            stepper
          />
        </div>
        <SliderLine
          v-if="s1LimitEnabled"
          v-model="s1Limit"
          class="launch-schedule-slider"
          :min="0"
          :max="SLIDER_MAX_S1_LIMIT"
          :step="1"
          :ticks="1"
          label="S1 limit"
          snap
        />
      </section>

      <section class="launch-schedule-section launch-schedule-frozen">
        <Toggle v-model="frozen" size="L">
          <span class="launch-schedule-text">Frozen</span>
        </Toggle>
      </section>
    </div>
    <div class="modal-control-buttons">
      <ThemedButton ref="cancelButton" variant="off" text="Cancel" :on-click="cancel" auto-blur />
      <ThemedButton
        v-if="task"
        ref="removeButton"
        variant="danger"
        text="Remove"
        :hold-time="2"
        :on-click="remove"
        auto-blur
      />
      <ThemedButton
        ref="saveButton"
        variant="calm"
        text="Save"
        :on-click="save"
        :disabled="!savable"
        auto-blur
      />
    </div>
  </Modal>
</template>

<script setup lang="ts">
import Modal from '@/components/common/Modal.vue'
import NoteParagraph from '@/components/common/NoteParagraph.vue'
import NumericInput from '@/components/common/NumericInput.vue'
import SliderLine from '@/components/common/SliderLine.vue'
import ChipButton from '@/components/common/ChipButton.vue'
import { type SplitButtonPart } from '@/components/common/SplitButton.vue'
import SwipeSplitButton from '@/components/common/SwipeSplitButton.vue'
import TimePicker from '@/components/common/TimePicker.vue'
import ThemedButton from '@/components/common/ThemedButton.vue'
import Toggle from '@/components/common/Toggle.vue'
import { useToggleStore } from '@/stores/toggle-store.ts'
import { useLaunchScheduleStore } from '@/stores/launch-schedule-store.ts'
import { useSpaceToaster } from '@/stores/toast-store.ts'
import { userApiErrors } from '@/api/user-api-error.ts'
import { errorResponseData } from '@/core-logic/media-error.ts'
import { Log, LogTag } from '@/utils/logger.ts'
import {
  sendUserTaskCreateRequest,
  sendUserTaskRemovalRequest,
  sendUserTaskStateGetRequest,
  sendUserTaskStatusUpdateRequest,
  sendUserTaskUpdateRequest,
} from '@/api/api-client.ts'
import {
  type FlashcardsLaunchOrder,
  type FlashcardsLaunchTask,
  type FlashcardsLaunchTaskRequest,
  type Weekday,
  weekdays,
} from '@/model/user-task.ts'
import { storeToRefs } from 'pinia'
import { computed, ref, watch } from 'vue'

const MIN_COUNT = 1
const MAX_COUNT = 999
const SLIDER_MAX_COUNT = 20
const MAX_S1_LIMIT = 999
const SLIDER_MAX_S1_LIMIT = 20
const DEFAULT_TIME = '08:00'
const DAY_MINUTES = 24 * 60
const DEFAULT_COUNT = 5
const DEFAULT_S1_LIMIT = 5
const DEFAULT_ORDER: FlashcardsLaunchOrder = { field: 'RANDOM' }

const weekdayShortNames: Record<Weekday, string> = {
  MONDAY: 'Mon',
  TUESDAY: 'Tue',
  WEDNESDAY: 'Wed',
  THURSDAY: 'Thu',
  FRIDAY: 'Fri',
  SATURDAY: 'Sat',
  SUNDAY: 'Sun',
}

const dayParts: SplitButtonPart<Weekday>[] = weekdays.map((day) => ({
  value: day,
  label: weekdayShortNames[day],
}))

interface LaunchOrderOption {
  name: string
  order: FlashcardsLaunchOrder
}

const launchOrderOptions: LaunchOrderOption[] = [
  { name: 'Random', order: { field: 'RANDOM' } },
  { name: 'Oldest first', order: { field: 'CREATED', direction: 'ASC' } },
  { name: 'Newest first', order: { field: 'CREATED', direction: 'DESC' } },
  { name: 'A → Z', order: { field: 'FRONT_SIDE', direction: 'ASC' } },
  { name: 'Z → A', order: { field: 'FRONT_SIDE', direction: 'DESC' } },
]

function sameLaunchOrder(a: FlashcardsLaunchOrder, b: FlashcardsLaunchOrder): boolean {
  if (a.field !== b.field) return false
  if (a.field === 'RANDOM') return true
  return (a.direction ?? 'ASC') === (b.direction ?? 'ASC')
}

const toggleStore = useToggleStore()
const toaster = useSpaceToaster()
const launchScheduleStore = useLaunchScheduleStore()
const { launchScheduleOpen } = storeToRefs(toggleStore)
const { task, limits } = storeToRefs(launchScheduleStore)

const maxPerDay = computed(() => limits.value.maxPerDay)
const stepMinutes = computed(() => limits.value.scheduleStepMinutes)
const minGapMinutes = computed(() => limits.value.minScheduleGapMinutes)

const cancelButton = ref<InstanceType<typeof ThemedButton>>()
const removeButton = ref<InstanceType<typeof ThemedButton>>()
const saveButton = ref<InstanceType<typeof ThemedButton>>()

interface FormState {
  everyDay: boolean
  days: Weekday[]
  times: string[]
  count: number
  s1LimitEnabled: boolean
  s1Limit: number
  order: FlashcardsLaunchOrder
  frozen: boolean
}

const everyDay = ref(true)
const days = ref<Weekday[]>([...weekdays])
const times = ref<string[]>([DEFAULT_TIME])
const count = ref<number>(DEFAULT_COUNT)
const s1LimitEnabled = ref(false)
const s1Limit = ref<number>(DEFAULT_S1_LIMIT)
const order = ref<FlashcardsLaunchOrder>(DEFAULT_ORDER)
const frozen = ref(false)
const picking = ref(false)
const draft = ref(DEFAULT_TIME)

const initial = ref<FormState>(stateOf(undefined))

const scheduledDays = computed(() => daysOf(everyDay.value, days.value))

const tooCloseIndexes = computed(
  () =>
    new Set(
      times.value.flatMap((time, index) => (fitsAt(index, minutesOfDay(time)) ? [] : [index])),
    ),
)

const freeTime = computed(() => {
  const last = minutesOfDay(times.value[times.value.length - 1] ?? DEFAULT_TIME)
  const start = nextMark(last + minGapMinutes.value)
  for (let offset = 0; offset < DAY_MINUTES; offset += stepMinutes.value) {
    const candidate = (start + offset) % DAY_MINUTES
    if (fitsAt(times.value.length, candidate)) return candidate
  }
  return undefined
})

const canAddTime = computed(
  () => times.value.length < maxPerDay.value && freeTime.value !== undefined,
)
const draftFits = computed(() => fitsAt(times.value.length, minutesOfDay(draft.value)))

const timesValid = computed(
  () =>
    times.value.length > 0 &&
    times.value.every(isTimeFormatValid) &&
    tooCloseIndexes.value.size === 0 &&
    times.value.length <= maxPerDay.value,
)
// the count and the S1 limit are NumericInputs, which only ever hold a number in range
const valid = computed(() => scheduledDays.value.length > 0 && timesValid.value)

const settingsChanged = computed(() => {
  const init = initial.value
  return (
    scheduledDays.value.join() !== daysOf(init.everyDay, init.days).join() ||
    [...times.value].sort().join() !== [...init.times].sort().join() ||
    count.value !== init.count ||
    s1LimitEnabled.value !== init.s1LimitEnabled ||
    (s1LimitEnabled.value && s1Limit.value !== init.s1Limit) ||
    !sameLaunchOrder(order.value, init.order)
  )
})

const frozenChanged = computed(() => frozen.value !== initial.value.frozen)
const changed = computed(() => settingsChanged.value || frozenChanged.value)
const savable = computed(() => valid.value && (!task.value || changed.value))

function hoursOf(value: string): number {
  return Number(value.slice(0, 2))
}

function minutesOf(value: string): number {
  return Number(value.slice(3, 5))
}

function pad(value: number): string {
  return String(value).padStart(2, '0')
}

function minutesOfDay(value: string): number {
  return hoursOf(value) * 60 + minutesOf(value)
}

function timeOf(minutesOfDay: number): string {
  return `${pad(Math.floor(minutesOfDay / 60))}:${pad(minutesOfDay % 60)}`
}

function isTimeFormatValid(value: string): boolean {
  return /^([01]\d|2[0-3]):[0-5]\d$/.test(value) && minutesOf(value) % stepMinutes.value === 0
}

function clockGap(a: number, b: number): number {
  const diff = Math.abs(a - b) % DAY_MINUTES
  return Math.min(diff, DAY_MINUTES - diff)
}

function fitsAt(index: number, candidate: number): boolean {
  const current = times.value[index]
  if (current !== undefined && minutesOfDay(current) === candidate) return true
  return times.value.every(
    (time, i) => i === index || clockGap(minutesOfDay(time), candidate) >= minGapMinutes.value,
  )
}

function timeValidAt(index: number): boolean {
  return isTimeFormatValid(times.value[index] ?? '') && !tooCloseIndexes.value.has(index)
}

function isPm(value: string): boolean {
  return hoursOf(value) >= 12
}

function hour12Of(value: string): number {
  return hoursOf(value) % 12 || 12
}

function timeText(time: string): string {
  return `${hour12Of(time)}:${pad(minutesOf(time))} ${isPm(time) ? 'PM' : 'AM'}`
}

function togglePicker() {
  picking.value = !picking.value
  if (!picking.value) return
  const free = freeTime.value
  draft.value = times.value.length === 0 || free === undefined ? DEFAULT_TIME : timeOf(free)
}

function addDraft() {
  if (!draftFits.value || !canAddTime.value) return
  times.value = [...times.value, draft.value].sort()
  picking.value = false
}

function nextMark(minutes: number): number {
  return Math.ceil(minutes / stepMinutes.value) * stepMinutes.value
}

function removeTime(index: number) {
  times.value = times.value.filter((_, i) => i !== index)
}

function stateOf(task: FlashcardsLaunchTask | undefined): FormState {
  if (!task) {
    return {
      everyDay: true,
      days: [...weekdays],
      times: [DEFAULT_TIME],
      count: DEFAULT_COUNT,
      s1LimitEnabled: false,
      s1Limit: DEFAULT_S1_LIMIT,
      order: DEFAULT_ORDER,
      frozen: false,
    }
  }
  const scheduled = task.schedule.days.filter((it) => it.times.length > 0)
  const pickedDays = weekdays.filter((day) => scheduled.some((it) => it.day === day))
  const scheduledTimes = scheduled[0]?.times ?? []
  return {
    everyDay: pickedDays.length === weekdays.length,
    days: pickedDays,
    times: scheduledTimes.length > 0 ? [...scheduledTimes].sort() : [DEFAULT_TIME],
    count: task.settings.count,
    s1LimitEnabled: task.settings.s1Limit !== undefined,
    s1Limit: task.settings.s1Limit ?? DEFAULT_S1_LIMIT,
    order: task.settings.order,
    frozen: task.status === 'FROZEN',
  }
}

function resetState() {
  const state = stateOf(task.value)
  initial.value = state
  everyDay.value = state.everyDay
  days.value = [...state.days]
  times.value = [...state.times]
  count.value = state.count
  s1LimitEnabled.value = state.s1LimitEnabled
  s1Limit.value = state.s1Limit
  order.value = state.order
  frozen.value = state.frozen
  picking.value = false
}

function daysOf(everyDay: boolean, picked: Weekday[]): Weekday[] {
  return everyDay ? [...weekdays] : weekdays.filter((day) => picked.includes(day))
}

function toggleEveryDay() {
  everyDay.value = !everyDay.value
  days.value = [...weekdays]
}

function request(): FlashcardsLaunchTaskRequest {
  return {
    type: 'FLASHCARDS_LAUNCH',
    schedule: {
      days: scheduledDays.value.map((day) => ({ day, times: [...times.value].sort() })),
    },
    settings: {
      count: count.value,
      s1Limit: s1LimitEnabled.value ? s1Limit.value : undefined,
      order: order.value,
    },
  }
}

function close() {
  if (launchScheduleOpen.value) toggleStore.toggleLaunchSchedule()
}

function cancel() {
  close()
  resetState()
}

async function save() {
  if (!savable.value) return
  try {
    const setId = launchScheduleStore.setId
    if (setId === undefined) return
    if (!task.value || settingsChanged.value) {
      const response = task.value
        ? await sendUserTaskUpdateRequest(setId, task.value.id, request())
        : await sendUserTaskCreateRequest(setId, request())
      await changeTask(setId, response.data)
    }
    if (task.value && frozenChanged.value) {
      const status = frozen.value ? 'FROZEN' : 'ACTIVE'
      const response = await sendUserTaskStatusUpdateRequest(setId, task.value.id, status)
      await changeTask(setId, response.data)
    }
  } catch (error) {
    Log.error(LogTag.LOGIC, 'Failed to save the launch schedule', error)
    toaster.bakeError(userApiErrors.LAUNCH_SCHEDULE__SAVING_FAILED, errorResponseData(error))
    return
  }
  close()
}

async function changeTask(setId: number, changed: FlashcardsLaunchTask) {
  const state = await sendUserTaskStateGetRequest(setId, changed.id)
  launchScheduleStore.changeTask(changed, state.data)
}

async function remove() {
  try {
    const setId = launchScheduleStore.setId
    if (setId === undefined || !task.value) return
    await sendUserTaskRemovalRequest(setId, task.value.id)
    launchScheduleStore.removeTask()
  } catch (error) {
    Log.error(LogTag.LOGIC, 'Failed to remove the launch schedule', error)
    toaster.bakeError(userApiErrors.LAUNCH_SCHEDULE__REMOVING_FAILED, errorResponseData(error))
    return
  }
  close()
}

watch(launchScheduleOpen, (open) => {
  if (open) resetState()
})
</script>

<style scoped>
/* grows with the sliders and the picker instead of scrolling them out of sight; global, since
   Modal teleports its frame out of this component's scope */
:global(.launch-schedule-modal) {
  --modal-window--height: auto;
  --modal-window--max-height: 90vh;
}

.modal-main-area {
  --split-button--font-size: 14px;
  --split-button--part-padding-y: 10px;
  --split-button--border-radius: 10px;
  --split-button--bg--selected: #494a6c;
  --split-button--bg--selected--hover: #32334a;
  --chip-button--font-size: 14px;
  --chip-button--padding-y: 10px;
  --chip-button--border-radius: 10px;
  --chip-button--bg--selected: #494a6c;
  --chip-button--bg--selected--hover: #32334a;
  --time-picker--font-size: 14px;
  --time-picker--padding-y: 10px;
  --time-picker--border-radius: 10px;
  --time-picker--border-color--focus: #494a6c;
  --time-picker--control-size: 39px;
  --numeric-input--font-size: 14px;
  --numeric-input--height: 39px;
  --numeric-input--border-radius: 10px;
  --numeric-input--border-color--focus: #494a6c;
  --numeric-input--stepper-color: #494a6c;
  --slider-line--color-fill: #494a6c;
  --slider-line--color-thumb: white;
  --toggle--color-off: #c5c9d8;
  --toggle--color-off--hover: #aeb3c6;
  --toggle--color-border-off: #c5c9d8;
  --toggle--color-border-off--hover: #aeb3c6;
  --toggle--color-on: #494a6c;
  --toggle--color-on--hover: #32334a;
  --toggle--color-border-on: #494a6c;
  --toggle--color-border-on--hover: #32334a;
  --toggle--switcher-color: white;
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: flex-start;
  gap: 14px;
}

.launch-schedule-section {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.launch-schedule-section--row {
  flex-direction: row;
  align-items: center;
  flex-wrap: wrap;
  gap: 10px;
}

.launch-schedule-when {
  align-items: baseline;
}

.launch-schedule-text {
  color: #2f3340;
  font-size: 0.9rem;
}

.launch-schedule-days {
  --split-button--part-padding-y: 11px;
}

.launch-schedule-time {
  --chip-button--padding-x: 8px;
  --chip-button--gap: 4px;
  --chip-button--icon-opacity: 0.6;
}

.launch-schedule-time--draft {
  opacity: 0.6;
}

.launch-schedule-time--invalid {
  --chip-button--border-color--selected: #c80f0f;
}

.launch-schedule-time-picker {
  display: flex;
  align-items: center;
  gap: 6px;
}

.launch-schedule-add-time {
  --chip-button--border-width: 2px;
  --chip-button--border-color: var(--calm-button--bg-color);
  --chip-button--color: var(--calm-button--bg-color);
  --chip-button--color--hover: var(--calm-button--bg-color--hover);
  --chip-button--bg: transparent;
  --chip-button--bg--hover: rgb(from var(--calm-button--bg-color) r g b / 0.1);
}

.launch-schedule-slider {
  margin-top: 4px;
}

.launch-schedule-numeric-input {
  --numeric-input--width: 48px;
}

.launch-schedule-error {
  color: #c80f0f;
  font-size: 0.9rem;
}

/* shows the Frozen toggle's state: not a button */
.launch-schedule-frozen-mark {
  display: inline-flex;
  padding: 1px;
  font-size: 1.2rem;
  color: #b8c4d6;
  transition: color 0.2s ease;
}

.launch-schedule-frozen-mark--on {
  color: #1368aa;
}

/* last in the main area, pushed down to just above the buttons when there's room */
.launch-schedule-frozen {
  margin-top: auto;
}

.modal-control-buttons {
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  gap: 10px;
}
</style>
