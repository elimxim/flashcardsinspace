<template>
  <FlashcardSetInfoBar :hidden="showInfoBar" />
  <MainPanel />
  <LearningStagesWidget ref="learningStagesWidget" :grow-multiplier="2.5" />
  <div class="control-outer-space-panel">
    <OuterSpaceWidget />
  </div>
</template>

<script setup lang="ts">
import FlashcardSetInfoBar from '@/components/control-panel/FlashcardSetInfoBar.vue'
import MainPanel from '@/components/control-panel/MainPanel.vue'
import LearningStagesWidget from '@/components/control-panel/widgets/LearningStagesWidget.vue'
import OuterSpaceWidget from '@/components/control-panel/widgets/OuterSpaceWidget.vue'
import { nextTick, onMounted, ref } from 'vue'
import { UXConfig } from '@/utils/device-utils.ts'

defineProps<{
  showInfoBar: boolean
}>()

const learningStagesWidget = ref<InstanceType<typeof LearningStagesWidget>>()

onMounted(() => {
  if (UXConfig().expandLearningStagesWidget) {
    nextTick().then(() =>
      setTimeout(() => {
        learningStagesWidget.value?.expand()
      }, 1000),
    )
  }
})
</script>

<style scoped>
.control-outer-space-panel {
  flex: 0 0 max(14%, 80px);
  overflow: hidden;
}
</style>
