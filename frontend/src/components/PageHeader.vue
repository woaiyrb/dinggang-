<template>
  <div class="flex justify-between items-end mb-6">
    <div>
      <h2 class="text-2xl font-semibold text-slate-800 dark:text-slate-100 m-0">{{ title }}</h2>
      <p v-if="subtitle" class="text-sm text-slate-500 dark:text-slate-400 mt-1">{{ subtitle }}</p>
    </div>
    <div class="flex items-center gap-4">
      <slot name="actions"></slot>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  title: string
  subtitle?: string
}>()
</script>
