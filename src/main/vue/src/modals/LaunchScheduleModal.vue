<template>
  <Modal
    title="Launch Schedule"
    :visible="launchScheduleOpen"
    :exit-button="cancelButton"
    :enter-button="saveButton"
    :delete-button="task ? removeButton : undefined"
  >
    <template v-if="task" #controls-left>
      <AwesomeButton
        icon="fa-solid fa-snowflake"
        class="launch-schedule-freeze-button"
        :class="{ 'launch-schedule-freeze-button--on': frozen }"
        :tooltip="frozen ? 'Frozen: click to unfreeze' : 'Freeze'"
        tooltip-position="bottom-right"
        :on-click="toggleFrozen"
      />
    </template>
    <div class="modal-main-area">
      <NoteParagraph>
        Moves new flashcards from the Waiting Room to Stage 1 on the days and times you pick. Set
        how many and in what order, and it runs on its own.
      </NoteParagraph>

      <section class="launch-schedule-section">
        <div class="launch-schedule-section launch-schedule-section--row">
          <ChipButton text="Every day" :selected="everyDay" toggle @click="toggleEveryDay" />
          <span class="launch-schedule-hint">at</span>
          <ChipButton
            v-for="(time, index) in times"
            :key="time"
            :text="timeText(time)"
            icon="fa-solid fa-xmark"
            icon-position="right"
            selected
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
            class="launch-schedule-draft"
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
        <SwipeSplitButton
          v-if="!everyDay"
          :parts="dayParts"
          :selected="days"
          class="launch-schedule-days"
          aria-label="Days"
          fill-width
          @change="(values: Weekday[]) => (days = values)"
        />

        <div
          v-if="picking && canAddTime"
          class="launch-schedule-time"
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

      <section class="launch-schedule-section launch-schedule-section--row">
        <label class="launch-schedule-label" for="launch-schedule-count">Move</label>
        <input
          id="launch-schedule-count"
          v-model.number="count"
          class="launch-schedule-input launch-schedule-input--number"
          :class="{ 'launch-schedule-input--invalid': !countValid }"
          type="number"
          min="1"
          :max="MAX_COUNT"
          inputmode="numeric"
        />
        <label class="launch-schedule-hint" for="launch-schedule-count">flashcards</label>
      </section>

      <span v-if="times.length > maxPerDay" class="launch-schedule-error">
        At most {{ maxPerDay }} {{ maxPerDay === 1 ? 'time' : 'times' }} a day: remove a time
      </span>

      <section class="launch-schedule-section">
        <span class="launch-schedule-label">Order</span>
        <div class="launch-schedule-chips">
          <button
            v-for="option in launchOrderOptions"
            :key="option.name"
            type="button"
            class="launch-schedule-chip launch-schedule-chip--wide"
            :class="{ 'launch-schedule-chip--on': sameLaunchOrder(order, option.order) }"
            @click="order = option.order"
          >
            {{ option.name }}
          </button>
        </div>
      </section>

      <section class="launch-schedule-section launch-schedule-section--row">
        <Toggle v-model="s1LimitEnabled" size="M" reverse>
          <span class="launch-schedule-toggle-label">Skip when S1 has more than</span>
        </Toggle>
        <input
          v-model.number="s1Limit"
          class="launch-schedule-input launch-schedule-input--number"
          :class="{ 'launch-schedule-input--invalid': !s1LimitValid }"
          type="number"
          min="0"
          :max="MAX_S1_LIMIT"
          inputmode="numeric"
          :disabled="!s1LimitEnabled"
          aria-label="S1 limit"
        />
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
import ChipButton from '@/components/common/ChipButton.vue'
import { type SplitButtonPart } from '@/components/common/SplitButton.vue'
import SwipeSplitButton from '@/components/common/SwipeSplitButton.vue'
import TimePicker from '@/components/common/TimePicker.vue'
import ThemedButton from '@/components/common/ThemedButton.vue'
import Toggle from '@/components/common/Toggle.vue'
import AwesomeButton from '@/components/common/AwesomeButton.vue'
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

const MAX_COUNT = 999
const MAX_S1_LIMIT = 9999
const DEFAULT_TIME = '09:00'
const DAY_MINUTES = 24 * 60
const DEFAULT_COUNT = 10
const DEFAULT_S1_LIMIT = 30
const DEFAULT_ORDER: FlashcardsLaunchOrder = { field: 'CREATED', direction: 'ASC' }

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
  { name: 'Oldest first', order: { field: 'CREATED', direction: 'ASC' } },
  { name: 'Newest first', order: { field: 'CREATED', direction: 'DESC' } },
  { name: 'A → Z', order: { field: 'FRONT_SIDE', direction: 'ASC' } },
  { name: 'Z → A', order: { field: 'FRONT_SIDE', direction: 'DESC' } },
  { name: 'Random', order: { field: 'RANDOM' } },
]

/** Whether two orders sort the same way: no direction is ascending, and RANDOM has none */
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

// the server takes times on its marks only, at least the gap apart, and so many a day
const maxPerDay = computed(() => limits.value.maxPerDay)
const stepMinutes = computed(() => limits.value.scheduleStepMinutes)
const minGapMinutes = computed(() => limits.value.minScheduleGapMinutes)

const cancelButton = ref<InstanceType<typeof ThemedButton>>()
const removeButton = ref<InstanceType<typeof ThemedButton>>()
const saveButton = ref<InstanceType<typeof ThemedButton>>()

interface FormState {
  everyDay: boolean
  // the days picked in the day bar; all of them whenever "Every day" is switched
  days: Weekday[]
  // "HH:mm", the same on every chosen day
  times: string[]
  count: number | string
  s1LimitEnabled: boolean
  s1Limit: number | string
  order: FlashcardsLaunchOrder
  frozen: boolean
}

const everyDay = ref(true)
const days = ref<Weekday[]>([...weekdays])
const times = ref<string[]>([DEFAULT_TIME])
// an emptied number input gives an empty string
const count = ref<number | string>(DEFAULT_COUNT)
const s1LimitEnabled = ref(false)
const s1Limit = ref<number | string>(DEFAULT_S1_LIMIT)
const order = ref<FlashcardsLaunchOrder>(DEFAULT_ORDER)
const frozen = ref(false)
// the "+ Time" row, and the time it would add
const picking = ref(false)
const draft = ref(DEFAULT_TIME)

const initial = ref<FormState>(stateOf(undefined))

/** The days the schedule runs on */
const scheduledDays = computed(() => daysOf(everyDay.value, days.value))

/**
 * The pickers offer only times at least the gap from the others, so this catches
 * a schedule saved under other limits
 */
const tooCloseIndexes = computed(
  () =>
    new Set(
      times.value.flatMap((time, index) => (fitsAt(index, minutesOfDay(time)) ? [] : [index])),
    ),
)

/** The first mark after the last time, around the clock, that fits a new time */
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
const countValid = computed(() => isIntegerIn(count.value, 1, MAX_COUNT))
const s1LimitValid = computed(
  () => !s1LimitEnabled.value || isIntegerIn(s1Limit.value, 0, MAX_S1_LIMIT),
)
const valid = computed(
  () =>
    scheduledDays.value.length > 0 && timesValid.value && countValid.value && s1LimitValid.value,
)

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

// a new schedule can be saved as it opens, with its defaults; an existing one once changed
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

/** Minutes between two times of day, the short way round the clock */
function clockGap(a: number, b: number): number {
  const diff = Math.abs(a - b) % DAY_MINUTES
  return Math.min(diff, DAY_MINUTES - diff)
}

/**
 * Whether the time at [index] may be [candidate]: at least the gap from every other time.
 * Times are the same on every chosen day, so the gap is kept across midnight too, whatever
 * the days: a day added later can't make the times too close. The server allows a bit more
 * when the next day isn't chosen; the current time always fits, so a picker never loses it.
 */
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

// the form keeps "HH:mm"; the pickers show it on a 12-hour clock
function isPm(value: string): boolean {
  return hoursOf(value) >= 12
}

function hour12Of(value: string): number {
  return hoursOf(value) % 12 || 12
}

/** "9:00 AM" */
function timeText(time: string): string {
  return `${hour12Of(time)}:${pad(minutesOf(time))} ${isPm(time) ? 'PM' : 'AM'}`
}

/** Opens on the first free time after the last one, so the time to add always fits */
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

/** The first mark at or after [minutes] */
function nextMark(minutes: number): number {
  return Math.ceil(minutes / stepMinutes.value) * stepMinutes.value
}

function removeTime(index: number) {
  times.value = times.value.filter((_, i) => i !== index)
}

function isIntegerIn(value: number | string, min: number, max: number): boolean {
  return typeof value === 'number' && Number.isInteger(value) && value >= min && value <= max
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

/** In week order, so two picks of the same days compare equal */
function daysOf(everyDay: boolean, picked: Weekday[]): Weekday[] {
  return everyDay ? [...weekdays] : weekdays.filter((day) => picked.includes(day))
}

function toggleFrozen() {
  frozen.value = !frozen.value
}

/** The day bar shows up with every day picked, whatever was picked before */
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
      count: Number(count.value),
      s1Limit: s1LimitEnabled.value ? Number(s1Limit.value) : undefined,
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

/** With the state, which already reflects the change */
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
.modal-main-area {
  /* the gallery sort menu's split buttons, for every button and picker in the form */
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

.launch-schedule-label {
  color: #2f3340;
  font-size: 1rem;
  font-weight: 600;
}

.launch-schedule-hint {
  color: #6b6f7b;
  font-size: 0.9rem;
}

.launch-schedule-toggle-label {
  color: #2f3340;
  font-size: 1rem;
}

.launch-schedule-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.launch-schedule-chip {
  min-width: 48px;
  height: 34px;
  padding: 0 10px;
  border: 2px solid #dde2ef;
  border-radius: 999px;
  background: transparent;
  color: #6b6f7b;
  font-size: 0.9rem;
  cursor: pointer;
  transition:
    background-color 0.15s ease-in-out,
    border-color 0.15s ease-in-out,
    color 0.15s ease-in-out;
}

.launch-schedule-chip--wide {
  padding: 0 14px;
}

.launch-schedule-chip:hover {
  border-color: #9dcee2;
  color: #1368aa;
}

.launch-schedule-chip:disabled,
.launch-schedule-chip:disabled:hover {
  border-color: #dde2ef;
  color: #6b6f7b;
  opacity: 0.4;
  cursor: not-allowed;
}

.launch-schedule-chip--on,
.launch-schedule-chip--on:hover {
  border-color: #1368aa;
  background: #1368aa;
  color: #ffffff;
}

.launch-schedule-days {
  --split-button--part-padding-y: 11px;
}

/* a time saved under other limits, too close to another */
.launch-schedule-time--invalid {
  --chip-button--border-color--selected: #c80f0f;
}

/* a time not added yet */
.launch-schedule-draft {
  opacity: 0.6;
}

.launch-schedule-input {
  height: 38px;
  padding: 0 10px;
  border: 2px solid #b8c4d6;
  border-radius: 4px;
  background: #f9f9f9;
  color: #45454a;
  font-size: 1rem;
}

.launch-schedule-input:hover,
.launch-schedule-input:focus {
  outline: none;
  border-color: #007bff;
}

.launch-schedule-time {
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

.launch-schedule-input--number {
  width: 84px;
}

.launch-schedule-input--invalid {
  border-color: #c80f0f;
}

.launch-schedule-input:disabled {
  opacity: 0.5;
  border-color: #b8c4d6;
}

.launch-schedule-error {
  color: #c80f0f;
  font-size: 0.9rem;
}

.launch-schedule-freeze-button {
  --awesome-button--icon--color: #b8c4d6;
  --awesome-button--icon--color--hover: #1368aa;
}

.launch-schedule-freeze-button--on {
  --awesome-button--icon--color: #1368aa;
}

.modal-control-buttons {
  display: flex;
  flex-direction: row;
  justify-content: space-between;
  gap: 10px;
}
</style>
