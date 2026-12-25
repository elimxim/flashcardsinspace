<template>
  <SmartInput
    v-model="searchText"
    class="search-filter"
    type="text"
    placeholder="Search"
    autocomplete="off"
    spellcheck="false"
  />
</template>

<script setup lang="ts">
import SmartInput from '@/components/common/SmartInput.vue'
import { onUnmounted, ref, watch } from 'vue'
import { type GalleryFilter } from '@/features/gallery/gallery-filter.ts'

const filter = defineModel<GalleryFilter>('filter', { required: true })

const SEARCH_DELAY_MS = 300

const searchText = ref(filter.value.text)
// the text this field last put into the filter, or last took from it
let committedText = filter.value.text
let searchTimer: ReturnType<typeof setTimeout> | undefined

watch(searchText, (text) => {
  clearTimeout(searchTimer)
  if (text === committedText) return
  searchTimer = setTimeout(() => {
    committedText = text
    filter.value = { ...filter.value, text }
  }, SEARCH_DELAY_MS)
})

// a change from outside (clearing the filters) shows up in the field
watch(
  () => filter.value.text,
  (text) => {
    if (text === committedText) return
    clearTimeout(searchTimer)
    committedText = text
    searchText.value = text
  },
)

onUnmounted(() => clearTimeout(searchTimer))
</script>

<style scoped>
.search-filter {
  --smart-input--color: #e6e8f0;
  --smart-input--bg-color: rgba(255, 255, 255, 0.06);
  --smart-input--border-color: #575e68;
  --smart-input--border-color--focus: #8a9cff;
  --smart-input--placeholder--color: #808daa;
  --smart-input--border-radius: 8px;
}
</style>
