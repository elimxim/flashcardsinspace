<template>
  <ReviewSummary :title="`Quiz Round ${round}`">
    <div class="quiz-summary">
      <div class="quiz-info">
        <div class="quiz-clock">
          <Clock :time="elapsedTime" top-label="Round Time" with-shadow />
        </div>
        <div class="quiz-clock">
          <Clock :time="elapsedTotalTime" top-label="Total Time" with-shadow />
        </div>
        <div class="quiz-stats">
          <div class="quiz-stats-title">Overall Summary</div>
          <SplitProgressbar :left="answersCorrect" :right="answersIncorrect" />
          <SplitProgressbar
            :left="flashcardsTotal"
            :right="flashcardsRemaining"
            :left-share="flashcardsDoneShare"
          />
        </div>
      </div>
      <div class="quiz-chart-wrapper">
        <div class="quiz-chart">
          <DoughnutChart :pieces="pieces" :legend-order="[0, 2, 1]" />
        </div>
      </div>
      <div
        :class="{
          'quiz-central-button': roundRemaining === 0 && roundIncorrect === 0,
          'quiz-left-button': roundRemaining > 0 || roundIncorrect > 0,
        }"
      >
        <ThemedButton
          text="Exit Quiz"
          variant="off"
          :on-click="onFinish"
          fill-width
          auto-blur
        />
      </div>
      <div v-if="roundRemaining > 0 || roundIncorrect > 0" class="quiz-right-button">
        <SmartButton
          v-if="roundRemaining > 0"
          text="Continue"
          class="calm-button"
          :on-click="onBack"
          fill-width
          auto-blur
        />
        <SmartButton
          v-else-if="roundIncorrect > 0"
          text="Next Round"
          class="calm-button"
          :on-click="onNextRound"
          fill-width
          auto-blur
        />
      </div>
    </div>
  </ReviewSummary>
</template>

<script setup lang="ts">
import DoughnutChart, { type DoughnutPiece } from '@/components/common/DoughnutChart.vue'
import SmartButton from '@/components/common/SmartButton.vue'
import ThemedButton from '@/components/common/ThemedButton.vue'
import Clock from '@/components/common/Clock.vue'
import SplitProgressbar, {
  type SplitProgressbarSide,
} from '@/components/common/SplitProgressbar.vue'
import ReviewSummary from '@/components/review/summary/ReviewSummary.vue'
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    elapsedTime: number
    elapsedTotalTime: number
    round: number
    overallCorrect: number
    overallIncorrect: number
    roundTotal: number
    roundRemaining: number
    roundIncorrect: number
    onNextRound?: () => void
    onBack?: () => void
    onFinish?: () => void
  }>(),
  {
    onNextRound: () => {},
    onBack: () => {},
    onFinish: () => {},
  },
)

const answersCorrect = computed<SplitProgressbarSide>(() => ({
  label: 'Correct',
  count: props.overallCorrect,
  color: 'var(--chart--correct--color)',
}))

const answersIncorrect = computed<SplitProgressbarSide>(() => ({
  label: 'Incorrect',
  count: props.overallIncorrect,
  color: 'var(--chart--incorrect--color)',
}))

const remainingCount = computed(() => props.roundIncorrect + props.roundRemaining)
const totalCount = computed(() => props.overallCorrect + remainingCount.value)

const flashcardsTotal = computed<SplitProgressbarSide>(() => ({
  label: 'Total',
  count: totalCount.value,
  color: 'var(--chart--done--color)',
}))

const flashcardsRemaining = computed<SplitProgressbarSide>(() => ({
  label: 'Remaining',
  count: remainingCount.value,
  color: 'var(--chart--remaining--color)',
}))

const flashcardsDoneShare = computed(() =>
  totalCount.value === 0 ? 0 : props.overallCorrect / totalCount.value,
)

const pieces = computed<DoughnutPiece[]>(() => [
  {
    value: props.roundTotal - props.roundRemaining - props.roundIncorrect,
    legend: 'Correct',
    color: 'var(--chart--correct--color)',
  },
  {
    value: props.roundRemaining,
    legend: 'Remaining',
    color: 'var(--chart--remaining--color)',
    liftOnHover: false,
  },
  { value: props.roundIncorrect, legend: 'Incorrect', color: 'var(--chart--incorrect--color)' },
])
</script>

<style scoped>
.quiz-summary {
  width: 100%;
  height: auto;
  display: grid;
  grid-template-rows: 1fr auto;
  grid-template-columns: repeat(4, 1fr);
  align-items: start;
  gap: clamp(4px, 1.5cqw, 8px);
  padding: clamp(8px, 1.2cqw, 12px);
  container-type: inline-size;
}

.quiz-info {
  grid-column: 1 / 3;
  width: 100%;
  height: 100%;
  display: flex;
  flex-direction: column;
  gap: clamp(8px, 1.8cqw, 12px);
}

.quiz-chart-wrapper {
  grid-column: 3 / -1;
  width: 100%;
  height: 100%;
}

.quiz-chart {
  width: 100%;
  height: 100%;
  aspect-ratio: 1 / 1;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  border-radius: 6px;
  padding: clamp(4px, 1.8cqw, 10px);
}

.quiz-stats {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  gap: 12px;
  padding: 10px;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  border-radius: 6px;
}

/* Matches the clocks' top labels */
.quiz-stats-title {
  font-size: 0.85rem;
  font-weight: 400;
  letter-spacing: 0.05rem;
  text-transform: uppercase;
  text-align: center;
  color: #6a6a6a;
}

.quiz-clock {
  display: flex;
  align-items: flex-start;
  justify-content: center;
  --stopwatch--bg: none;
}

.quiz-left-button {
  margin-top: 4px;
  grid-column: 1 / 3;
}

.quiz-central-button {
  margin-top: 4px;
  grid-column: 1 / -1;
}

.quiz-right-button {
  margin-top: 4px;
  grid-column: 3 / -1;
}

@media (max-width: 600px) {
  .quiz-summary {
    grid-template-rows: auto minmax(240px, 1fr) auto auto;
    grid-template-columns: 1fr 1fr;
    align-items: stretch;
    gap: 6px;
    padding: 6px;
  }

  .quiz-info {
    display: contents;
  }

  .quiz-clock {
    grid-row: 1;
    min-width: 0;
  }

  .quiz-stats {
    grid-row: 3;
    grid-column: 1 / -1;
    --split-progressbar--height: 16px;
    --split-progressbar--count--font-size: 0.7rem;
  }

  .quiz-stats-title {
    font-size: 0.7rem;
  }

  .quiz-chart-wrapper {
    grid-row: 2;
    grid-column: 1 / -1;
  }

  .quiz-chart {
    aspect-ratio: auto;
  }

  .quiz-left-button {
    grid-row: 4;
    grid-column: 1 / 2;
  }

  .quiz-central-button {
    grid-row: 4;
    grid-column: 1 / -1;
  }

  .quiz-right-button {
    grid-row: 4;
    grid-column: 2 / -1;
  }
}
</style>
