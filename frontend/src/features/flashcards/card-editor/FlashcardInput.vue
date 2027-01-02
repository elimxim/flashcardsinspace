<template>
  <div
    ref="containerRef"
    class="flashcard-sides"
    :class="{
      'front-active': activeSide === 'front',
      'back-active': activeSide === 'back',
    }"
  >
    <div class="side-slot side-slot--front">
      <FlashcardSideInput
        ref="frontRef"
        v-model:text="frontText"
        v-model:audio="frontAudio"
        v-model:picture="frontPicture"
        v-model:expanded-down="frontExpandedDown"
        placeholder="Front side"
        :picture-not-loaded="frontPictureNotLoaded"
        :echo="!!echo"
      />
    </div>
    <div class="side-slot side-slot--back">
      <FlashcardSideInput
        ref="backRef"
        v-model:text="backText"
        v-model:audio="backAudio"
        v-model:picture="backPicture"
        v-model:expanded-down="backExpandedDown"
        placeholder="Back side"
        :picture-not-loaded="backPictureNotLoaded"
        :echo="!!echo"
        :echo-text="echo"
      />
    </div>
  </div>
</template>

<script setup lang="ts">
import FlashcardSideInput from '@/features/flashcards/card-editor/FlashcardSideInput.vue'
import { ref, computed, watch } from 'vue'

defineProps<{
  echo?: string
  frontPictureNotLoaded?: boolean
  backPictureNotLoaded?: boolean
}>()

const frontText = defineModel<string | undefined>('frontText', { required: true })
const frontAudio = defineModel<Blob | undefined>('frontAudio')
const frontPicture = defineModel<Blob | undefined>('frontPicture')
const backText = defineModel<string | undefined>('backText', { required: true })
const backAudio = defineModel<Blob | undefined>('backAudio')
const backPicture = defineModel<Blob | undefined>('backPicture')

const containerRef = ref<HTMLDivElement>()
const frontRef = ref<InstanceType<typeof FlashcardSideInput>>()
const backRef = ref<InstanceType<typeof FlashcardSideInput>>()

const frontExpandedDown = ref<boolean>(false)
const backExpandedDown = ref<boolean>(false)

const activeSide = ref<'front' | 'back' | null>(null)

watch([frontExpandedDown, backExpandedDown], ([isFrontExpanded, isBackExpanded]) => {
  switch (activeSide.value) {
    case null:
      activeSide.value = isFrontExpanded ? 'front' : isBackExpanded ? 'back' : null
      triggerSide(activeSide.value)
      break
    case 'front':
      if (!isFrontExpanded && !isBackExpanded) {
        activeSide.value = null
        containerRef.value?.scrollIntoView()
        frontExpandedDown.value = false
      } else if (isBackExpanded) {
        activeSide.value = 'back'
        triggerSide(activeSide.value)
        frontExpandedDown.value = false
      }
      break
    case 'back':
      if (!isBackExpanded && !isFrontExpanded) {
        activeSide.value = null
        containerRef.value?.scrollIntoView()
        backExpandedDown.value = false
      } else if (isFrontExpanded) {
        activeSide.value = 'front'
        triggerSide(activeSide.value)
        backExpandedDown.value = false
      }
      break
  }
})

function triggerSide(side: 'front' | 'back' | null) {
  const ref = side === 'front' ? frontRef?.value : side === 'back' ? backRef?.value : undefined
  if (ref) setTimeout(() => ref.scrollIntoView(), EXPANSION_TRANSITION_MS)
}

const invalid = computed(
  () => (frontRef.value?.invalid ?? false) || (backRef.value?.invalid ?? false),
)

const processing = computed(
  () => (frontRef.value?.processing ?? false) || (backRef.value?.processing ?? false),
)

const recording = computed(
  () => (frontRef.value?.recording ?? false) || (backRef.value?.recording ?? false),
)

const EXPANSION_TRANSITION_MS = 300
const expansionTransitionMs = `${EXPANSION_TRANSITION_MS}ms`

function validate() {
  frontRef.value?.validate()
  backRef.value?.validate()
}

async function finishRecording() {
  await Promise.all([frontRef.value?.finishRecording(), backRef.value?.finishRecording()])
}

function resetState() {
  frontRef.value?.resetState()
  backRef.value?.resetState()
}

function focus() {
  frontRef.value?.focus()
}

defineExpose({
  validate,
  resetState,
  invalid,
  processing,
  recording,
  finishRecording,
  focus,
})
</script>

<style scoped>
.flashcard-sides {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 10px;
  min-height: 0;
}

.side-slot {
  flex: 1 1 0;
  display: flex;
  flex-direction: column;
  transition: flex-grow v-bind(expansionTransitionMs) ease-in-out;
  min-height: 72px;
  overflow: hidden;
}

.front-active .side-slot--front {
  flex-grow: 1;
}

.front-active .side-slot--back {
  flex-grow: 0;
}

.back-active .side-slot--front {
  flex-grow: 0;
}

.back-active .side-slot--back {
  flex-grow: 1;
}
</style>
