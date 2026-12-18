import { defineConfig } from 'vitest/config'
import vue from '@vitejs/plugin-vue'

// During development the Vite dev server proxies /api to the Spring Boot backend,
// so the browser only talks to one origin (no CORS complications).
export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  },
  preview: {
    port: 4173,
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  },
  test: {
    environment: 'jsdom',
    globals: true,
    include: ['tests/**/*.spec.js']
  }
})
