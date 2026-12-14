/// <reference lib="webworker" />
import { CacheableResponsePlugin } from 'workbox-cacheable-response';
import { clientsClaim } from 'workbox-core';
import { ExpirationPlugin } from 'workbox-expiration';
import { cleanupOutdatedCaches, createHandlerBoundToURL, precacheAndRoute, type PrecacheEntry } from 'workbox-precaching';
import { NavigationRoute, registerRoute } from 'workbox-routing';
import { NetworkFirst } from 'workbox-strategies';

declare let self: ServiceWorkerGlobalScope & { __WB_MANIFEST: Array<PrecacheEntry | string> };

// статика приложения (html, js, css, шрифты, иконки) кладётся в кэш при установке,
// список файлов подставляет vite-plugin-pwa при сборке
precacheAndRoute(self.__WB_MANIFEST);
cleanupOutdatedCaches();
clientsClaim();

// любой адрес внутри приложения открывается из закэшированного index.html - так работает офлайн
if (import.meta.env.PROD) {
  registerRoute(new NavigationRoute(createHandlerBoundToURL('index.html'), { denylist: [/^\/api\//] }));
}

// если сервер лежит, прокси отвечает 5xx - для пользователя это то же самое, что нет сети
const serverErrorAsOffline = {
  fetchDidSucceed: async ({ response }: { response: Response }) => {
    if (response.status >= 500) {
      throw new Error(`Server responded with ${response.status}`);
    }
    return response;
  },
};

// данные с сервера: сначала сеть, а если её нет - последний сохранённый ответ
registerRoute(
  ({ url, request }) => url.pathname.startsWith('/api/') && request.method === 'GET',
  new NetworkFirst({
    cacheName: 'api-cache',
    networkTimeoutSeconds: 5,
    plugins: [
      serverErrorAsOffline,
      new CacheableResponsePlugin({ statuses: [200] }),
      new ExpirationPlugin({ maxEntries: 80, maxAgeSeconds: 30 * 24 * 60 * 60 }),
    ],
  }),
);

self.addEventListener('message', (event) => {
  if (event.data?.type === 'SKIP_WAITING') {
    self.skipWaiting();
  }
});

interface PushPayload {
  title?: string;
  body?: string;
  url?: string;
  tag?: string;
}

self.addEventListener('push', (event) => {
  let payload: PushPayload = {};
  try {
    payload = event.data?.json() ?? {};
  } catch {
    payload = { body: event.data?.text() };
  }

  const title = payload.title ?? 'Repetitio';
  const body = payload.body ?? 'Пора повторить слова';
  const url = payload.url ?? '/';

  event.waitUntil(
    (async () => {
      // если приложение открыто и пользователь в нём, системное уведомление только мешает:
      // передаём текст странице, она покажет его у себя (тестовое показываем всегда)
      const windows = await self.clients.matchAll({ type: 'window', includeUncontrolled: true });
      const active = windows.find((client) => client.visibilityState === 'visible' && client.focused);
      if (active && payload.tag !== 'test') {
        active.postMessage({ type: 'REMINDER', title, body, url });
        return;
      }
      await self.registration.showNotification(title, {
        body,
        icon: '/pwa-192x192.png',
        badge: '/badge-96x96.png',
        // уведомление с тем же tag заменяет предыдущее, а не копится в шторке
        tag: payload.tag ?? 'reminder',
        lang: 'ru',
        data: { url },
      });
    })(),
  );
});

self.addEventListener('notificationclick', (event) => {
  event.notification.close();
  const url = new URL(event.notification.data?.url ?? '/', self.location.origin).href;

  event.waitUntil(
    (async () => {
      const windows = await self.clients.matchAll({ type: 'window', includeUncontrolled: true });
      const opened = windows.find((client) => new URL(client.url).origin === self.location.origin);
      if (opened) {
        await opened.focus();
        opened.postMessage({ type: 'NAVIGATE', url });
        return;
      }
      await self.clients.openWindow(url);
    })(),
  );
});
