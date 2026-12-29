<template>
  <div class="voice-player">
    <AwesomeButton
      icon="fa-solid fa-volume-high"
      class="voice-player-button"
      :label="isPlaying ? 'Stop the voice' : 'Play the voice'"
      :disabled="!audioUrl"
      :active="isPlaying"
      :fade="isPlaying"
      :on-click="isPlaying ? stop : play"
      square
    />
    <audio
      ref="audioRef"
      :src="audioUrl"
      @play="isPlaying = true"
      @pause="isPlaying = false"
      @ended="handleAudioEnded"
    />
  </div>
</template>

<script setup lang="ts">
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import { ref, onBeforeUnmount, watch, onMounted } from 'vue'
import { Log, LogTag } from '@/shared/logger/logger.ts'
import { usePlaybackControl } from '@/features/flashcards/audio/playback-store.ts'

const props = withDefaults(
  defineProps<{
    audioBlob?: Blob | undefined
    loopPlay?: boolean
  }>(),
  {
    audioBlob: undefined,
    loopPlay: false,
  },
)

const playbackControl = usePlaybackControl()

let playerId: string | null = null

const audioUrl = ref<string>()
const audioRef = ref<HTMLAudioElement>()
const isPlaying = ref(false)
const isLooping = ref(false)

function play() {
  const audio = audioRef.value as HTMLAudioElement | undefined
  if (!audio || !audioUrl.value || !playerId) return

  playbackControl.requestPlay(playerId)

  if (props.loopPlay) {
    isLooping.value = true
  }

  audio.currentTime = 0
  audio.play().catch((error) => {
    Log.error(LogTag.LOGIC, 'Audio play failed:', error)
  })
}

function stop(notifyStore = true) {
  const audio = audioRef.value
  if (!audio) return

  isLooping.value = false
  audio.pause()
  audio.currentTime = 0

  if (notifyStore && playerId) {
    playbackControl.notifyStopped(playerId)
  }
}

function handleAudioEnded() {
  isPlaying.value = false
  if (isLooping.value) {
    play()
  } else if (playerId) {
    playbackControl.notifyStopped(playerId)
  }
}

function revokeAudio() {
  const url = audioUrl.value
  if (!url) return

  const audio = audioRef.value
  if (audio) {
    audio.pause()
    audio.removeAttribute('src')
    audio.load()
  }

  URL.revokeObjectURL(url)
  audioUrl.value = undefined
}

function updateAudioUrl(blob: Blob | undefined) {
  if (blob && blob.size > 0) {
    revokeAudio()
    try {
      audioUrl.value = URL.createObjectURL(blob)
    } catch (error) {
      Log.error(LogTag.LOGIC, 'Failed to create object URL', error, blob)
      audioUrl.value = undefined
    }
  } else {
    audioUrl.value = undefined
    isPlaying.value = false
    isLooping.value = false
    if (blob) {
      Log.error(LogTag.LOGIC, 'Invalid blob provided:', blob)
    }
  }
}

watch(
  () => props.audioBlob,
  (newVal) => {
    updateAudioUrl(newVal)
  },
)

watch(
  () => props.loopPlay,
  (newVal) => {
    isLooping.value = newVal
  },
)

onMounted(() => {
  if (props.audioBlob) {
    updateAudioUrl(props.audioBlob)
  }

  playerId = playbackControl.register(() => stop(false))
})

onBeforeUnmount(() => {
  stop(true)
  isPlaying.value = false

  if (playerId) {
    playbackControl.unregister(playerId)
  }

  revokeAudio()
})

defineExpose({
  play,
  stop,
})
</script>

<style scoped>
.voice-player {
  position: relative;
  width: fit-content;
  height: 100%;
  border-radius: 999px;
}

.voice-player-button {
  height: 100%;
}
</style>
