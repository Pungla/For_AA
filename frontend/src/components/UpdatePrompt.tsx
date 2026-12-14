import { useRegisterSW } from 'virtual:pwa-register/react';

/**
 * Регистрирует service worker и сообщает, когда загружена новая версия приложения.
 */
export default function UpdatePrompt() {
  const {
    needRefresh: [needRefresh, setNeedRefresh],
    updateServiceWorker,
  } = useRegisterSW();

  // в режиме разработки service worker пересобирается при каждой загрузке,
  // и сообщение появлялось бы постоянно
  if (!needRefresh || import.meta.env.DEV) return null;

  return (
    <div className="toasts">
      <div className="toast">
        Доступна новая версия
        <button type="button" onClick={() => updateServiceWorker(true)}>
          Обновить
        </button>
        <button type="button" onClick={() => setNeedRefresh(false)}>
          Позже
        </button>
      </div>
    </div>
  );
}
