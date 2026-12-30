import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';

export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      '/auth': {
        target: 'http://localhost:8180',
        changeOrigin: true,
        rewrite: (path) => path.replace(/^\/auth/, ''),
      },
      '/api/business': {
        target: 'http://localhost:8086',
        changeOrigin: true,
      },
      '/api': {
        target: 'http://localhost:8090',
        changeOrigin: true,
      },
      '/budgets': {
        target: 'http://localhost:8090',
        changeOrigin: true,
      },
      '/expenses': {
        target: 'http://localhost:8090',
        changeOrigin: true,
      },
      '/alerts': {
        target: 'http://localhost:8090',
        changeOrigin: true,
      },
    },
  },
});
