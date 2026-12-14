import { useRef, useState, type FormEvent } from 'react';
import { cardsApi } from '../api';
import { ApiError, errorMessage } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { useApi } from '../hooks/useApi';
import { formatDateTime, formatDue, formatInterval, RATING_LABELS, STATUS_LABELS } from '../lib/format';
import type { Card, CardInput, Deck } from '../types';
import Field from './Field';
import Modal from './Modal';
import { useToast } from './Toast';

interface CardEditorProps {
  card: Card | null;
  decks: Deck[];
  defaultDeckId?: number | null;
  onClose: () => void;
  onSaved: (card: Card, created: boolean) => void;
  onDeleted: (id: number) => void;
}

export default function CardEditor({ card, decks, defaultDeckId = null, onClose, onSaved, onDeleted }: CardEditorProps) {
  const { user } = useAuth();
  const { showToast } = useToast();
  const wordInput = useRef<HTMLInputElement>(null);
  const [form, setForm] = useState<CardInput>({
    word: card?.word ?? '',
    translation: card?.translation ?? '',
    transcription: card?.transcription ?? '',
    example: card?.example ?? '',
    deckId: card ? card.deckId : defaultDeckId,
  });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);

  function change<K extends keyof CardInput>(key: K, value: CardInput[K]) {
    setForm((current) => ({ ...current, [key]: value }));
  }

  async function save(addMore: boolean) {
    setSaving(true);
    setError(null);
    setErrors({});
    try {
      const saved = card ? await cardsApi.update(card.id, form) : await cardsApi.create(form);
      onSaved(saved, !card);
      if (addMore) {
        // удобно добавлять слова подряд: форма очищается, набор остаётся
        setForm({ word: '', translation: '', transcription: '', example: '', deckId: form.deckId });
        showToast(`Карточка «${saved.word}» добавлена`);
        wordInput.current?.focus();
      } else {
        onClose();
      }
    } catch (e) {
      setError(errorMessage(e));
      if (e instanceof ApiError) setErrors(e.errors);
    } finally {
      setSaving(false);
    }
  }

  function handleSubmit(event: FormEvent) {
    event.preventDefault();
    save(false);
  }

  async function remove() {
    if (!card) return;
    try {
      await cardsApi.remove(card.id);
      onDeleted(card.id);
      onClose();
    } catch (e) {
      showToast(errorMessage(e), { error: true });
    }
  }

  async function resetProgress() {
    if (!card) return;
    try {
      const updated = await cardsApi.resetProgress(card.id);
      onSaved(updated, false);
      showToast('Прогресс сброшен, карточка снова новая');
      onClose();
    } catch (e) {
      showToast(errorMessage(e), { error: true });
    }
  }

  return (
    <Modal title={card ? 'Карточка' : 'Новая карточка'} onClose={onClose}>
      <form onSubmit={handleSubmit} noValidate>
        <Field label="Слово или выражение" error={errors.word}>
          <input
            ref={wordInput}
            className="input"
            value={form.word}
            onChange={(e) => change('word', e.target.value)}
            autoFocus={!card}
            autoCapitalize="none"
            lang={user?.targetLanguage}
          />
        </Field>
        <Field label="Транскрипция" hint="Необязательно, например /ˈlʌɡɪdʒ/" error={errors.transcription}>
          <input
            className="input"
            value={form.transcription}
            onChange={(e) => change('transcription', e.target.value)}
            autoCapitalize="none"
          />
        </Field>
        <Field label="Перевод" error={errors.translation}>
          <input className="input" value={form.translation} onChange={(e) => change('translation', e.target.value)} />
        </Field>
        <Field label="Пример использования" hint="Необязательно" error={errors.example}>
          <textarea
            className="textarea"
            rows={2}
            value={form.example}
            onChange={(e) => change('example', e.target.value)}
          />
        </Field>
        <Field label="Набор">
          <select
            className="select"
            value={form.deckId ?? ''}
            onChange={(e) => change('deckId', e.target.value ? Number(e.target.value) : null)}
          >
            <option value="">Без набора</option>
            {decks.map((deck) => (
              <option key={deck.id} value={deck.id}>
                {deck.title}
              </option>
            ))}
          </select>
        </Field>

        {error && <p className="form-error">{error}</p>}

        <div className="form-actions">
          <button type="submit" className="btn btn--primary" disabled={saving}>
            Сохранить
          </button>
          {!card && (
            <button type="button" className="btn" disabled={saving} onClick={() => save(true)}>
              Сохранить и добавить ещё
            </button>
          )}
        </div>
      </form>

      {card && <CardProgress card={card} />}

      {card && (
        <div className="editor-danger">
          {confirmDelete ? (
            <>
              <span>Удалить карточку вместе с историей повторений?</span>
              <div className="form-actions">
                <button type="button" className="btn btn--danger btn--sm" onClick={remove}>
                  Да, удалить
                </button>
                <button type="button" className="btn btn--sm" onClick={() => setConfirmDelete(false)}>
                  Отмена
                </button>
              </div>
            </>
          ) : (
            <div className="form-actions">
              {card.status !== 'NEW' && (
                <button type="button" className="btn btn--sm" onClick={resetProgress}>
                  Сбросить прогресс
                </button>
              )}
              <button type="button" className="btn btn--danger btn--sm" onClick={() => setConfirmDelete(true)}>
                Удалить
              </button>
            </div>
          )}
        </div>
      )}
    </Modal>
  );
}

function CardProgress({ card }: { card: Card }) {
  const { data: history } = useApi(() => cardsApi.history(card.id), [card.id]);

  return (
    <div className="card-progress">
      <h3>Прогресс</h3>
      <dl className="card-progress__grid">
        <div>
          <dt>Статус</dt>
          <dd>{STATUS_LABELS[card.status]}</dd>
        </div>
        <div>
          <dt>Повторение</dt>
          <dd>{card.status === 'NEW' ? 'ещё не изучалась' : formatDue(card.nextReviewAt)}</dd>
        </div>
        <div>
          <dt>Интервал</dt>
          <dd>{card.intervalMinutes > 0 ? formatInterval(card.intervalMinutes) : '—'}</dd>
        </div>
        <div>
          <dt>Коэффициент лёгкости</dt>
          <dd>{card.easeFactor.toFixed(2).replace('.', ',')}</dd>
        </div>
      </dl>
      {history && history.length > 0 && (
        <ol className="card-history">
          {history.map((item) => (
            <li key={item.reviewedAt}>
              <span>{formatDateTime(item.reviewedAt)}</span>
              <span className={`card-history__rating card-history__rating--${item.rating.toLowerCase()}`}>
                {RATING_LABELS[item.rating]}
              </span>
              <span className="muted">+{formatInterval(item.intervalMinutes)}</span>
            </li>
          ))}
        </ol>
      )}
    </div>
  );
}
