import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import 'element-plus/theme-chalk/dark/css-vars.css'
import './styles/tokens.css'
import './styles/system-pages.css'
import App from './App.vue'
import router from './router'
import { vAuth } from './directives/auth'

const app = createApp(App)
app.use(createPinia()).use(router).use(ElementPlus)
app.directive('auth', vAuth)
app.mount('#app')
