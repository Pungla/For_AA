import { useMemo, useState } from 'react';
import { Link, useSearchParams } from 'react-router';
import { cardsApi, decksApi } from '../api';
import { useAuth } from '../auth/AuthContext';
import CardEditor from '../components/CardEditor';
import DeckEditor from '../components/DeckEditor';
import Icon from '../components/Icon';
import { useApi } from '../hooks/useApi';
import { cardsCount, formatDue, STATUS_LABELS } from '../lib/format';
import type { Card, Deck } from '../types';
import './CardsPage.css';

type Filter = 'all' | 'due' | 'new' | 'learning' | 'learned';

const FILTERS: { value: Filter; label: string }[] = [
  { value: 'all', label: 'Все' },
  { value: 'due', label: 'Пора повторить' },
  { value: 'new', label: 'Новые' },
  { value: 'learning', label: 'Изучаются' },
  { value: 'learned', label: 'Выученные' },
];

function matchesFilter(card: Card, filter: Filter, now: number): boolean {
  switch (filter) {
    case 'due':
      return card.status !== 'NEW' && new Date(card.nextReviewAt).getTime() <= now;
    case 'new':
      return card.status === 'NEW';
    case 'learning':
      return card.status === 'LEARNING' || card.status === 'REVIEW';
    case 'learned':
      return card.status === 'LEARNED';
    default:
      return true;
  }
}

export default function CardsPage() {
  const { user } = useAuth();
  const [searchParams, setSearchParams] = useSearchParams();
  const tab = searchParams.get('tab') === 'decks' ? 'decks' : 'cards';
  const deckFilter = searchParams.get('deck') ?? 'all';

  const cards = useApi(() => cardsApi.list(), [user?.targetLanguage]);
  const decks = useApi(() => decksApi.list(), [user?.targetLanguage]);

  const [search, setSearch] = useState('');
  const [filter, setFilter] = useState<Filter>('all');
  const [editingCard, setEditingCard] = useState<Card | 'new' | null>(searchParams.get('new') ? 'new' : null);
  const [editingDeck, setEditingDeck] = useState<Deck | 'new' | null>(null);

  const deckList = decks.data ?? [];
  const deckTitles = useMemo(() => new Map(deckList.map((deck) => [deck.id, deck.title])), [deckList]);

  // сначала фильтр по набору и поиску, по нему же считаются цифры на кнопках статусов
  const deckCards = useMemo(() => {
    const query = search.trim().toLowerCase();
    return (cards.data ?? []).filter((card) => {
      if (deckFilter === 'none' && card.deckId !== null) return false;
      if (deckFilter !== 'all' && deckFilter !== 'none' && String(card.deckId) !== deckFilter) return false;
      return !query || card.word.toLowerCase().includes(query) || card.translation.toLowerCase().includes(query);
    });
  }, [cards.data, search, deckFilter]);

  const filterCounts = useMemo(() => {
    const now = Date.now();
    const counts = {} as Record<Filter, number>;
    for (const item of FILTERS) {
      counts[item.value] = deckCards.filter((card) => matchesFilter(card, item.value, now)).length;
    }
    return counts;
  }, [deckCards]);

  const visibleCards = useMemo(() => {
    const now = Date.now();
    return deckCards.filter((card) => matchesFilter(card, filter, now));
  }, [deckCards, filter]);

  const deckCardCount = useMemo(() => {
    const counts = new Map<number | null, number>();
    for (const card of cards.data ?? []) {
      counts.set(card.deckId, (counts.get(card.deckId) ?? 0) + 1);
    }
    return counts;
  }, [cards.data]);

  const totalCards = cards.data?.length ?? 0;
  const filtersActive = filter !== 'all' || deckFilter !== 'all' || search.trim() !== '';

  function resetFilters() {
    setFilter('all');
    setSearch('');
    updateParams({ deck: null });
  }

  function updateParams(changes: Record<string, string | null>) {
    const next = new URLSearchParams(searchParams);
    for (const [key, value] of Object.entries(changes)) {
      if (value === null) next.delete(key);
      else next.set(key, value);
    }
    setSearchParams(next, { replace: true });
  }

  function closeCardEditor() {
    setEditingCard(null);
    if (searchParams.has('new')) updateParams({ new: null });
  }

  function handleCardSaved(saved: Card, created: boolean) {
    cards.setData((list) => {
      const current = list ?? [];
      return created ? [saved, ...current] : current.map((card) => (card.id === saved.id ? saved : card));
    });
    decks.reload();
  }

  function handleCardDeleted(id: number) {
    cards.setData((list) => (list ?? []).filter((card) => card.id !== id));
    decks.reload();
  }

  const defaultDeckId = deckFilter !== 'all' && deckFilter !== 'none' ? Number(deckFilter) : null;

  return (
    <div>
      <div className="page-header">
        <h1>Мои карточки</h1>
        {tab === 'cards' ? (
          <button className="btn btn--primary" onClick={() => setEditingCard('new')}>
            <Icon name="plus" />
            Добавить
          </button>
        ) : (
          <button className="btn btn--primary" onClick={() => setEditingDeck('new')}>
            <Icon name="plus" />
            Новый набор
          </button>
        )}
      </div>

      <div className="tabs" role="tablist">
        <button role="tab" aria-selected={tab === 'cards'} onClick={() => updateParams({ tab: null })}>
          Карточки {cards.data ? `(${cards.data.length})` : ''}
        </button>
        <button role="tab" aria-selected={tab === 'decks'} onClick={() => updateParams({ tab: 'decks' })}>
          Наборы {decks.data ? `(${decks.data.length})` : ''}
        </button>
      </div>

      {tab === 'cards' ? (
        <>
          <div className="cards-toolbar">
            <label className="search">
              <Icon name="search" />
              <span className="visually-hidden">Поиск</span>
              <input
                className="input"
                type="search"
                placeholder="Поиск по слову или переводу"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
              />
            </label>
            <select
              className="select cards-toolbar__deck"
              value={deckFilter}
              onChange={(e) => {
                // при смене набора статус сбрасываем, иначе кажется, что карточки пропали
                setFilter('all');
                updateParams({ deck: e.target.value === 'all' ? null : e.target.value });
              }}
              aria-label="Набор"
            >
              <option value="all">Все наборы ({totalCards})</option>
              <option value="none">Без набора ({deckCardCount.get(null) ?? 0})</option>
              {deckList.map((deck) => (
                <option key={deck.id} value={deck.id}>
                  {deck.title} ({deckCardCount.get(deck.id) ?? 0})
                </option>
              ))}
            </select>
          </div>
          <div className="chips cards-filters">
            {FILTERS.map((item) => (
              <button
                key={item.value}
                className={filter === item.value ? 'chip chip--active' : 'chip'}
                onClick={() => setFilter(item.value)}
              >
                {item.label} <span className="chip__count">{filterCounts[item.value]}</span>
              </button>
            ))}
          </div>

          {filtersActive && totalCards > 0 && (
            <p className="cards-shown">
              Показано {visibleCards.length} из {totalCards}
              <button type="button" className="link-btn" onClick={resetFilters}>
                Показать все
              </button>
            </p>
          )}

          {cards.loading && !cards.data && <div className="loader" />}
          {cards.error && !cards.data && <div className="error-box">{cards.error}</div>}

          {cards.data && cards.data.length === 0 && (
            <div className="empty">
              <h2>Карточек пока нет</h2>
              <p>Добавьте первое слово вручную или возьмите готовую подборку.</p>
              <Link to="/library" className="btn">
                <Icon name="book" />
                Открыть словари
              </Link>
            </div>
          )}

          {cards.data && cards.data.length > 0 && visibleCards.length === 0 && (
            <div className="empty">
              <p>По выбранным условиям карточек нет.</p>
              <button className="btn btn--sm" onClick={resetFilters}>
                Сбросить фильтры
              </button>
            </div>
          )}

          <ul className="card-list">
            {visibleCards.map((card) => (
              <li key={card.id}>
                <button className="card-row" onClick={() => setEditingCard(card)}>
                  <span className="card-row__text">
                    <span className="card-row__word">
                      {card.word}
                      {card.transcription && <span className="transcription">{card.transcription}</span>}
                    </span>
                    <span className="card-row__translation">{card.translation}</span>
                  </span>
                  <span className="card-row__meta">
                    <span className={`badge badge--${card.status.toLowerCase()}`}>{STATUS_LABELS[card.status]}</span>
                    {card.status !== 'NEW' && <span>{formatDue(card.nextReviewAt)}</span>}
                    {deckFilter === 'all' && card.deckId !== null && (
                      <span className="card-row__deck">{deckTitles.get(card.deckId)}</span>
                    )}
                  </span>
                </button>
              </li>
            ))}
          </ul>
        </>
      ) : (
        <DeckList decks={decks.data} loading={decks.loading} onEdit={setEditingDeck} onShowCards={(id) => updateParams({ tab: null, deck: String(id) })} />
      )}

      {editingCard && (
        <CardEditor
          card={editingCard === 'new' ? null : editingCard}
          decks={deckList}
          defaultDeckId={defaultDeckId}
          onClose={closeCardEditor}
          onSaved={handleCardSaved}
          onDeleted={handleCardDeleted}
        />
      )}

      {editingDeck && (
        <DeckEditor
          deck={editingDeck === 'new' ? null : editingDeck}
          onClose={() => setEditingDeck(null)}
          onChanged={() => {
            decks.reload();
            cards.reload();
          }}
        />
      )}
    </div>
  );
}

interface DeckListProps {
  decks: Deck[] | null;
  loading: boolean;
  onEdit: (deck: Deck) => void;
  onShowCards: (deckId: number) => void;
}

function DeckList({ decks, loading, onEdit, onShowCards }: DeckListProps) {
  if (loading && !decks) return <div className="loader" />;

  return (
    <>
      {decks && decks.length === 0 && (
        <div className="empty">
          <h2>Наборов пока нет</h2>
          <p>Наборы помогают объединять слова по темам: «Путешествия», «Работа», «Экзамен»...</p>
        </div>
      )}
      <div className="deck-list">
        {decks?.map((deck) => (
          <article key={deck.id} className="deck">
            <div className="deck__info">
              <h3>{deck.title}</h3>
              {deck.description && <p className="muted small">{deck.description}</p>}
              <p className="small">
                {cardsCount(deck.cardCount)}
                {deck.dueCount > 0 && <span className="deck__due"> · к повторению: {deck.dueCount}</span>}
              </p>
            </div>
            <div className="deck__actions">
              {deck.cardCount > 0 && (
                <Link to={`/study?deck=${deck.id}`} className="btn btn--primary btn--sm">
                  Учить
                </Link>
              )}
              <button className="btn btn--sm" onClick={() => onShowCards(deck.id)}>
                Карточки
              </button>
              <button className="icon-btn" onClick={() => onEdit(deck)} aria-label="Изменить набор">
                <Icon name="edit" />
              </button>
            </div>
          </article>
        ))}
        <Link to="/library" className="deck deck--add">
          <Icon name="book" />
          Добавить набор из готовых словарей
        </Link>
      </div>
    </>
  );
}
