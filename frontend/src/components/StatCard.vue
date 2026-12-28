<template>
  <div class="rounded-xl border border-border bg-card text-card-foreground shadow-sm transition-all duration-300 hover:shadow-md hover:-translate-y-1">
    <div class="p-6 flex flex-row items-center justify-between space-y-0 pb-2">
      <span class="text-sm font-medium tracking-tight text-muted-foreground">{{ label }}</span>
      <div 
        class="flex h-9 w-9 items-center justify-center rounded-md transition-transform hover:scale-105"
        :style="{ backgroundColor: bg, color: color }"
      >
        <component :is="icon" class="h-5 w-5" />
      </div>
    </div>
    <div class="p-6 pt-0">
      <div class="text-2xl font-bold tracking-tight text-foreground">{{ value }}</div>
      <p v-if="trend !== undefined" class="text-xs text-muted-foreground mt-1">
        {{ trendLabel || '较上周' }}
        <span 
          :class="[
            trend >= 0 ? 'text-emerald-600 dark:text-emerald-400 font-medium' : 'text-rose-600 dark:text-rose-400 font-medium'
          ]"
        >
          {{ trend >= 0 ? '↑' : '↓' }} {{ Math.abs(trend) }}{{ unit || '%' }}
        </span>
      </p>
    </div>
  </div>
</template>

<script setup lang="ts">
defineProps<{
  label: string
  value: string | number
  icon: any
  color: string
  bg: string
  trend?: number
  trendLabel?: string
  unit?: string
}>()
</script>
