<template>
  <div class="text-input text-input--theme" :class="{ 'text-input-error': invalid }">
    <div v-if="showToolbar" class="text-input-toolbar">
      <AwesomeButton
        v-if="showExpandDown"
        :icon="expandedDown ? 'fa-solid fa-angles-up' : 'fa-solid fa-angles-down'"
        :label="expandedDown ? 'Collapse' : 'Expand'"
        :on-click="toggleExpandedDown"
      />
      <AwesomeButton
        v-if="showExpandFull"
        :icon="expandedFull ? 'fa-solid fa-compress' : 'fa-solid fa-expand'"
        :label="expandedFull ? 'Leave full size' : 'Full size'"
        :on-click="toggleExpandedFull"
      />
    </div>
    <div class="text-input-field">
      <textarea
        ref="textArea"
        v-model="model"
        :aria-label="placeholder"
        v-bind="$attrs"
        type="text"
        dir="auto"
        :rows="rows"
      />
      <FloatingPlaceholder :text="inputPlaceholder" :floating="!!model" />
    </div>
  </div>
</template>

<script setup lang="ts">
import AwesomeButton from '@/shared/ui/buttons/AwesomeButton.vue'
import FloatingPlaceholder from '@/shared/ui/inputs/FloatingPlaceholder.vue'
import { computed, ref } from 'vue'

const model = defineModel<string | undefined>()
const expandedFull = defineModel<boolean>('expanded-full', { default: false })
const expandedDown = defineModel<boolean>('expanded-down', { default: false })

const props = withDefaults(
  defineProps<{
    invalid?: boolean
    placeholder?: string
    showExpandFull?: boolean
    showExpandDown?: boolean
    rows?: number
  }>(),
  {
    invalid: false,
    placeholder: '',
    showExpandFull: false,
    showExpandDown: false,
    rows: 1,
  },
)

const textArea = ref<HTMLTextAreaElement>()

const inputPlaceholder = computed(() =>
  props.invalid ? props.placeholder + '!' : props.placeholder,
)

const showToolbar = computed(() => props.showExpandFull || props.showExpandDown)

function toggleExpandedFull() {
  expandedFull.value = !expandedFull.value
}

function toggleExpandedDown() {
  expandedDown.value = !expandedDown.value
}

function focus() {
  textArea.value?.focus()
}

function scrollIntoView() {
  textArea.value?.scrollIntoView({ block: 'nearest' })
}

defineExpose({
  focus,
  scrollIntoView,
})
</script>

<style scoped>
.text-input--theme {
  --tx-inpt--font-size: var(--text-input--font-size, 1rem);
  --tx-inpt--font-size--error: var(--text-input--font-size--error, 1rem);
  --tx-inpt--color: var(--text-input--color, #45454a);
  --tx-inpt--color--error: var(--text-input--color--error, #c80f0f);
  --tx-inpt--bg-color: var(--text-input--bg-color, #f9f9f9);
  --tx-inpt--border-color: var(--text-input--border-color, #b8c4d6);
  --tx-inpt--border-color--focus: var(--text-input--border-color--focus, #007bff);
  --tx-inpt--border-color--error: var(--text-input--border-color--error, #c80f0f);
  --tx-inpt--border-radius: var(--text-input--border-radius, 4px);
  --tx-inpt--placeholder--color: var(--text-input--placeholder--color, #b8c4d6);
  --tx-inpt--secret-button--color: var(--text-input--secret-button--color, #b8c4d6);
  --tx-inpt--secret-button--color--hover: var(--text-input--secret-button--color--hover, #007bff);
}

.text-input {
  flex: 1;
  display: flex;
  flex-direction: column;
  width: 100%;
  background-color: var(--tx-inpt--bg-color);
  border: 2px solid var(--tx-inpt--border-color);
  border-radius: var(--tx-inpt--border-radius);
  transition: border-color 0.2s ease-in-out;
}

.text-input-toolbar {
  display: flex;
  gap: 6px;
  justify-content: flex-end;
  padding: 2px 4px 0;
}

.text-input-field {
  --tx-inpt--padding-top: 16px;
  --tx-inpt--padding-x: 8px;
  --floating-placeholder--top: var(--tx-inpt--padding-top);
  --floating-placeholder--top--floating: 4px;
  --floating-placeholder--left: var(--tx-inpt--padding-x);
  --floating-placeholder--font-size: var(--tx-inpt--font-size);
  --floating-placeholder--color: var(--tx-inpt--placeholder--color);
  position: relative;
  flex: 1;
  display: flex;
  padding-top: var(--tx-inpt--padding-top);
}

.text-input textarea {
  flex: 1;
  width: 100%;
  font-size: var(--tx-inpt--font-size);
  color: var(--tx-inpt--color);
  background: transparent;
  border: none;
  padding: 2px var(--tx-inpt--padding-x) 6px;
  margin: 0;
  resize: none;
  outline: none;
}

.text-input:hover,
.text-input:focus-within {
  border-color: var(--tx-inpt--border-color--focus);
}

.text-input-error {
  border-color: var(--tx-inpt--border-color--error);
}

.text-input-error .text-input-field {
  --floating-placeholder--font-size: var(--tx-inpt--font-size--error);
  --floating-placeholder--color: var(--tx-inpt--color--error);
}
</style>
