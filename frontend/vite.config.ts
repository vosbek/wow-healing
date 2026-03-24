import { defineConfig } from 'vite';
import react from '@vitejs/plugin-react';
import tailwindcss from '@tailwindcss/vite';

export default defineConfig({
  plugins: [react(), tailwindcss()],
  base: '/wow1/',
  server: {
    port: 5173,
    proxy: {
      '/wow1/api': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      },
    },
  },
});
