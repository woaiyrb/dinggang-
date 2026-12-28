import 'vue-sonner/style.css'
import { createApp } from 'vue'
import { createPinia } from 'pinia'
import App from './App.vue'
import router from './router'
import { initTheme } from './theme'
import './style.css'

const app = createApp(App)
app.use(createPinia())
app.use(router)

initTheme()
app.mount('#app')
