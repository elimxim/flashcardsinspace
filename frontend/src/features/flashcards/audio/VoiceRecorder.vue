<template>
  <div class="voice-recorder voice-recorder--theme">
    <AwesomeButton
      icon="fa-solid fa-microphone"
      label="Voice options"
      class="voice-recorder-button voice-recorder-button--mic"
      style="height: 100%"
      :on-click="toggleControls"
      :active="expanded"
      square
    />
    <transition name="voice-controls-slide">
      <div v-if="expanded" class="voice-recorder-controls-wrapper">
        <div v-if="!isSupported" class="voice-warning-text">
          Your browser doesn’t support voice recording
        </div>
        <div v-else class="voice-recorder-controls">
          <AwesomeButton
            v-if="!isRecording || isPaused"
            icon="fa-solid fa-play"
            :label="isPaused ? 'Continue recording' : 'Record'"
            class="voice-recorder-button"
            :on-click="isPaused ? resumeRecording : startRecording"
          />
          <AwesomeButton
            v-if="isRecording && !isPaused"
            icon="fa-solid fa-pause"
            label="Pause recording"
            class="voice-recorder-button"
            :on-click="pauseRecording"
          />
          <AwesomeButton
            icon="fa-solid fa-stop"
            label="Stop recording"
            class="voice-recorder-button"
            :disabled="!isRecording"
            :on-click="stopRecording"
          />
          <div class="voice-recorder-time">
            {{ recordingTime }}
          </div>
          <AwesomeButton
            icon="fa-solid fa-trash"
            label="Remove the voice"
            class="voice-recorder-button"
            :disabled="!audioBlob || isRecording"
            :on-click="removeRecording"
          />
        </div>
      </div>
    </transition>
    <VoicePlayer
      class="voice-recorder-button voice-recorder-button--play"
      :audio-blob="isRecording ? undefined : audioBlob"
    />
  </div>
</template>

<script lang="ts" setup>
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import VoicePlayer from '@/features/flashcards/audio/VoicePlayer.vue'
import { ref, computed, onBeforeUnmount, shallowRef, watch } from 'vue'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { useSpaceToaster } from '@/shared/ui/toasts/toast-store.ts'
import { userApiErrors } from '@/shared/api/user-api-error.ts'

interface Recording {
  recorder: MediaRecorder
  finished: Promise<void>
  discard: () => void
}

const audioBlob = defineModel<Blob | undefined>('audio-blob', { required: true })
const expanded = defineModel<boolean>('expanded', { default: false })

const props = withDefaults(
  defineProps<{
    maxDuration?: number
  }>(),
  {
    maxDuration: 20 * 1000,
  },
)

const toaster = useSpaceToaster()

const recording = shallowRef<Recording>()
const isRecording = computed(() => !!recording.value)
const isPaused = ref(false)

const startTime = ref<number>(0)
const elapsedMs = ref<number>(0)
let timerIntervalId: number | undefined
let microphoneRequest: AbortController | undefined

const mimeCandidates: string[] = [
  'audio/mp4',
  'audio/webm;codecs=opus',
  'audio/ogg;codecs=opus',
  'audio/webm',
  'audio/ogg',
]

const isSupported = computed(() => {
  return (
    typeof window !== 'undefined' &&
    'MediaRecorder' in window &&
    typeof navigator !== 'undefined' &&
    !!navigator.mediaDevices?.getUserMedia
  )
})

const recordingTime = computed(() => {
  const s = Math.floor(elapsedMs.value / 1000)
  const mm = String(Math.floor(s / 60)).padStart(2, '0')
  const ss = String(s % 60).padStart(2, '0')
  return `${mm}:${ss}`
})

function pickAudioMimeType(): string | undefined {
  for (const mime of mimeCandidates) {
    try {
      if (window.MediaRecorder.isTypeSupported?.(mime)) {
        return mime
      }
    } catch {
      console.info(`${mime} is not supported`)
    }
  }
}

async function openMicrophone(): Promise<MediaStream> {
  const constraints: MediaStreamConstraints = {
    audio: {
      echoCancellation: true,
      noiseSuppression: true,
      autoGainControl: true,
      channelCount: 1,
    },
  }

  try {
    return await navigator.mediaDevices.getUserMedia(constraints)
  } catch (error) {
    // a second request would only ask the user again
    if (error instanceof DOMException && error.name === 'NotAllowedError') throw error
    Log.error(LogTag.SYSTEM, 'Advanced constraints failed, falling back to basic audio', error)
    return await navigator.mediaDevices.getUserMedia({ audio: true })
  }
}

function closeMicrophone(stream: MediaStream) {
  stream.getTracks().forEach((track) => track.stop())
}

function startTimer() {
  stopTimer()
  startTime.value = performance.now() - elapsedMs.value
  timerIntervalId = window.setInterval(() => {
    elapsedMs.value = performance.now() - startTime.value
  }, 250)
}

function stopTimer() {
  if (timerIntervalId) {
    clearInterval(timerIntervalId)
    timerIntervalId = undefined
  }
}

function toggleControls() {
  cancelMicrophoneRequest()
  if (isRecording.value) pauseRecording()
  expanded.value = !expanded.value
}

async function startRecording() {
  if (!isSupported.value || microphoneRequest || isRecording.value) return

  const request = new AbortController()
  microphoneRequest = request
  let stream: MediaStream | undefined
  try {
    stream = await openMicrophone()
    // the window may be closed while the browser asks the user
    if (request.signal.aborted) {
      closeMicrophone(stream)
      return
    }
    recording.value = record(stream)
    elapsedMs.value = 0
    startTimer()
  } catch (error) {
    if (stream) closeMicrophone(stream)
    if (request.signal.aborted) return
    Log.error(LogTag.SYSTEM, 'Failed to start recording', error)
    toaster.bakeError(userApiErrors.AUDIO__RECORDING_FAILED)
  } finally {
    if (microphoneRequest === request) microphoneRequest = undefined
  }
}

function cancelMicrophoneRequest() {
  microphoneRequest?.abort()
  microphoneRequest = undefined
}

function createRecorder(stream: MediaStream): MediaRecorder {
  const mimeType = pickAudioMimeType()
  try {
    return new MediaRecorder(stream, { mimeType, audioBitsPerSecond: 128000 })
  } catch (error) {
    Log.error(LogTag.SYSTEM, 'High bitrate not supported, falling back to default', error)
    return new MediaRecorder(stream, { mimeType })
  }
}

function record(stream: MediaStream): Recording {
  const recorder = createRecorder(stream)
  const chunks: Blob[] = []

  recorder.ondataavailable = (e: BlobEvent) => {
    if (e.data.size > 0) chunks.push(e.data)
  }

  recorder.onstop = () => {
    closeMicrophone(stream)
    endRecording()
    // without any sound the previous voice stays
    if (chunks.length > 0) audioBlob.value = new Blob(chunks, { type: recorder.mimeType })
    Log.log(LogTag.LOGIC, `Audio recorded: ${audioSize()} KB`)
  }

  recorder.start(1000)

  return {
    recorder,
    // comes after onstop, so the voice is already there
    finished: new Promise((resolve) => {
      recorder.addEventListener('stop', () => resolve(), { once: true })
    }),
    discard: () => {
      recorder.onstop = null
      recorder.stop()
      closeMicrophone(stream)
    },
  }
}

function endRecording() {
  recording.value = undefined
  isPaused.value = false
  stopTimer()
}

function pauseRecording() {
  if (!recording.value) return
  recording.value.recorder.pause()
  isPaused.value = true
  stopTimer()
}

function resumeRecording() {
  if (!recording.value) return
  recording.value.recorder.resume()
  isPaused.value = false
  startTimer()
}

async function stopRecording() {
  if (!recording.value) return
  const { recorder, finished } = recording.value
  if (recorder.state !== 'inactive') recorder.stop()
  await finished
}

function removeRecording() {
  audioBlob.value = undefined
  elapsedMs.value = 0
}

function audioSize() {
  return audioBlob.value ? (audioBlob.value.size / 1024).toFixed(1) : '0.0'
}

function resetState() {
  cancelMicrophoneRequest()
  recording.value?.discard()
  endRecording()
  elapsedMs.value = 0
}

watch(elapsedMs, (newVal) => {
  if (isRecording.value && newVal >= props.maxDuration) {
    stopRecording()
  }
})

onBeforeUnmount(() => {
  resetState()
})

defineExpose({
  isRecording,
  stopRecording,
  resetState,
})
</script>

<style scoped>
.voice-recorder--theme {
  --v-recorder--time--color: var(--voice-recorder--time--color, rgba(0, 0, 0, 0.9));
  --v-recorder--time--bg: var(--voice-recorder--time--bg, rgba(255, 255, 255, 0.52));
  --v-recorder--controls--bg: var(--voice-recorder--controls--bg, rgba(87, 87, 87, 0.15));
  --v-recorder--button--color: var(--voice-recorder--button--color, rgba(87, 87, 87, 0.86));
  --v-recorder--button--color--hover: var(
    --voice-recorder--button--color--hover,
    rgba(0, 0, 0, 0.9)
  );
  --v-recorder--button--color--active: var(
    --voice-recorder--button--color--active,
    rgba(0, 0, 0, 0.9)
  );
  --v-recorder--button--color--disabled: var(
    --voice-recorder--button--color--disabled,
    rgba(202, 202, 202, 0.9)
  );
  --v-recorder--mic-button--bg--hover: var(
    --voice-recorder--mic-button--bg--hover,
    rgba(87, 87, 87, 0.12)
  );
  --v-recorder--mic-button--bg--active: var(
    --voice-recorder--mic-button--bg--active,
    rgba(87, 87, 87, 0.18)
  );
  --v-recorder--play-button--bg--hover: var(
    --voice-recorder--play-button--bg--hover,
    rgba(87, 87, 87, 0.12)
  );
  --v-recorder--play-button--bg--active: var(
    --voice-recorder--play-button--bg--active,
    rgba(87, 87, 87, 0.18)
  );
  --v-recorder--warning-text--color: var(--voice-recorder--warning-text--color, #404040);
}

.voice-recorder {
  position: relative;
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 6px;
  width: fit-content;
  height: 40px;
  border-radius: 999px;
  transition: width 0.3s ease-out;
}

.voice-warning-text {
  font-size: 0.9rem;
  color: var(--v-recorder--warning-text--color);
}

.voice-recorder-controls {
  display: flex;
  flex-direction: row;
  align-items: center;
  gap: 10px;
  background: var(--v-recorder--controls--bg);
  border-radius: 999px;
  padding: 4px 8px;
}

.voice-recorder-button {
  --awesome-button--icon--size: 22px;
  --awesome-button--icon--color: var(--v-recorder--button--color);
  --awesome-button--icon--color--hover: var(--v-recorder--button--color--hover);
  --awesome-button--icon--color--active: var(--v-recorder--button--color--active);
  --awesome-button--icon--color--disabled: var(--v-recorder--button--color--disabled);
  --awesome-button--border-radius: 999px;
  --awesome-button--padding: 4px;
}

.voice-recorder-button--mic {
  --awesome-button--bg--hover: var(--v-recorder--mic-button--bg--hover);
  --awesome-button--bg--active: var(--v-recorder--mic-button--bg--active);
}

.voice-recorder-button--play {
  --awesome-button--bg--hover: var(--v-recorder--play-button--bg--hover);
  --awesome-button--bg--active: var(--v-recorder--play-button--bg--active);
}

.voice-recorder-time {
  font-size: 0.9rem;
  letter-spacing: 0.05em;
  color: var(--v-recorder--time--color);
  background: var(--v-recorder--time--bg);
  border-radius: 999px;
  text-align: center;
  text-wrap: nowrap;
  padding: 3px 16px;
}

.voice-recorder-controls-wrapper {
  overflow: hidden;
  max-width: max-content;
}

.voice-controls-slide-enter-active,
.voice-controls-slide-leave-active {
  transition:
    max-width 0.3s ease-out,
    opacity 0.3s ease-out;
}

.voice-controls-slide-enter-from {
  max-width: 0;
  opacity: 0;
}

.voice-controls-slide-enter-to {
  max-width: 200px;
  opacity: 1;
}

.voice-controls-slide-leave-from {
  max-width: 200px;
  opacity: 1;
}

.voice-controls-slide-leave-to {
  max-width: 0;
  opacity: 0;
}
</style>
