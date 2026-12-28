/// <reference types="vite/client" />

declare module '*.vue' {
  import type { DefineComponent } from 'vue'
  const component: DefineComponent<{}, {}, any>
  export default component
}

declare module 'reka-ui/dist/locale/zh-cn' {
  const zhCn: any
  export default zhCn
}

declare module 'vuedraggable' {
  const component: any
  export default component
}
