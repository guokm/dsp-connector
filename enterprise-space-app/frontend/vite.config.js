import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig({
  plugins: [vue()],
  server: {
    port: 5175,
    host: '0.0.0.0',
  },
  build: {
    rollupOptions: {
      output: {
        manualChunks(id) {
          if (!id.includes('node_modules')) {
            return
          }
          if (id.includes('element-plus/es/components/')) {
            const parts = id.split('element-plus/es/components/')[1]?.split('/') || []
            const componentName = parts[0] || 'element-plus-core'
            return `ep-${componentName}`
          }
          if (id.includes('@element-plus')) {
            return 'element-plus-icons'
          }
          if (id.includes('element-plus')) {
            return 'element-plus-core'
          }
          if (id.includes('vue')) {
            return 'vue-vendor'
          }
          if (id.includes('axios')) {
            return 'axios'
          }
        },
      },
    },
  },
})
