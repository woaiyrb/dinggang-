import { useThemeStore } from '@/store/theme'

export function initTheme() {
  const themeStore = useThemeStore()
  themeStore.updateTheme()
}
