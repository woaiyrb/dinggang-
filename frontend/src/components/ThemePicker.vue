<template>
  <div class="theme-picker">
    <div class="theme-picker-label">
      <Palette class="w-3.5 h-3.5" />
      <span>主题色</span>
    </div>
    <div class="theme-swatches">
      <button
        v-for="color in predefineColors"
        :key="color"
        class="swatch"
        :class="{ active: primaryColor === color }"
        :style="{ backgroundColor: color }"
        @click="themeStore.setPrimaryColor(color)"
      >
        <Check v-if="primaryColor === color" class="check-icon" />
      </button>
      <button class="swatch custom-swatch" title="自定义颜色">
        <Plus class="w-3.5 h-3.5 text-slate-400" />
        <input
          type="color"
          :value="primaryColor"
          class="color-input"
          @input="handleColorChange"
        />
      </button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { storeToRefs } from 'pinia'
import { useThemeStore } from '@/store/theme'
import { Palette, Check, Plus } from 'lucide-vue-next'

const themeStore = useThemeStore()
const { primaryColor } = storeToRefs(themeStore)

const predefineColors = [
  '#2ecc71',
  '#3498db',
  '#f1c40f',
  '#e74c3c',
  '#0f766e',
  '#6366f1',
  '#0f172a',
]

const handleColorChange = (event: Event) => {
  const target = event.target as HTMLInputElement
  if (target?.value) {
    themeStore.setPrimaryColor(target.value)
  }
}
</script>

<style scoped lang="scss">
.theme-picker {
  width: 100%;

  .theme-picker-label {
    display: flex;
    align-items: center;
    gap: 6px;
    margin-bottom: 10px;
    color: #94a3b8;
    font-size: 12px;
    font-weight: 600;
    letter-spacing: 0.02em;
  }

  .theme-swatches {
    display: flex;
    gap: 6px;

    .swatch {
      flex: 1;
      aspect-ratio: 1;
      border-radius: 8px;
      border: 2px solid transparent;
      cursor: pointer;
      transition: all 0.2s ease;
      display: flex;
      align-items: center;
      justify-content: center;
      position: relative;

      &:hover {
        transform: scale(1.12);
        box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
      }

      &.active {
        border-color: #fff;
        box-shadow:
          0 0 0 2px currentColor,
          0 4px 12px rgba(0, 0, 0, 0.15);
      }

      .check-icon {
        width: 14px;
        height: 14px;
        color: #fff;
        filter: drop-shadow(0 1px 2px rgba(0, 0, 0, 0.3));
      }
    }

    .custom-swatch {
      background: #f1f5f9;
      border: 2px dashed #cbd5e1;

      &:hover {
        border-color: #94a3b8;
        background: #e2e8f0;
      }

      .color-input {
        position: absolute;
        inset: 0;
        width: 100%;
        height: 100%;
        opacity: 0;
        border: none;
        padding: 0;
        cursor: pointer;
      }
    }
  }
}
</style>
