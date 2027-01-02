<template>
  <Modal
    title="Launch Schedule"
    size="L"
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
        <div class="launch-schedule-row launch-schedule-when">
          <SwipeSplitButton
            :parts="dayParts"
            :selected="days"
            class="launch-schedule-days"
            aria-label="Days"
            fill-width
            @change="(values: Weekday[]) => (days = values)"
          />
          <ChipButton
            :text="daysText"
            class="launch-schedule-days-preset"
            :aria-label="`${daysText}: switch to ${nextPreset.name}`"
            @click="days = [...nextPreset.days]"
          />
          <span class="launch-schedule-text">at</span>
          <ChipButton
            v-for="(time, index) in times"
            :key="time"
            :text="timeText(time)"
            icon="fa-solid fa-xmark"
            icon-position="right"
            class="launch-schedule-time"
            :class="{ 'launch-schedule-time--invalid': !timeValidAt(index) }"
            :aria-label="`Remove ${timeText(time)}`"
            selected
            @click="removeTime(index)"
          />
          <ChipButton
            v-if="picking && canAddTime"
            :text="timeText(draft)"
            icon="fa-solid fa-xmark"
            icon-position="right"
            class="launch-schedule-time launch-schedule-time--draft"
            :aria-label="`Discard ${timeText(draft)}`"
            aria-expanded="true"
            selected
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
        <div class="launch-schedule-row">
          <label class="launch-schedule-text" for="launch-schedule-count">Move</label>
          <NumericInput
            id="launch-schedule-count"
            v-model="count"
            class="launch-schedule-numeric-input"
            :min="MIN_COUNT"
            :max="MAX_COUNT"
            stepper
          />
          <ChipButton
            :text="currentOrder.phrase"
            class="launch-schedule-order-preset"
            :aria-label="`Order ${currentOrder.name}: switch to ${nextOrder.name}`"
            @click="order = nextOrder.order"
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
          label="Flashcards to move"
          snap
        />
      </section>

      <section class="launch-schedule-row" aria-label="Order">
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
        <div class="launch-schedule-row">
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
import Modal from '@/shared/ui/overlays/Modal.vue'
import NoteParagraph from '@/shared/ui/hints/NoteParagraph.vue'
import NumericInput from '@/shared/ui/inputs/NumericInput.vue'
import SliderLine from '@/shared/ui/inputs/SliderLine.vue'
import ChipButton from '@/shared/ui/buttons/ChipButton.vue'
import { type SplitButtonPart } from '@/shared/ui/buttons/SplitButton.vue'
import SwipeSplitButton from '@/shared/ui/buttons/SwipeSplitButton.vue'
import TimePicker from '@/shared/ui/inputs/pickers/TimePicker.vue'
import ThemedButton from '@/shared/ui/buttons/ThemedButton.vue'
import Toggle from '@/shared/ui/inputs/Toggle.vue'
import { useGalleryToggleStore } from '@/features/gallery/gallery-toggle-store.ts'
import { useLaunchScheduleStore } from '@/features/gallery/waiting-room/launch-schedule/launch-schedule-store.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'
import { errorResponseData } from '@/shared/api/api-error.ts'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import {
  sendUserTaskCreateRequest,
  sendUserTaskRemovalRequest,
  sendUserTaskStateGetRequest,
  sendUserTaskUpdateRequest,
} from '@/features/gallery/waiting-room/launch-schedule/user-task-api.ts'
import {
  type FlashcardsLaunchOrder,
  type FlashcardsLaunchTask,
  type UserTaskCreateRequest,
  type UserTaskState,
  UserTaskStatus,
  UserTaskType,
  type UserTaskUpdateRequest,
  type Weekday,
  weekdays,
} from '@/features/gallery/waiting-room/launch-schedule/user-task.ts'
import { storeToRefs } from 'pinia'
import { computed, ref, watch } from 'vue'

const MIN_COUNT = 1
const MAX_COUNT = 999
const SLIDER_MAX_COUNT = 20
const MAX_S1_LIMIT = 999
const SLIDER_MAX_S1_LIMIT = 20
const PICKER_START_TIME = '08:00'
const DAY_MINUTES = 24 * 60
const DEFAULT_COUNT = 5
const DEFAULT_S1_LIMIT = 5
const DEFAULT_ORDER: FlashcardsLaunchOrder = { field: 'RANDOM', direction: null }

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
  // the option inside the sentence "Move 5 [random] flashcards"
  phrase: string
  order: FlashcardsLaunchOrder
}

const launchOrderOptions: LaunchOrderOption[] = [
  { name: 'Random', phrase: 'random', order: { field: 'RANDOM', direction: null } },
  { name: 'Oldest first', phrase: 'oldest', order: { field: 'CREATED', direction: 'ASC' } },
  { name: 'Newest first', phrase: 'newest', order: { field: 'CREATED', direction: 'DESC' } },
  { name: 'A → Z', phrase: 'A → Z', order: { field: 'FRONT_SIDE', direction: 'ASC' } },
  { name: 'Z → A', phrase: 'Z → A', order: { field: 'FRONT_SIDE', direction: 'DESC' } },
]

const orderIndex = computed(() =>
  Math.max(
    0,
    launchOrderOptions.findIndex((option) => sameLaunchOrder(option.order, order.value)),
  ),
)
const currentOrder = computed(() => launchOrderOptions[orderIndex.value]!)
const nextOrder = computed(
  () => launchOrderOptions[(orderIndex.value + 1) % launchOrderOptions.length]!,
)

function sameLaunchOrder(a: FlashcardsLaunchOrder, b: FlashcardsLaunchOrder): boolean {
  if (a.field !== b.field) return false
  if (a.field === 'RANDOM') return true
  return (a.direction ?? 'ASC') === (b.direction ?? 'ASC')
}

const toggleStore = useGalleryToggleStore()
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
  days: Weekday[]
  times: string[]
  count: number
  s1LimitEnabled: boolean
  s1Limit: number
  order: FlashcardsLaunchOrder
  frozen: boolean
}

const days = ref<Weekday[]>([...weekdays])
const times = ref<string[]>([])
const count = ref(DEFAULT_COUNT)
const s1LimitEnabled = ref(false)
const s1Limit = ref(DEFAULT_S1_LIMIT)
const order = ref<FlashcardsLaunchOrder>(DEFAULT_ORDER)
const frozen = ref(false)
const picking = ref(false)
const draft = ref(PICKER_START_TIME)

const initial = ref<FormState>(stateOf(undefined))

const scheduledDays = computed(() => daysInOrder(days.value))

const weekdayNames: Record<Weekday, string> = {
  MONDAY: 'Monday',
  TUESDAY: 'Tuesday',
  WEDNESDAY: 'Wednesday',
  THURSDAY: 'Thursday',
  FRIDAY: 'Friday',
  SATURDAY: 'Saturday',
  SUNDAY: 'Sunday',
}

interface DaysPreset {
  name: string
  days: Weekday[]
}

const daysPresets: DaysPreset[] = [
  { name: 'Every day', days: [...weekdays] },
  { name: 'Every other day', days: ['MONDAY', 'WEDNESDAY', 'FRIDAY', 'SUNDAY'] },
  { name: 'Every weekday', days: ['MONDAY', 'TUESDAY', 'WEDNESDAY', 'THURSDAY', 'FRIDAY'] },
  { name: 'Every weekend', days: ['SATURDAY', 'SUNDAY'] },
  { name: 'When pigs fly', days: [] },
]

const presetIndex = computed(() =>
  daysPresets.findIndex(
    (preset) =>
      preset.days.length === scheduledDays.value.length &&
      preset.days.every((day) => scheduledDays.value.includes(day)),
  ),
)

const nextPreset = computed(() => daysPresets[(presetIndex.value + 1) % daysPresets.length]!)

const daysText = computed(() => {
  const picked = scheduledDays.value
  const preset = daysPresets[presetIndex.value]
  if (preset) return preset.name
  if (picked.length === 1) return `Every ${weekdayNames[picked[0]!]}`
  if (picked.length === 2)
    return `On ${weekdayShortNames[picked[0]!]} and ${weekdayShortNames[picked[1]!]}`
  if (picked.length === weekdays.length - 1) {
    const missing = weekdays.find((day) => !picked.includes(day))!
    return `Every day but ${weekdayNames[missing]}`
  }
  return `${picked.length} days a week`
})

const tooCloseIndexes = computed(
  () =>
    new Set(
      times.value.flatMap((time, index) => (fitsAt(index, minutesOfDay(time)) ? [] : [index])),
    ),
)

const freeTime = computed(() => {
  const last = minutesOfDay(times.value[times.value.length - 1] ?? PICKER_START_TIME)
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
    times.value.length <= maxPerDay.value &&
    tooCloseIndexes.value.size === 0,
)

const valid = computed(() => scheduledDays.value.length > 0 && timesValid.value)

const statusChanged = computed(() => frozen.value !== initial.value.frozen)

const scheduleChanged = computed(
  () =>
    scheduledDays.value.join() !== daysInOrder(initial.value.days).join() ||
    times.value.join() !== initial.value.times.join(),
)

const settingsChanged = computed(() => {
  const init = initial.value
  return (
    count.value !== init.count ||
    s1LimitEnabled.value !== init.s1LimitEnabled ||
    (s1LimitEnabled.value && s1Limit.value !== init.s1Limit) ||
    !sameLaunchOrder(order.value, init.order)
  )
})

const changed = computed(
  () => statusChanged.value || scheduleChanged.value || settingsChanged.value,
)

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
  draft.value = times.value.length === 0 || free === undefined ? PICKER_START_TIME : timeOf(free)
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
      days: [...weekdays],
      times: [],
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
    days: pickedDays,
    times: [...scheduledTimes].sort(),
    count: task.settings.count,
    s1LimitEnabled: task.settings.s1Limit !== null,
    s1Limit: task.settings.s1Limit ?? DEFAULT_S1_LIMIT,
    order: task.settings.order,
    frozen: task.status === UserTaskStatus.FROZEN,
  }
}

function resetState() {
  const state = stateOf(task.value)
  initial.value = state
  days.value = [...state.days]
  times.value = [...state.times]
  count.value = state.count
  s1LimitEnabled.value = state.s1LimitEnabled
  s1Limit.value = state.s1Limit
  order.value = state.order
  frozen.value = state.frozen
  picking.value = false
}

function daysInOrder(picked: Weekday[]): Weekday[] {
  return weekdays.filter((day) => picked.includes(day))
}

function createRequest(): UserTaskCreateRequest {
  return {
    type: UserTaskType.FLASHCARDS_LAUNCH,
    status: frozen.value ? UserTaskStatus.FROZEN : UserTaskStatus.ACTIVE,
    schedule: {
      days: scheduledDays.value.map((day) => ({ day, times: [...times.value] })),
    },
    settings: {
      count: count.value,
      s1Limit: s1LimitEnabled.value ? s1Limit.value : null,
      order: order.value,
    },
  }
}

function updateRequest(): UserTaskUpdateRequest {
  const { type, status, schedule, settings } = createRequest()
  const changes = {
    ...(statusChanged.value && { status }),
    ...(scheduleChanged.value && { schedule }),
  }
  return settingsChanged.value ? { ...changes, type, settings } : changes
}

function close() {
  if (launchScheduleOpen.value) toggleStore.toggleLaunchSchedule()
}

function cancel() {
  close()
  resetState()
}

async function save() {
  const setId = launchScheduleStore.setId
  if (setId === undefined || !savable.value) return
  try {
    const saved = await sendChanges(setId)
    const state = await loadTaskState(setId, saved.id)
    if (launchScheduleStore.setId === setId) launchScheduleStore.changeTask(saved, state)
    close()
  } catch (error) {
    Log.error(LogTag.LOGIC, 'Failed to save the launch schedule', error)
    toaster.bakeError(userApiErrors.LAUNCH_SCHEDULE__SAVING_FAILED, errorResponseData(error))
  }
}

async function sendChanges(setId: number): Promise<FlashcardsLaunchTask> {
  const response = task.value
    ? await sendUserTaskUpdateRequest(setId, task.value.id, updateRequest())
    : await sendUserTaskCreateRequest(setId, createRequest())
  return response.data
}

async function loadTaskState(setId: number, id: number): Promise<UserTaskState | undefined> {
  try {
    return (await sendUserTaskStateGetRequest(setId, id)).data
  } catch (error) {
    Log.error(LogTag.LOGIC, 'Failed to load the launch schedule state', error)
    toaster.bakeError(userApiErrors.LAUNCH_SCHEDULE__NEXT_RUN_FAILED, errorResponseData(error))
    return undefined
  }
}

async function remove() {
  const setId = launchScheduleStore.setId
  if (setId === undefined || !task.value) return
  try {
    await sendUserTaskRemovalRequest(setId, task.value.id)
    if (launchScheduleStore.setId === setId) launchScheduleStore.removeTask()
    close()
  } catch (error) {
    Log.error(LogTag.LOGIC, 'Failed to remove the launch schedule', error)
    toaster.bakeError(userApiErrors.LAUNCH_SCHEDULE__REMOVING_FAILED, errorResponseData(error))
  }
}

watch(launchScheduleOpen, (open) => {
  if (open) resetState()
})
</script>

<style scoped>
.modal-main-area {
  --note-paragraph--bg-color: #32334a;
  --note-paragraph--border-radius: 10px;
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

.launch-schedule-row {
  display: flex;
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

.launch-schedule-days-preset,
.launch-schedule-order-preset {
  --chip-button--bg: transparent;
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
