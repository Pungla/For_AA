import { useEffect, useRef, useState, type FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router';
import { cardsApi, settingsApi, studyApi } from '../api';
import { errorMessage } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import Icon from '../components/Icon';
import { useToast } from '../components/Toast';
import { formatInterval } from '../lib/format';
import { highlight } from '../lib/highlight';
import { findLanguage } from '../lib/languages';
import { getPendingReviews } from '../lib/offline';
import { submitReview } from '../lib/review';
import { canSpeak, speak } from '../lib/speech';
import type { Rating, StudyCard } from '../types';
import './QuizPage.css';

type Kind = 'choice' | 'input';

interface Question {
  card: StudyCard;
  kind: Kind;
  options: string[];
}

type Phase = 'intro' | 'question' | 'answered';

const SELF_RATINGS: { rating: Rating; label: string }[] = [
  { rating: 'HARD', label: 'Сложно' },
  { rating: 'GOOD', label: 'Хорошо' },
  { rating: 'EASY', label: 'Легко' },
];

function shuffle<T>(items: T[]): T[] {
  const result = [...items];
  for (let i = result.length - 1; i > 0; i--) {
    const j = Math.floor(Math.random() * (i + 1));
    [result[i], result[j]] = [result[j], result[i]];
  }
  return result;
}

// при сравнении не важны регистр, лишние пробелы, знаки препинания в конце, "to" у глаголов и артикли
function normalize(value: string): string {
  return value
    .toLowerCase()
    .replace(/[.,!?;:]+$/g, '')
    .replace(/\s+/g, ' ')
    .trim();
}

function withoutArticle(value: string): string {
  return value.replace(/^(to|the|a|an|der|die|das|le|la|les|el|il|lo)\s+/, '').replace(/^l['’]/, '');
}

export function isCorrectAnswer(answer: string, word: string): boolean {
  const a = normalize(answer);
  const w = normalize(word);
  return a === w || withoutArticle(a) === withoutArticle(w);
}

/** Вопросы строятся по очереди на повторение, варианты ответов берутся из всех карточек пользователя. */
function buildQuestions(queue: StudyCard[], allTranslations: string[]): Question[] {
  return queue.map((card, index) => {
    const others = shuffle(allTranslations.filter((t) => t !== card.translation)).slice(0, 3);
    // длинные фразы набирать неудобно - для них всегда выбор из вариантов
    const canChoose = others.length === 3;
    const kind: Kind = canChoose && (index % 2 === 0 || card.word.length > 25) ? 'choice' : 'input';
    return { card, kind, options: shuffle([card.translation, ...others]) };
  });
}

export default function QuizPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [searchParams] = useSearchParams();
  const deckId = Number(searchParams.get('deck')) || undefined;

  const [questions, setQuestions] = useState<Question[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [index, setIndex] = useState(0);
  const [phase, setPhase] = useState<Phase>('question');
  const [chosen, setChosen] = useState<string | null>(null);
  const [typed, setTyped] = useState('');
  const [correct, setCorrect] = useState(false);
  const [score, setScore] = useState({ right: 0, mistakes: [] as string[] });
  const inputRef = useRef<HTMLInputElement>(null);

  useEffect(() => {
    let cancelled = false;
    Promise.all([studyApi.queue(deckId), cardsApi.list(), settingsApi.get().catch(() => null)])
      .then(([queue, cards]) => {
        if (cancelled) return;
        const answered = new Set(getPendingReviews().map((r) => r.cardId));
        const translations = [...new Set(cards.map((card) => card.translation))];
        const built = buildQuestions(queue.cards.filter((card) => !answered.has(card.id)), translations);
        setQuestions(built);
        setPhase(built[0]?.card.status === 'NEW' ? 'intro' : 'question');
      })
      .catch((e) => {
        if (!cancelled) setError(errorMessage(e));
      });
    return () => {
      cancelled = true;
    };
  }, [deckId, user?.targetLanguage]);

  const question = questions?.[index];

  useEffect(() => {
    if (phase === 'question' && question?.kind === 'input') inputRef.current?.focus();
  }, [phase, question]);

  function check(answer: string) {
    if (!question || phase !== 'question') return;
    const isRight =
      question.kind === 'choice' ? answer === question.card.translation : isCorrectAnswer(answer, question.card.word);
    setCorrect(isRight);
    setChosen(answer);
    setPhase('answered');
    if (!isRight) {
      setScore((s) => ({ ...s, mistakes: [...s.mistakes, question.card.word] }));
    }
  }

  async function next(rating: Rating) {
    if (!question || !questions) return;
    if (rating !== 'AGAIN') {
      setScore((s) => ({ ...s, right: s.right + 1 }));
    }
    submitReview(question.card.id, rating).catch((e) => showToast(errorMessage(e), { error: true }));

    const nextIndex = index + 1;
    setIndex(nextIndex);
    setChosen(null);
    setTyped('');
    setPhase(questions[nextIndex]?.card.status === 'NEW' ? 'intro' : 'question');
  }

  function handleSubmit(event: FormEvent) {
    event.preventDefault();
    if (typed.trim()) check(typed);
  }

  // выбор варианта цифрами 1-4, Enter - дальше после ошибки
  useEffect(() => {
    function onKeyDown(event: KeyboardEvent) {
      if (!question) return;
      if (phase === 'question' && question.kind === 'choice') {
        const option = question.options[Number(event.key) - 1];
        if (option) check(option);
      }
      if (phase === 'answered' && !correct && event.key === 'Enter') {
        event.preventDefault();
        next('AGAIN');
      }
    }
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  });

  if (error && !questions) {
    return (
      <div className="quiz">
        <div className="error-box">{error}</div>
      </div>
    );
  }
  if (!questions || !user) {
    return <div className="loader" />;
  }
  if (questions.length === 0) {
    return (
      <div className="quiz">
        <div className="empty">
          <h1>Проверять пока нечего</h1>
          <p>В проверку попадают новые слова и те, которым подошёл срок повторения.</p>
          <div className="form-actions" style={{ justifyContent: 'center' }}>
            <Link to="/library" className="btn btn--primary">
              Добавить слова из словаря
            </Link>
            <Link to="/" className="btn">
              На главную
            </Link>
          </div>
        </div>
      </div>
    );
  }
  if (!question) {
    return <QuizResult total={questions.length} right={score.right} mistakes={score.mistakes} />;
  }

  const card = question.card;
  const speakButton = canSpeak() && (
    <button type="button" className="icon-btn" aria-label="Произнести" onClick={() => speak(card.word, user.targetLanguage)}>
      <Icon name="sound" />
    </button>
  );

  return (
    <div className="quiz">
      <div className="study__top">
        <Link to="/" className="icon-btn" aria-label="Закончить проверку">
          <Icon name="close" />
        </Link>
        <div className="progress" aria-hidden="true">
          <div className="progress__bar" style={{ width: `${(index / questions.length) * 100}%` }} />
        </div>
        <span className="study__count">
          {index + 1} / {questions.length}
        </span>
      </div>

      {phase === 'intro' && (
        <section className="quiz-card">
          <span className="quiz-card__label">Новое слово — запомните</span>
          <div className="quiz-card__word">
            {card.word}
            {speakButton}
          </div>
          {card.transcription && <p className="quiz-card__transcription">{card.transcription}</p>}
          <p className="quiz-card__translation">{card.translation}</p>
          {card.example && <p className="quiz-card__example">{highlight(card.example, card.word)}</p>}
          <button className="btn btn--primary btn--lg" onClick={() => setPhase('question')}>
            Запомнил, проверить
          </button>
        </section>
      )}

      {phase !== 'intro' && question.kind === 'choice' && (
        <section className="quiz-card">
          <span className="quiz-card__label">Выберите перевод</span>
          <div className="quiz-card__word">
            {card.word}
            {speakButton}
          </div>
          {card.transcription && <p className="quiz-card__transcription">{card.transcription}</p>}
          <div className="quiz-options">
            {question.options.map((option, i) => {
              let state = '';
              if (phase === 'answered') {
                if (option === card.translation) state = ' quiz-option--right';
                else if (option === chosen) state = ' quiz-option--wrong';
              }
              return (
                <button
                  key={option}
                  className={`quiz-option${state}`}
                  disabled={phase === 'answered'}
                  onClick={() => check(option)}
                >
                  <span className="quiz-option__key">{i + 1}</span>
                  {option}
                </button>
              );
            })}
          </div>
        </section>
      )}

      {phase !== 'intro' && question.kind === 'input' && (
        <section className="quiz-card">
          <span className="quiz-card__label">Напишите {findLanguage(user.targetLanguage)?.adverb ?? 'на изучаемом языке'}</span>
          <div className="quiz-card__word quiz-card__word--native">{card.translation}</div>
          <form onSubmit={handleSubmit} className="quiz-input">
            <input
              ref={inputRef}
              className="input"
              value={typed}
              onChange={(e) => setTyped(e.target.value)}
              disabled={phase === 'answered'}
              autoCapitalize="none"
              autoComplete="off"
              spellCheck={false}
              lang={user.targetLanguage}
              placeholder="Ваш ответ"
            />
            {phase === 'question' && (
              <button className="btn btn--primary" disabled={!typed.trim()}>
                Проверить
              </button>
            )}
          </form>
        </section>
      )}

      {phase === 'answered' && (
        <section className={correct ? 'quiz-verdict quiz-verdict--right' : 'quiz-verdict quiz-verdict--wrong'}>
          {correct ? (
            <>
              <strong>Верно!</strong>
              <p>Насколько легко было вспомнить?</p>
              <div className="quiz-self">
                {SELF_RATINGS.map(({ rating, label }) => (
                  <button key={rating} className={`rating__btn rating__btn--${rating.toLowerCase()}`} onClick={() => next(rating)}>
                    {label}
                    <small>{formatInterval(card.intervals[rating])}</small>
                  </button>
                ))}
              </div>
            </>
          ) : (
            <>
              <strong>Неверно</strong>
              <p>
                Правильный ответ: <b>{question.kind === 'choice' ? card.translation : card.word}</b>
                {question.kind === 'input' && card.transcription && <span className="transcription">{card.transcription}</span>}
              </p>
              <p className="muted small">Слово вернётся на повторение через {formatInterval(card.intervals.AGAIN)}.</p>
              <button className="btn btn--primary" onClick={() => next('AGAIN')}>
                Дальше
              </button>
            </>
          )}
        </section>
      )}
    </div>
  );
}

function QuizResult({ total, right, mistakes }: { total: number; right: number; mistakes: string[] }) {
  const percent = Math.round((right / total) * 100);
  return (
    <div className="quiz">
      <div className="study-done">
        <h1>Проверка завершена</h1>
        <div className="study-done__numbers">
          <div>
            <strong>
              {right} из {total}
            </strong>
            <span>правильных ответов</span>
          </div>
          <div>
            <strong>{percent}%</strong>
            <span>результат</span>
          </div>
        </div>
        {mistakes.length === 1 && (
          <p>
            Ошибка в слове <strong>{mistakes[0]}</strong>. Оно вернётся на повторение в тот же день.
          </p>
        )}
        {mistakes.length > 1 && (
          <p>
            Ошибки в словах: <strong>{mistakes.join(', ')}</strong>. Они вернутся на повторение в тот же день.
          </p>
        )}
        <div className="form-actions">
          <Link to="/" className="btn btn--primary">
            На главную
          </Link>
          <Link to="/stats" className="btn">
            Статистика
          </Link>
        </div>
      </div>
    </div>
  );
}
