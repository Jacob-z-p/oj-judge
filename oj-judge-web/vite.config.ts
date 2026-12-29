/**
 * Vite 开发配置。P0 默认走 Vite 代理；P0 不额外做 CORS。
 *
 * @author jacobzp
 */
import vue from '@vitejs/plugin-vue'
import { defineConfig } from 'vite'

// P0 默认走 Vite 代理；P0 不额外做 CORS。
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': { target: 'http://localhost:8080', changeOrigin: true },
      '/v3': { target: 'http://localhost:8080', changeOrigin: true },
    },
  },
})
