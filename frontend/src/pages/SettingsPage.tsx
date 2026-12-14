import { useEffect, useState } from 'react';
import { Link } from 'react-router';
import { profileApi, pushApi, settingsApi } from '../api';
import { errorMessage } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import Toggle from '../components/Toggle';
import { useToast } from '../components/Toast';
import { useApi } from '../hooks/useApi';
import { isIos, isStandalone, useInstallPrompt } from '../hooks/useInstallPrompt';
import { formatDateTime } from '../lib/format';
import { LANGUAGES } from '../lib/languages';
import { getPendingReviews } from '../lib/offline';
import { disablePush, enablePush, notificationPermission, type PushResult } from '../lib/push';
import type { CardDirection, Settings, User } from '../types';
import './SettingsPage.css';

const DIRECTIONS: { value: CardDirection; label: string }[] = [
  { value: 'FOREIGN_FIRST', label: 'Слово → перевод' },
  { value: 'NATIVE_FIRST', label: 'Перевод → слово' },
  { value: 'MIXED', label: 'Вперемешку' },
];

const INTERVAL_FIELDS: {
  key: 'againMinutes' | 'hardDays' | 'goodDays' | 'easyDays';
  label: string;
  hint: string;
  unit: string;
}[] = [
  { key: 'againMinutes', label: 'Не помню', hint: 'Карточка вернётся в тот же день', unit: 'мин' },
  { key: 'hardDays', label: 'Сложно', hint: 'Вспомнили с трудом', unit: 'дн.' },
  { key: 'goodDays', label: 'Хорошо', hint: 'Вспомнили, немного подумав', unit: 'дн.' },
  { key: 'easyDays', label: 'Легко', hint: 'Вспомнили сразу', unit: 'дн.' },
];

const DEFAULT_INTERVALS = { againMinutes: 10, hardDays: 1, goodDays: 3, easyDays: 7 };

function timezones(current: string): string[] {
  const all = typeof Intl.supportedValuesOf === 'function' ? Intl.supportedValuesOf('timeZone') : [];
  return all.includes(current) ? all : [current, ...all];
}

function pushStatus(permission: PushResult): string {
  if (permission === 'unsupported') {
    return isIos()
      ? 'На iPhone уведомления работают, только если добавить приложение на экран «Домой» (iOS 16.4 и новее).'
      : 'Этот браузер не поддерживает push-уведомления.';
  }
  if (permission === 'denied') {
    return 'Уведомления запрещены в настройках браузера. Разрешите их для этого сайта, чтобы получать напоминания.';
  }
  return 'Напоминания приходят, даже когда приложение закрыто.';
}

export default function SettingsPage() {
  const { user, updateUser, logout } = useAuth();
  const { showToast } = useToast();
  const { data: settings, setData: setSettings, loading, error } = useApi(() => settingsApi.get(), []);
  const [permission, setPermission] = useState(notificationPermission);
  const [pushBusy, setPushBusy] = useState(false);
  const [name, setName] = useState(user?.name ?? '');
  const { canInstall, install } = useInstallPrompt();
  const deviceZone = Intl.DateTimeFormat().resolvedOptions().timeZone;
  const pushInfo = useApi(() => pushApi.status(), []);
  const [deviceSubscribed, setDeviceSubscribed] = useState<boolean | null>(null);

  // подписано ли именно это устройство (браузер), а не аккаунт в целом
  useEffect(() => {
    if (!('serviceWorker' in navigator)) return;
    navigator.serviceWorker.getRegistration()
      .then((registration) => registration?.pushManager.getSubscription())
      .then((subscription) => setDeviceSubscribed(Boolean(subscription)))
      .catch(() => setDeviceSubscribed(false));
  }, [settings?.notificationsEnabled]);

  async function save(patch: Partial<Settings>) {
    if (!settings) return;
    const previous = settings;
    setSettings({ ...settings, ...patch });
    try {
      setSettings(await settingsApi.update({ ...previous, ...patch }));
    } catch (e) {
      setSettings(previous);
      showToast(errorMessage(e), { error: true });
    }
  }

  async function saveProfile(patch: Partial<Pick<User, 'name' | 'nativeLanguage' | 'targetLanguage'>>) {
    if (!user) return;
    try {
      const updated = await profileApi.update({
        name: user.name,
        nativeLanguage: user.nativeLanguage,
        targetLanguage: user.targetLanguage,
        ...patch,
      });
      updateUser(updated);
      showToast('Сохранено');
    } catch (e) {
      showToast(errorMessage(e), { error: true });
    }
  }

  async function toggleNotifications(enabled: boolean) {
    setPushBusy(true);
    try {
      if (enabled) {
        const result = await enablePush();
        setPermission(result);
        if (result !== 'granted') {
          showToast(pushStatus(result), { error: true });
          return;
        }
      } else {
        await disablePush();
      }
      await save({ notificationsEnabled: enabled });
      pushInfo.reload();
    } catch (e) {
      showToast(errorMessage(e), { error: true });
    } finally {
      setPushBusy(false);
    }
  }

  function saveInterval(key: 'againMinutes' | 'hardDays' | 'goodDays' | 'easyDays', input: HTMLInputElement) {
    if (!settings) return;
    const max = key === 'againMinutes' ? 1440 : 365;
    const value = Math.min(max, Math.max(1, Math.round(Number(input.value)) || 1));
    input.value = String(value);
    if (value !== settings[key]) save({ [key]: value });
  }

  async function sendTest() {
    try {
      const { delivered } = await pushApi.test();
      if (delivered > 0) {
        showToast('Тестовое уведомление отправлено');
        pushInfo.reload();
      } else {
        showToast('Нет подписанных устройств. Включите уведомления', { error: true });
      }
    } catch (e) {
      showToast(errorMessage(e), { error: true });
    }
  }

  async function handleLogout() {
    const pending = getPendingReviews().length;
    if (pending > 0 && !window.confirm(`Есть ответы, которые ещё не отправлены на сервер (${pending}). Выйти всё равно?`)) {
      return;
    }
    await logout();
  }

  if (!user) return null;

  return (
    <div className="settings">
      <h1>Настройки</h1>

      <section className="settings__section">
        <h2>Профиль</h2>
        <div className="settings__list">
          <div className="setting">
            <span className="setting__title">Email</span>
            <span className="muted">{user.email}</span>
          </div>
          <label className="setting">
            <span className="setting__title">Имя</span>
            <input
              className="input setting__control"
              value={name}
              placeholder="Не указано"
              onChange={(e) => setName(e.target.value)}
              onBlur={() => name.trim() !== (user.name ?? '') && saveProfile({ name: name.trim() || null })}
            />
          </label>
          <label className="setting">
            <span className="setting__title">Изучаемый язык</span>
            <select
              className="select setting__control"
              value={user.targetLanguage}
              onChange={(e) => saveProfile({ targetLanguage: e.target.value })}
            >
              {LANGUAGES.filter((l) => l.code !== user.nativeLanguage).map((language) => (
                <option key={language.code} value={language.code}>
                  {language.name}
                </option>
              ))}
            </select>
          </label>
          <label className="setting">
            <span className="setting__title">Родной язык</span>
            <select
              className="select setting__control"
              value={user.nativeLanguage}
              onChange={(e) => saveProfile({ nativeLanguage: e.target.value })}
            >
              {LANGUAGES.filter((l) => l.code !== user.targetLanguage).map((language) => (
                <option key={language.code} value={language.code}>
                  {language.name}
                </option>
              ))}
            </select>
          </label>
        </div>
        <p className="settings__note">Карточки хранятся отдельно для каждого языка, при переключении ничего не теряется.</p>
      </section>

      {loading && !settings && <div className="loader" />}
      {error && !settings && <div className="error-box">{error}</div>}

      {settings && (
        <>
          <section className="settings__section">
            <h2>Обучение</h2>
            <div className="settings__list">
              <label className="setting">
                <span className="setting__text">
                  <span className="setting__title">Новых карточек в день</span>
                  <span className="setting__hint">Остальные новые слова подождут до завтра</span>
                </span>
                <input
                  className="input setting__control setting__control--short"
                  type="number"
                  min={0}
                  max={200}
                  defaultValue={settings.newCardsPerDay}
                  onBlur={(e) => {
                    const value = Math.min(200, Math.max(0, Number(e.target.value) || 0));
                    e.target.value = String(value);
                    if (value !== settings.newCardsPerDay) save({ newCardsPerDay: value });
                  }}
                />
              </label>
              <label className="setting">
                <span className="setting__title">Что показывать первым</span>
                <select
                  className="select setting__control"
                  value={settings.cardDirection}
                  onChange={(e) => save({ cardDirection: e.target.value as CardDirection })}
                >
                  {DIRECTIONS.map((direction) => (
                    <option key={direction.value} value={direction.value}>
                      {direction.label}
                    </option>
                  ))}
                </select>
              </label>
              <div className="setting">
                <span className="setting__text">
                  <span className="setting__title">Произносить слово</span>
                  <span className="setting__hint">Озвучка встроенным синтезатором речи браузера</span>
                </span>
                <Toggle checked={settings.autoSpeak} onChange={(value) => save({ autoSpeak: value })} />
              </div>
            </div>
          </section>

          <section className="settings__section">
            <h2>Интервалы повторения</h2>
            <div className="settings__list">
              {INTERVAL_FIELDS.map((field) => (
                <label key={field.key} className="setting">
                  <span className="setting__text">
                    <span className="setting__title">{field.label}</span>
                    <span className="setting__hint">{field.hint}</span>
                  </span>
                  <span className="setting__range">
                    через
                    <input
                      key={settings[field.key]}
                      className="input setting__control--short setting__number"
                      type="number"
                      min={1}
                      max={field.key === 'againMinutes' ? 1440 : 365}
                      defaultValue={settings[field.key]}
                      onBlur={(e) => saveInterval(field.key, e.target)}
                    />
                    {field.unit}
                  </span>
                </label>
              ))}
            </div>
            <p className="settings__note">
              Это интервалы после первого ответа. Дальше они растут сами: при «Хорошо» умножаются на коэффициент
              лёгкости карточки (сначала 2,5), при «Сложно» — на 1,2.{' '}
              <button type="button" className="link-btn" onClick={() => save(DEFAULT_INTERVALS)}>
                Вернуть 10 мин / 1 / 3 / 7 дней
              </button>
            </p>
          </section>

          <section className="settings__section">
            <h2>Уведомления</h2>
            <div className="settings__list">
              <div className="setting">
                <span className="setting__text">
                  <span className="setting__title">Push-уведомления</span>
                  <span className="setting__hint">{pushStatus(permission)}</span>
                </span>
                <Toggle
                  checked={settings.notificationsEnabled && permission === 'granted'}
                  disabled={pushBusy || permission === 'unsupported'}
                  onChange={toggleNotifications}
                />
              </div>
              <label className="setting">
                <span className="setting__text">
                  <span className="setting__title">Ежедневное напоминание</span>
                  <span className="setting__hint">Сколько карточек ждёт сегодня, или что вы давно не занимались</span>
                </span>
                <input
                  className="input setting__control setting__control--short"
                  type="time"
                  value={settings.notificationTime}
                  onChange={(e) => e.target.value && save({ notificationTime: e.target.value })}
                />
              </label>
              <div className="setting">
                <span className="setting__text">
                  <span className="setting__title">Напоминать в течение дня</span>
                  <span className="setting__hint">
                    Как только у карточек подходит срок, например через 10 минут после «Не помню». В уведомлении будут
                    сами слова
                  </span>
                </span>
                <Toggle checked={settings.intervalReminders} onChange={(value) => save({ intervalReminders: value })} />
              </div>
              <div className="setting">
                <span className="setting__text">
                  <span className="setting__title">Не беспокоить</span>
                  <span className="setting__hint">В это время напоминания в течение дня не приходят</span>
                </span>
                <span className="setting__range">
                  с
                  <input
                    className="input setting__control--short"
                    type="time"
                    value={settings.quietFrom}
                    onChange={(e) => e.target.value && save({ quietFrom: e.target.value })}
                    aria-label="Начало"
                  />
                  до
                  <input
                    className="input setting__control--short"
                    type="time"
                    value={settings.quietTo}
                    onChange={(e) => e.target.value && save({ quietTo: e.target.value })}
                    aria-label="Конец"
                  />
                </span>
              </div>
              <label className="setting">
                <span className="setting__text">
                  <span className="setting__title">Часовой пояс</span>
                  {settings.timezone !== deviceZone && (
                    <span className="setting__hint">
                      На устройстве другой пояс: {deviceZone}.{' '}
                      <button type="button" className="link-btn" onClick={() => save({ timezone: deviceZone })}>
                        Использовать его
                      </button>
                    </span>
                  )}
                </span>
                <select
                  className="select setting__control"
                  value={settings.timezone}
                  onChange={(e) => save({ timezone: e.target.value })}
                >
                  {timezones(settings.timezone).map((zone) => (
                    <option key={zone} value={zone}>
                      {zone}
                    </option>
                  ))}
                </select>
              </label>
            </div>
            <button className="btn btn--sm settings__test" onClick={sendTest} disabled={!settings.notificationsEnabled}>
              Отправить тестовое уведомление
            </button>

            {pushInfo.data && (
              <div className="push-status">
                <p>
                  Это устройство:{' '}
                  <strong>{deviceSubscribed ? 'подписано' : 'не подписано'}</strong>. Всего подписанных устройств:{' '}
                  <strong>{pushInfo.data.devices}</strong>.
                </p>
                {pushInfo.data.recent.length > 0 ? (
                  <>
                    <p className="muted small">Последние уведомления:</p>
                    <ul className="push-status__list">
                      {pushInfo.data.recent.map((item) => (
                        <li key={item.sentAt + item.type}>
                          <span className="push-status__time">{formatDateTime(item.sentAt)}</span>
                          <span>
                            <strong>{item.title}</strong> {item.body}
                          </span>
                          <span className={item.delivered > 0 ? 'push-status__ok' : 'push-status__fail'}>
                            {item.delivered > 0 ? 'доставлено' : 'не доставлено'}
                          </span>
                        </li>
                      ))}
                    </ul>
                  </>
                ) : (
                  <p className="muted small">Уведомлений ещё не было.</p>
                )}
              </div>
            )}
          </section>
        </>
      )}

      <section className="settings__section">
        <h2>Приложение</h2>
        <div className="settings__list">
          <div className="setting">
            <span className="setting__text">
              <span className="setting__title">Установка</span>
              <span className="setting__hint">
                {isStandalone()
                  ? 'Приложение установлено на это устройство.'
                  : canInstall
                    ? 'Значок появится на главном экране, приложение будет работать без интернета.'
                    : isIos()
                      ? 'В Safari нажмите «Поделиться» и выберите «На экран Домой».'
                      : 'Если кнопки нет, откройте меню браузера и выберите «Установить приложение».'}
              </span>
            </span>
            {canInstall && (
              <button className="btn btn--primary btn--sm" onClick={install}>
                Установить
              </button>
            )}
          </div>
          <div className="setting">
            <span className="setting__text">
              <span className="setting__title">Repetitio 1.0</span>
              <span className="setting__hint">Интервальные повторения по модифицированному алгоритму SM-2</span>
            </span>
          </div>
        </div>
        {user.role === 'ADMIN' && (
          <Link to="/admin" className="btn settings__logout">
            Администрирование
          </Link>
        )}{' '}
        <button className="btn btn--danger settings__logout" onClick={handleLogout}>
          Выйти из аккаунта
        </button>
      </section>
    </div>
  );
}
