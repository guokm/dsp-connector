import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

// https://vitejs.dev/config/
export default defineConfig({
  plugins: [vue()],
  build: {
    rollupOptions: {
      output: {
        manualChunks: {
          vue: ['vue', 'vue-router', 'pinia'],
          element: ['element-plus', '@element-plus/icons-vue'],
          http: ['axios'],
        },
      },
    },
  },
  server: {
    port: 5173,
    proxy: {
      '/api/provider/management': {
        target: process.env.VITE_PROVIDER_EDC_API || process.env.VITE_EDC_API || 'http://localhost:8182',
        changeOrigin: true,
        secure: false,
        rewrite: (path) => path.replace(/^\/api\/provider\/management/, '/api/management'),
      },
      '/api/consumer/management': {
        target: process.env.VITE_CONSUMER_EDC_API || 'http://localhost:8282',
        changeOrigin: true,
        secure: false,
        rewrite: (path) => path.replace(/^\/api\/consumer\/management/, '/api/management'),
      },
      '/api/management': {
        target: process.env.VITE_EDC_API || 'http://localhost:8182',
        changeOrigin: true,
        secure: false,
      },
      // 开发环境代理：将 /api/* 转发到 EDC 连接器
      '/api': {
        target: process.env.VITE_EDC_BASE || 'http://localhost:8181',
        changeOrigin: true,
        secure: false,
      },
    },
  },
  define: {
    // 允许在代码中通过 import.meta.env.VITE_EDC_API 访问
  },
})
