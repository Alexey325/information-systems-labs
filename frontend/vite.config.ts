import react from '@vitejs/plugin-react';
import { defineConfig } from 'vite';

export default defineConfig({
    plugins: [react()],
    server: {
        proxy: {
            '/api': {
                // для helios: API_TARGET=http://localhost:23456 npm run dev
                target: process.env.API_TARGET ?? 'http://localhost:8080',
                changeOrigin: true,
            },
        },
    },
});
