import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

/**
 * 网关是 discovery locator 模式：路径首段必须是服务名，网关 StripPrefix=1 去掉后再转发。
 * 前端统一以 /api 开头，这里按业务域改写成服务名段：
 *   /api/auth/**        -> /epms-auth/**        （登录、退出、验证码）
 *   /api/**             -> /epms-probation/**   （其余全部试用期接口）
 * 顺序不能反：/api/auth 必须写在 /api 前面，否则会被通配规则先匹配。
 * 生产 Nginx 需保持同样的两段改写规则。
 */
export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url)),
    },
  },
  server: {
    port: 5173,
    proxy: {
      '/api/auth': {
        target: 'http://localhost:9100',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api\/auth/, '/epms-auth'),
      },
      '/api/system': {
        target: 'http://localhost:9100',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api\/system/, '/epms-system'),
      },
      '/api': {
        target: 'http://localhost:9100',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/api/, '/epms-probation'),
      },
    },
  },
})
