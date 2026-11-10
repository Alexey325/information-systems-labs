import react from '@vitejs/plugin-react';
import { defineConfig } from 'vite';

// https://vite.dev/config/
export default defineConfig({
    plugins: [react()],
    server: {
        proxy: {
            '/api': {
                // по умолчанию локальный бэкенд; для теста/туннеля на helios: API_TARGET=http://localhost:23456 npm run dev
                target: process.env.API_TARGET ?? 'http://localhost:8080',
                changeOrigin: true,
            },
        },
    },
});
