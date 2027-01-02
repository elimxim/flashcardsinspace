<template>
  <div
    role="button"
    :aria-current="active || undefined"
    class="flashcard-set-card"
    :class="{
      'flashcard-set-card--new': !set,
      'flashcard-set-card--active': active,
      'flashcard-set-card--loading': loading,
    }"
  >
    <template v-if="set">
      <div class="flashcard-set-card-content">
        <div class="flashcard-set-card-name">{{ set.name }}</div>
        <AwesomeContainer class="flashcard-set-card-language-container" icon="fa-solid fa-globe">
          <div class="flashcard-set-card-language">{{ languageName }}</div>
        </AwesomeContainer>
      </div>
      <div v-if="!extraLoaded" class="cp-count-box cp-count-box--pulsing">#</div>
      <div v-else class="cp-count-box">{{ flashcardsNumber }}</div>
      <div v-if="active && loading" class="flashcard-set-card-spinner-container">
        <KineticRingSpinner :ring-size="42" :track-size="6" track-color="rgba(241,245,249,0.2)" />
      </div>
    </template>
    <template v-else>
      <font-awesome-icon icon="fa-solid fa-plus" class="flashcard-set-card-name" />
      <div class="flashcard-set-card-name">New flashcard set</div>
    </template>
  </div>
</template>

<script setup lang="ts">
import AwesomeContainer from '@/shared/ui/layout/AwesomeContainer.vue'
import KineticRingSpinner from '@/shared/ui/loading/KineticRingSpinner.vue'
import { useFlashcardSetStore } from '@/features/flashcards/flashcard-set-store.ts'
import { useLanguageStore } from '@/shared/language/language-store.ts'
import { storeToRefs } from 'pinia'
import { computed } from 'vue'
import { FlashcardSet } from '@/features/flashcards/flashcard-set-model.ts'

const props = defineProps<{
  set?: FlashcardSet
  active?: boolean
  loading?: boolean
}>()

const languageStore = useLanguageStore()
const flashcardSetStore = useFlashcardSetStore()
const { extraLoaded } = storeToRefs(flashcardSetStore)

const languageName = computed(() => {
  if (!props.set) return ''
  return languageStore.getLanguage(props.set.languageId)?.name ?? '?'
})

const flashcardsNumber = computed(() => {
  if (!props.set) return 0
  return flashcardSetStore.getExtra(props.set.id)?.flashcardsNumber ?? 0
})
</script>

<style scoped>
.flashcard-set-card {
  --fsc--text-color: var(--cp--text--color);
  position: relative;
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 60px;
  padding: 10px;
  cursor: pointer;
  background: var(--cp--widget--color);
  border: 1px solid var(--cp--border-color);
  border-radius: 6px;
  transition:
    transform 0.2s ease-in-out,
    box-shadow 0.2s ease-in-out;
}

.flashcard-set-card--active {
  --fsc--text-color: var(--cp--text--color--active);
  background: var(--cp--widget--color--active);
  border-color: rgba(255, 255, 255, 0.81);
  transform: translateX(-6px);
}

.flashcard-set-card--new {
  --fsc--text-color: var(--cp--text--color--active);
  background: transparent;
}

.flashcard-set-card--loading {
  cursor: default;
  pointer-events: none;
}

@media (hover: hover) {
  .flashcard-set-card:hover {
    --fsc--text-color: var(--cp--text--color--active);
    background: var(--cp--widget--color--active);
    transform: translateX(-6px);
  }

  .flashcard-set-card--new:hover {
    --fsc--text-color: rgba(255, 255, 255, 0.85);
    background: transparent;
    border-color: rgba(255, 255, 255, 0.81);
  }
}

.flashcard-set-card-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
}

.flashcard-set-card-name,
.flashcard-set-card-language {
  color: var(--fsc--text-color);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  transition: color 0.2s ease-in-out;
}

.flashcard-set-card-name {
  font-size: 1.1rem;
  font-weight: 400;
}

.flashcard-set-card-language {
  font-size: 0.75rem;
  font-weight: 400;
}

.flashcard-set-card-language-container {
  --awesome-container--icon--size: 0.8rem;
  --awesome-container--icon--color: var(--cp--text--color--active);
  --awesome-container--gap: 4px;
}

.flashcard-set-card-spinner-container {
  position: absolute;
  inset: 0;
  display: flex;
  justify-content: center;
  align-items: center;
  background: rgba(255, 255, 255, 0.4);
}
</style>
