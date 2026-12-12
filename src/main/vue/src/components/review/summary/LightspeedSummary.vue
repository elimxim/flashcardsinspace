<template>
  <ReviewSummary :title="title">
    <div class="lightspeed-summary">
      <div class="lightspeed-clock">
        <Clock :time="elapsedTime" top-label="Elapsed" with-shadow />
      </div>
      <div class="lightspeed-chart-wrapper">
        <div class="lightspeed-chart">
          <DoughnutChart :pieces="pieces" :legend-order="[0, 2, 1]" />
        </div>
      </div>
      <div :class="onBack ? 'lightspeed-left-button' : 'lightspeed-central-button'">
        <ThemedButton
          text="Finish Review"
          variant="off"
          :on-click="onFinish"
          fill-width
          auto-blur
        />
      </div>
      <div v-if="onBack" class="lightspeed-right-button">
        <ThemedButton text="Continue" variant="calm" :on-click="onBack" fill-width auto-blur />
      </div>
    </div>
  </ReviewSummary>
</template>

<script setup lang="ts">
import DoughnutChart, { type DoughnutPiece } from '@/components/common/DoughnutChart.vue'
import ThemedButton from '@/components/common/ThemedButton.vue'
import Clock from '@/components/common/Clock.vue'
import ReviewSummary from '@/components/review/summary/ReviewSummary.vue'
import { deckEmptyMessage, deckNotEmptyMessage } from '@/core-logic/review-logic.ts'
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    correct: number
    incorrect: number
    total: number
    elapsedTime: number
    completed?: boolean
    onBack?: () => void
    onFinish?: () => void
  }>(),
  {
    completed: false,
    onBack: undefined,
    onFinish: () => {},
  },
)

const title = computed(() => (props.completed ? deckEmptyMessage() : deckNotEmptyMessage()))

const pieces = computed<DoughnutPiece[]>(() => [
  { value: props.correct, legend: 'Correct', color: 'var(--chart--correct--color)' },
  {
    value: props.total - props.correct - props.incorrect,
    legend: 'Remaining',
    color: 'var(--chart--remaining--color)',
  },
  { value: props.incorrect, legend: 'Incorrect', color: 'var(--chart--incorrect--color)' },
])
</script>

<style scoped>
.lightspeed-summary {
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

.lightspeed-clock {
  grid-column: 1 / 3;
  align-self: center;
  display: flex;
  justify-content: center;
  --stopwatch--bg: none;
}

.lightspeed-chart-wrapper {
  grid-column: 3 / -1;
  width: 100%;
  height: 100%;
}

.lightspeed-chart {
  width: 100%;
  height: 100%;
  aspect-ratio: 1 / 1;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
  border-radius: 6px;
  padding: clamp(4px, 1.8cqw, 10px);
}

.lightspeed-left-button {
  margin-top: 4px;
  grid-column: 1 / 3;
}

.lightspeed-central-button {
  margin-top: 4px;
  grid-column: 1 / -1;
}

.lightspeed-right-button {
  margin-top: 4px;
  grid-column: 3 / -1;
}

@media (max-width: 600px) {
  .lightspeed-summary {
    grid-template-rows: auto minmax(240px, 1fr) auto;
    grid-template-columns: 1fr 1fr;
    align-items: stretch;
    gap: 12px;
    padding: 12px;
  }

  .lightspeed-clock {
    grid-column: 1 / -1;
  }

  .lightspeed-chart-wrapper {
    grid-column: 1 / -1;
  }

  /* A square chart would make its row as tall as it is wide; the ring stays round anyway */
  .lightspeed-chart {
    aspect-ratio: auto;
  }

  .lightspeed-left-button {
    grid-column: 1 / 2;
  }

  .lightspeed-central-button {
    grid-column: 1 / -1;
  }

  .lightspeed-right-button {
    grid-column: 2 / -1;
  }
}
</style>
