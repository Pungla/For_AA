import { defineConfig, type ProxyOptions } from 'vite';
import react from '@vitejs/plugin-react';
import { VitePWA } from 'vite-plugin-pwa';

// Запросы к API идут через прокси Vite. Заголовок Origin убираем, чтобы сервер
// не отклонял их проверкой CORS, если Vite запустился не на 5173 (например, порт был занят).
const apiProxy: Record<string, ProxyOptions> = {
  '/api': {
    target: 'http://localhost:8080',
    configure: (proxy) => {
      proxy.on('proxyReq', (proxyReq) => proxyReq.removeHeader('origin'));
    },
  },
};

export default defineConfig({
  plugins: [
    react(),
    VitePWA({
      // свой service worker (src/sw.ts): кроме кэширования он обрабатывает push-события
      strategies: 'injectManifest',
      srcDir: 'src',
      filename: 'sw.ts',
      registerType: 'prompt',
      injectManifest: {
        globPatterns: ['**/*.{js,css,html,svg,png,ico,woff2}'],
      },
      manifest: {
        name: 'Repetitio — карточки для изучения слов',
        short_name: 'Repetitio',
        description: 'Изучение иностранных слов по методу интервальных повторений с напоминаниями',
        lang: 'ru',
        start_url: '/',
        scope: '/',
        display: 'standalone',
        orientation: 'portrait',
        background_color: '#f4f1ea',
        theme_color: '#2f5d8a',
        icons: [
          { src: 'pwa-64x64.png', sizes: '64x64', type: 'image/png' },
          { src: 'pwa-192x192.png', sizes: '192x192', type: 'image/png' },
          { src: 'pwa-512x512.png', sizes: '512x512', type: 'image/png' },
          { src: 'maskable-icon-512x512.png', sizes: '512x512', type: 'image/png', purpose: 'maskable' },
        ],
        shortcuts: [
          { name: 'Начать занятие', short_name: 'Учить', url: '/study', icons: [{ src: 'pwa-192x192.png', sizes: '192x192' }] },
          { name: 'Добавить карточку', short_name: 'Добавить', url: '/cards?new=1', icons: [{ src: 'pwa-192x192.png', sizes: '192x192' }] },
        ],
      },
      devOptions: {
        enabled: true,
        type: 'module',
        navigateFallback: 'index.html',
      },
    }),
  ],
  server: {
    port: 5173,
    proxy: apiProxy,
  },
  preview: {
    port: 4173,
    proxy: apiProxy,
  },
});
