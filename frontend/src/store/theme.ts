import { defineStore } from 'pinia'
import { ref, watch } from 'vue'

const DEFAULT_PRIMARY_COLOR = '#315b7a'

const normalizeHexColor = (color: string | null | undefined) => {
  if (!color) {
    return DEFAULT_PRIMARY_COLOR
  }
  const trimmed = color.trim()
  return /^#[0-9a-fA-F]{6}$/.test(trimmed) ? trimmed : DEFAULT_PRIMARY_COLOR
}

const hexToRgb = (color: string) => {
  const normalized = normalizeHexColor(color).slice(1)
  return {
    r: Number.parseInt(normalized.slice(0, 2), 16),
    g: Number.parseInt(normalized.slice(2, 4), 16),
    b: Number.parseInt(normalized.slice(4, 6), 16),
  }
}

const mixColor = (color: string, mixWith: '#ffffff' | '#000000', weight: number) => {
  const source = hexToRgb(color)
  const target = hexToRgb(mixWith)
  const ratio = Math.min(Math.max(weight, 0), 1)
  const toHex = (value: number) => Math.round(value).toString(16).padStart(2, '0')

  const r = source.r * (1 - ratio) + target.r * ratio
  const g = source.g * (1 - ratio) + target.g * ratio
  const b = source.b * (1 - ratio) + target.b * ratio
  return `#${toHex(r)}${toHex(g)}${toHex(b)}`
}

const rgbaColor = (color: string, alpha: number) => {
  const { r, g, b } = hexToRgb(color)
  return `rgba(${r}, ${g}, ${b}, ${alpha})`
}


const hexToHslString = (hex: string) => {
  const { r, g, b } = hexToRgb(hex)
  const rNorm = r / 255
  const gNorm = g / 255
  const bNorm = b / 255
  const max = Math.max(rNorm, gNorm, bNorm)
  const min = Math.min(rNorm, gNorm, bNorm)
  let h = 0, s = 0, l = (max + min) / 2
  if (max !== min) {
    const d = max - min
    s = l > 0.5 ? d / (2 - max - min) : d / (max + min)
    switch (max) {
      case rNorm: h = (gNorm - bNorm) / d + (gNorm < bNorm ? 6 : 0); break
      case gNorm: h = (bNorm - rNorm) / d + 2; break
      case bNorm: h = (rNorm - gNorm) / d + 4; break
    }
    h /= 6
  }
  return `${Math.round(h * 360)} ${Math.round(s * 100)}% ${Math.round(l * 100)}%`
}

export const useThemeStore = defineStore('theme', () => {
  const primaryColor = ref(DEFAULT_PRIMARY_COLOR)
  
  const setPrimaryColor = (color: string) => {
    const normalizedColor = normalizeHexColor(color)
    primaryColor.value = normalizedColor
    localStorage.setItem('primaryColor', normalizedColor)
    updateTheme()
  }

  const updateTheme = () => {
    const el = document.documentElement
    const color = normalizeHexColor(primaryColor.value)
    const hoverColor = mixColor(color, '#000000', 0.12)
    const activeColor = mixColor(color, '#000000', 0.2)
    const plainColor = mixColor(color, '#ffffff', 0.88)
    const softColor = mixColor(color, '#ffffff', 0.9)

    el.style.setProperty('--primary-color', color)
    el.style.setProperty('--primary', hexToHslString(color))
    el.style.setProperty('--primary-color-hover', hoverColor)
    el.style.setProperty('--primary-color-active', activeColor)
    el.style.setProperty('--primary-color-light', plainColor)
    el.style.setProperty('--primary-color-soft', softColor)
    el.style.setProperty('--primary-page-bg', '#ffffff')
    el.style.setProperty('--primary-panel-bg', '#ffffff')
    el.style.setProperty('--primary-surface-solid', '#ffffff')
    el.style.setProperty('--primary-page-gradient', '#ffffff')
    el.style.setProperty('--primary-surface-bg', '#ffffff')
    el.style.setProperty('--primary-header-bg', '#ffffff')
    el.style.setProperty('--primary-action-bg', `linear-gradient(135deg, ${color}, ${hoverColor})`)
    el.style.setProperty('--primary-color-rgb', `${hexToRgb(color).r}, ${hexToRgb(color).g}, ${hexToRgb(color).b}`)
    el.style.setProperty('--primary-color-shadow', rgbaColor(color, 0.22))
    el.style.setProperty('--primary-color-border', rgbaColor(color, 0.28))

    el.style.setProperty('--el-color-primary', color)
    el.style.setProperty('--el-color-primary-dark-2', activeColor)
    el.style.setProperty('--el-color-primary-light-3', mixColor(color, '#ffffff', 0.3))
    el.style.setProperty('--el-color-primary-light-5', mixColor(color, '#ffffff', 0.5))
    el.style.setProperty('--el-color-primary-light-7', mixColor(color, '#ffffff', 0.7))
    el.style.setProperty('--el-color-primary-light-8', mixColor(color, '#ffffff', 0.8))
    el.style.setProperty('--el-color-primary-light-9', plainColor)

    let themeMeta = document.querySelector('meta[name="theme-color"]') as HTMLMetaElement | null
    if (!themeMeta) {
      themeMeta = document.createElement('meta')
      themeMeta.name = 'theme-color'
      document.head.appendChild(themeMeta)
    }
    themeMeta.content = color
  }

  watch(primaryColor, (color) => {
    const normalizedColor = normalizeHexColor(color)
    if (primaryColor.value !== normalizedColor) {
      primaryColor.value = normalizedColor
      return
    }
    localStorage.setItem('primaryColor', normalizedColor)
    updateTheme()
  })

  return { primaryColor, setPrimaryColor, updateTheme }
})
