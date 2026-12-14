import { useCallback, useEffect, useRef, useState } from 'react';
import { Link, useSearchParams } from 'react-router';
import { settingsApi, studyApi } from '../api';
import { errorMessage } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import Icon from '../components/Icon';
import { useToast } from '../components/Toast';
import { useApi } from '../hooks/useApi';
import { formatDue, formatInterval, plural } from '../lib/format';
import { highlight } from '../lib/highlight';
import { getPendingReviews } from '../lib/offline';
import { firstIntervals, submitReview } from '../lib/review';
import { canSpeak, speak } from '../lib/speech';
import type { CardDirection, Rating, Settings, StudyCard } from '../types';
import './StudyPage.css';

interface QueueItem extends StudyCard {
  // какая сторона карточки показывается первой
  front: 'word' | 'translation';
  key: number;
}

// карточка после ответа «Не помню» ждёт своего срока и потом возвращается в очередь
interface WaitingItem {
  item: QueueItem;
  dueAt: number;
}

const RATINGS: { rating: Rating; label: string; key: string }[] = [
  { rating: 'AGAIN', label: 'Не помню', key: '1' },
  { rating: 'HARD', label: 'Сложно', key: '2' },
  { rating: 'GOOD', label: 'Хорошо', key: '3' },
  { rating: 'EASY', label: 'Легко', key: '4' },
];

function pickFront(direction: CardDirection): QueueItem['front'] {
  if (direction === 'NATIVE_FIRST') return 'translation';
  if (direction === 'MIXED') return Math.random() < 0.5 ? 'word' : 'translation';
  return 'word';
}

export default function StudyPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [searchParams] = useSearchParams();
  const deckId = Number(searchParams.get('deck')) || undefined;

  const [queue, setQueue] = useState<QueueItem[] | null>(null);
  const [waiting, setWaiting] = useState<WaitingItem[]>([]);
  const [settings, setSettings] = useState<Settings | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [flipped, setFlipped] = useState(false);
  const [result, setResult] = useState({ answered: 0, correct: 0 });
  const [savedOffline, setSavedOffline] = useState(0);
  const [now, setNow] = useState(() => Date.now());
  const keyCounter = useRef(0);

  useEffect(() => {
    let cancelled = false;
    Promise.all([studyApi.queue(deckId), settingsApi.get().catch(() => null)])
      .then(([data, loadedSettings]) => {
        if (cancelled) return;
        // на карточки, отвеченные без сети, второй раз не отвечаем
        const answered = new Set(getPendingReviews().map((review) => review.cardId));
        const direction = loadedSettings?.cardDirection ?? 'FOREIGN_FIRST';
        setSettings(loadedSettings);
        setQueue(
          data.cards
            .filter((card) => !answered.has(card.id))
            .map((card) => ({ ...card, front: pickFront(direction), key: keyCounter.current++ })),
        );
      })
      .catch((e) => {
        if (!cancelled) setError(errorMessage(e));
      });
    return () => {
      cancelled = true;
    };
  }, [deckId, user?.targetLanguage]);

  // раз в несколько секунд возвращаем в очередь карточки, у которых подошёл срок
  useEffect(() => {
    if (waiting.length === 0) return;
    const timer = setInterval(() => setNow(Date.now()), 5000);
    return () => clearInterval(timer);
  }, [waiting.length]);

  useEffect(() => {
    const ready = waiting.filter((w) => w.dueAt <= now);
    if (ready.length === 0) return;
    setWaiting((list) => list.filter((w) => w.dueAt > now));
    setQueue((list) => [...(list ?? []), ...ready.map((w) => w.item)]);
  }, [now, waiting]);

  const current = queue?.[0];

  // автоматическое произношение, когда на экране появляется иностранное слово.
  // зависим от key, а не от самой карточки, чтобы не повторять звук при каждом рендере
  const currentKey = current?.key;
  useEffect(() => {
    if (!current || !user || !settings?.autoSpeak) return;
    const wordJustAppeared = current.front === 'word' ? !flipped : flipped;
    if (wordJustAppeared) speak(current.word, user.targetLanguage);
  }, [currentKey, flipped]);

  const answer = useCallback(
    (rating: Rating) => {
      if (!queue || queue.length === 0 || !flipped) return;
      const card = queue[0];
      setQueue(queue.slice(1));
      setFlipped(false);
      setResult((r) => ({ answered: r.answered + 1, correct: r.correct + (rating === 'AGAIN' ? 0 : 1) }));

      if (rating === 'AGAIN') {
        // карточка вернётся через интервал «Не помню» (по умолчанию 10 минут), как и на сервере
        const restarted: QueueItem = {
          ...card,
          status: 'LEARNING',
          repetitionCount: 0,
          intervals: firstIntervals(settings),
          key: keyCounter.current++,
        };
        setWaiting((list) => [...list, { item: restarted, dueAt: Date.now() + card.intervals.AGAIN * 60000 }]);
      }

      submitReview(card.id, rating)
        .then((res) => {
          if (res.status === 'offline') setSavedOffline((n) => n + 1);
        })
        .catch((e) => showToast(errorMessage(e), { error: true }));
    },
    [queue, flipped, settings, showToast],
  );

  function repeatNow() {
    setQueue((list) => [...(list ?? []), ...waiting.map((w) => w.item)]);
    setWaiting([]);
  }

  useEffect(() => {
    function onKeyDown(event: KeyboardEvent) {
      if (event.target instanceof HTMLInputElement || event.target instanceof HTMLTextAreaElement) return;
      if (event.code === 'Space' || event.key === 'Enter') {
        event.preventDefault();
        setFlipped(true);
        return;
      }
      const button = RATINGS.find((item) => item.key === event.key);
      if (button) answer(button.rating);
    }
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [answer]);

  if (error && !queue) {
    return (
      <div className="study">
        <div className="error-box">{error}</div>
        <Link to="/" className="btn">
          На главную
        </Link>
      </div>
    );
  }
  if (!queue || !user) {
    return <div className="loader" />;
  }
  if (!current) {
    if (waiting.length > 0) {
      return <Waiting waiting={waiting} now={now} onRepeatNow={repeatNow} />;
    }
    return result.answered > 0 ? <Finished {...result} /> : <NothingToStudy />;
  }

  const total = result.answered + queue.length + waiting.length;
  const language = user.targetLanguage;
  const speakButton = canSpeak() && (
    <button
      type="button"
      className="icon-btn flashcard__speak"
      aria-label="Произнести"
      onClick={(event) => {
        event.stopPropagation();
        speak(current.word, language);
      }}
    >
      <Icon name="sound" />
    </button>
  );
  const transcription = current.transcription && <p className="flashcard__transcription">{current.transcription}</p>;

  return (
    <div className="study">
      <div className="study__top">
        <Link to="/" className="icon-btn" aria-label="Закончить занятие">
          <Icon name="close" />
        </Link>
        <div className="progress" aria-hidden="true">
          <div className="progress__bar" style={{ width: `${(result.answered / total) * 100}%` }} />
        </div>
        <span className="study__count">
          {result.answered} / {total}
        </span>
      </div>

      <div
        key={current.key}
        className={flipped ? 'flashcard flashcard--flipped' : 'flashcard'}
        onClick={() => setFlipped(true)}
      >
        <div className="flashcard__inner">
          <div className="flashcard__face flashcard__front" aria-hidden={flipped}>
            {current.status === 'NEW' && <span className="flashcard__tag">новое слово</span>}
            {current.status === 'LEARNING' && <span className="flashcard__tag">повтор после ошибки</span>}
            {current.front === 'word' ? (
              <>
                {speakButton}
                <p className="flashcard__word">{current.word}</p>
                {transcription}
              </>
            ) : (
              <p className="flashcard__word">{current.translation}</p>
            )}
          </div>
          <div className="flashcard__face flashcard__back" aria-hidden={!flipped}>
            {speakButton}
            <p className="flashcard__word">{current.word}</p>
            {transcription}
            <p className="flashcard__translation">{current.translation}</p>
            {current.example && <p className="flashcard__example">{highlight(current.example, current.word)}</p>}
          </div>
        </div>
      </div>

      {flipped ? (
        <div className="rating">
          {RATINGS.map(({ rating, label }) => (
            <button
              key={rating}
              type="button"
              className={`rating__btn rating__btn--${rating.toLowerCase()}`}
              onClick={() => answer(rating)}
            >
              {label}
              <small>{formatInterval(current.intervals[rating])}</small>
            </button>
          ))}
        </div>
      ) : (
        <button type="button" className="btn btn--primary btn--lg btn--block" onClick={() => setFlipped(true)}>
          {current.front === 'word' ? 'Показать перевод' : 'Показать слово'}
        </button>
      )}

      <p className="study__hint">Пробел — показать ответ, клавиши 1–4 — оценка</p>
      {savedOffline > 0 && (
        <p className="study__offline">
          Без сети сохранено ответов: {savedOffline}. Они отправятся, когда появится интернет.
        </p>
      )}
    </div>
  );
}

function Waiting({ waiting, now, onRepeatNow }: { waiting: WaitingItem[]; now: number; onRepeatNow: () => void }) {
  const nextAt = Math.min(...waiting.map((w) => w.dueAt));
  const minutes = Math.max(1, Math.ceil((nextAt - now) / 60000));
  const single = waiting.length === 1;

  return (
    <div className="study">
      <div className="study-done">
        <h1>Почти всё</h1>
        <p>
          {single ? 'Осталось слово, которое вы не вспомнили' : 'Остались слова, которые вы не вспомнили'}:{' '}
          <strong>{waiting.map((w) => w.item.word).join(', ')}</strong>.
        </p>
        <p className="muted">
          {single ? 'Повторим его' : 'Повторим их'} через {minutes} {plural(minutes, 'минуту', 'минуты', 'минут')}:
          с небольшой паузой слово запоминается лучше. Можно закрыть приложение, при включённых уведомлениях
          придёт напоминание.
        </p>
        <div className="form-actions">
          <button className="btn btn--primary" onClick={onRepeatNow}>
            Повторить сейчас
          </button>
          <Link to="/" className="btn">
            На главную
          </Link>
        </div>
      </div>
    </div>
  );
}

function Finished({ answered, correct }: { answered: number; correct: number }) {
  const { data: summary } = useApi(() => studyApi.summary(), []);
  const percent = Math.round((correct / answered) * 100);

  return (
    <div className="study">
      <div className="study-done">
        <h1>Занятие завершено</h1>
        <div className="study-done__numbers">
          <div>
            <strong>{answered}</strong>
            <span>ответов</span>
          </div>
          <div>
            <strong>{percent}%</strong>
            <span>правильных</span>
          </div>
        </div>
        {summary?.nextReviewAt && (
          <p className="muted">Следующее повторение {formatDue(summary.nextReviewAt)}.</p>
        )}
        <div className="form-actions">
          <Link to="/" className="btn btn--primary">
            На главную
          </Link>
          <Link to="/quiz" className="btn">
            Проверить себя
          </Link>
        </div>
      </div>
    </div>
  );
}

function NothingToStudy() {
  const { data: summary } = useApi(() => studyApi.summary(), []);

  return (
    <div className="study">
      <div className="empty">
        <h1>Сейчас повторять нечего</h1>
        <p>
          {summary?.nextReviewAt
            ? `Следующие карточки ${formatDue(summary.nextReviewAt)}.`
            : 'Добавьте слова, и они появятся здесь.'}
        </p>
        <div className="form-actions" style={{ justifyContent: 'center' }}>
          <Link to="/cards?new=1" className="btn btn--primary">
            Добавить слова
          </Link>
          <Link to="/library" className="btn">
            Словари
          </Link>
        </div>
      </div>
    </div>
  );
}
