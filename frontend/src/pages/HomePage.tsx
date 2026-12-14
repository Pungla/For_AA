import { useEffect, useState } from 'react';
import { Link } from 'react-router';
import { settingsApi, studyApi } from '../api';
import { errorMessage } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import Icon from '../components/Icon';
import { useToast } from '../components/Toast';
import { useApi } from '../hooks/useApi';
import { isIos, isStandalone, useInstallPrompt } from '../hooks/useInstallPrompt';
import { formatDue, greeting, plural } from '../lib/format';
import { SYNCED_EVENT } from '../lib/offline';
import { enablePush, notificationPermission } from '../lib/push';
import type { DayActivity } from '../types';
import './HomePage.css';

const weekdayFormat = new Intl.DateTimeFormat('ru-RU', { weekday: 'short' });
const todayFormat = new Intl.DateTimeFormat('ru-RU', { weekday: 'long', day: 'numeric', month: 'long' });

export default function HomePage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const { data: summary, error, loading, reload } = useApi(() => studyApi.summary(), [user?.targetLanguage]);
  const { canInstall, install } = useInstallPrompt();
  const [permission, setPermission] = useState(notificationPermission);

  useEffect(() => {
    window.addEventListener(SYNCED_EVENT, reload);
    return () => window.removeEventListener(SYNCED_EVENT, reload);
  }, [reload]);

  async function turnOnNotifications() {
    try {
      const result = await enablePush();
      setPermission(result);
      if (result === 'granted') {
        const settings = await settingsApi.get();
        await settingsApi.update({ ...settings, notificationsEnabled: true });
        showToast('Напоминания включены');
      } else if (result === 'denied') {
        showToast('Уведомления запрещены в настройках браузера', { error: true });
      }
    } catch (e) {
      showToast(errorMessage(e), { error: true });
    }
  }

  const name = user?.name ? `, ${user.name}` : '';

  return (
    <div className="home">
      <div className="home__hello">
        <h1>
          {greeting()}
          {name}
        </h1>
        <p className="muted">{todayFormat.format(new Date())}</p>
      </div>

      {loading && !summary && <div className="loader" />}
      {error && !summary && <div className="error-box">{error}</div>}

      {summary && (
        <div className="home__grid">
          <section className="today">
            <div className="today__head">
              <h2>Сегодня</h2>
              {summary.reviewedToday > 0 && (
                <span className="muted small">Уже повторено: {summary.reviewedToday}</span>
              )}
            </div>

            {summary.totalCards === 0 ? (
              <>
                <p>У вас пока нет карточек. Добавьте свои слова или возьмите готовый тематический словарь.</p>
                <div className="form-actions">
                  <Link to="/cards?new=1" className="btn btn--primary">
                    Добавить карточку
                  </Link>
                  <Link to="/library" className="btn">
                    Открыть словари
                  </Link>
                </div>
              </>
            ) : summary.dueNow + summary.newAvailable > 0 ? (
              <>
                <div className="today__numbers">
                  <div className="today__number">
                    <strong>{summary.dueNow}</strong>
                    <span>{plural(summary.dueNow, 'карточка', 'карточки', 'карточек')} к повторению</span>
                  </div>
                  <div className="today__number">
                    <strong>{summary.newAvailable}</strong>
                    <span>{plural(summary.newAvailable, 'новое слово', 'новых слова', 'новых слов')}</span>
                  </div>
                </div>
                <Link to="/study" className="btn btn--primary btn--lg">
                  <Icon name="play" />
                  Начать занятие
                </Link>
              </>
            ) : (
              <>
                <p className="today__done">На сегодня всё!</p>
                <p className="muted">
                  {summary.nextReviewAt
                    ? `Следующее повторение ${formatDue(summary.nextReviewAt)}.`
                    : 'Добавьте новые слова, чтобы продолжить.'}
                </p>
                <Link to="/cards?new=1" className="btn">
                  <Icon name="plus" />
                  Добавить слова
                </Link>
              </>
            )}
          </section>

          <section className="panel streak">
            <div className="streak__head">
              <span className={summary.streak > 0 ? 'streak__icon streak__icon--active' : 'streak__icon'}>
                <Icon name="flame" size={24} />
              </span>
              <div>
                <strong>
                  {summary.streak} {plural(summary.streak, 'день', 'дня', 'дней')} подряд
                </strong>
                <span className="muted small">
                  {summary.streak > 0 ? 'Не прерывайте серию' : 'Серия начнётся с первого занятия'}
                </span>
              </div>
            </div>
            <Week days={summary.week} />
          </section>
        </div>
      )}

      {permission === 'default' && (
        <div className="notice">
          <Icon name="bell" size={24} />
          <div>
            <strong>Включите напоминания</strong>
            <p className="muted small">Приложение подскажет, когда подойдёт срок повторения карточек.</p>
            <button className="btn btn--primary btn--sm" onClick={turnOnNotifications}>
              Включить
            </button>
          </div>
        </div>
      )}

      {canInstall && (
        <div className="notice">
          <Icon name="download" size={24} />
          <div>
            <strong>Установите приложение</strong>
            <p className="muted small">Оно будет открываться с главного экрана и работать без интернета.</p>
            <button className="btn btn--primary btn--sm" onClick={install}>
              Установить
            </button>
          </div>
        </div>
      )}

      {!canInstall && isIos() && !isStandalone() && (
        <div className="notice">
          <Icon name="download" size={24} />
          <div>
            <strong>Добавьте приложение на экран «Домой»</strong>
            <p className="muted small">
              Нажмите «Поделиться» в Safari и выберите «На экран Домой». Так будут приходить напоминания.
            </p>
          </div>
        </div>
      )}

      <nav className="quick" aria-label="Быстрые действия">
        <Link to="/cards?new=1">
          <Icon name="plus" />
          Добавить слово
        </Link>
        <Link to="/library">
          <Icon name="book" />
          Словари
        </Link>
        <Link to="/cards?tab=decks">
          <Icon name="cards" />
          Мои наборы
        </Link>
        <Link to="/quiz">
          <Icon name="check" />
          Проверить себя
        </Link>
      </nav>
    </div>
  );
}

function Week({ days }: { days: DayActivity[] }) {
  return (
    <div className="week">
      {days.map((day, index) => {
        const isToday = index === days.length - 1;
        const label = weekdayFormat.format(new Date(`${day.date}T12:00:00`));
        return (
          <div key={day.date} className={isToday ? 'week__day week__day--today' : 'week__day'}>
            <span
              className={day.reviews > 0 ? 'week__dot week__dot--active' : 'week__dot'}
              title={`${day.reviews} ${plural(day.reviews, 'ответ', 'ответа', 'ответов')}`}
            />
            {label}
          </div>
        );
      })}
    </div>
  );
}
