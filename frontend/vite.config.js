import { fileURLToPath, URL } from 'node:url'
import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  resolve: {
    alias: {
      '@': fileURLToPath(new URL('./src', import.meta.url))
    }
  },
  server: {
    port: 5173,               // 前端端口
    proxy: {
      '/api': {               // 遇到 /api 开头的请求
        target: 'http://localhost:8080', // 转发到后端
        changeOrigin: true,
        rewrite: (path) => path
      }
    }
  }
})