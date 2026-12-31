<template>
  <Sidebar ref="sidebar" v-model:expanded="expanded" title="Account">
    <GlassButton text="Log out" icon="fa-solid fa-right-from-bracket" :on-click="onLogout" />
  </Sidebar>
</template>

<script setup lang="ts">
import Sidebar from '@/shared/ui/layout/Sidebar.vue'
import GlassButton from '@/shared/ui/buttons/GlassButton.vue'
import { computed, ref } from 'vue'

defineProps<{
  onLogout: () => void | Promise<void>
}>()

const expanded = defineModel<boolean>('expanded', { required: true })

const sidebar = ref<InstanceType<typeof Sidebar>>()
const isOverlay = computed(() => sidebar.value?.isOverlay ?? false)

function toggle() {
  sidebar.value?.toggle()
}

defineExpose({
  toggle,
  isOverlay,
})
</script>
