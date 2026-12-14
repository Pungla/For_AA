import type { CardStatus, ImportResult, Rating } from '../types';

export function plural(n: number, one: string, few: string, many: string): string {
  const n100 = Math.abs(n) % 100;
  const n10 = n100 % 10;
  if (n100 >= 11 && n100 <= 14) return many;
  if (n10 === 1) return one;
  if (n10 >= 2 && n10 <= 4) return few;
  return many;
}

export function cardsCount(n: number): string {
  return `${n} ${plural(n, 'карточка', 'карточки', 'карточек')}`;
}

function trimNumber(value: number): string {
  return value.toFixed(1).replace(/\.0$/, '').replace('.', ',');
}

/** Короткая запись интервала для кнопок оценки: 10 мин, 3 дн., 1,5 мес. */
export function formatInterval(minutes: number): string {
  if (minutes < 60) return `${minutes} мин`;
  if (minutes < 24 * 60) return `${Math.round(minutes / 60)} ч`;
  const days = Math.round(minutes / (24 * 60));
  if (days < 30) return `${days} дн.`;
  if (days < 365) return `${trimNumber(days / 30)} мес.`;
  return `${trimNumber(days / 365)} г.`;
}

/** Когда карточку нужно повторить: "через 3 дня", "завтра", "пора повторить". */
export function formatDue(iso: string, now: Date = new Date()): string {
  const diff = new Date(iso).getTime() - now.getTime();
  if (diff <= 0) return 'пора повторить';
  const minutes = Math.ceil(diff / 60000);
  if (minutes < 60) return `через ${minutes} ${plural(minutes, 'минуту', 'минуты', 'минут')}`;
  const hours = Math.round(minutes / 60);
  if (hours < 24) return `через ${hours} ${plural(hours, 'час', 'часа', 'часов')}`;
  const days = Math.round(hours / 24);
  if (days === 1) return 'завтра';
  return `через ${days} ${plural(days, 'день', 'дня', 'дней')}`;
}

const dateFormat = new Intl.DateTimeFormat('ru-RU', { day: 'numeric', month: 'long' });
const dateTimeFormat = new Intl.DateTimeFormat('ru-RU', {
  day: 'numeric',
  month: 'short',
  hour: '2-digit',
  minute: '2-digit',
});

export function formatDate(iso: string): string {
  return dateFormat.format(new Date(iso));
}

export function formatDateTime(iso: string): string {
  return dateTimeFormat.format(new Date(iso));
}

export function greeting(date: Date = new Date()): string {
  const hour = date.getHours();
  if (hour < 5) return 'Доброй ночи';
  if (hour < 12) return 'Доброе утро';
  if (hour < 18) return 'Добрый день';
  return 'Добрый вечер';
}

export const STATUS_LABELS: Record<CardStatus, string> = {
  NEW: 'Новая',
  LEARNING: 'Изучается',
  REVIEW: 'На повторении',
  LEARNED: 'Выучена',
};

export function importMessage(result: ImportResult): string {
  if (result.added === 0 && result.moved === 0) {
    return 'Все слова из этого словаря уже есть в ваших карточках';
  }
  const parts = [];
  if (result.added > 0) parts.push(`добавлено карточек: ${result.added}`);
  if (result.moved > 0) parts.push(`перенесено из «Без набора»: ${result.moved}`);
  const text = parts.join(', ');
  return `${text[0].toUpperCase()}${text.slice(1)}. Набор «${result.deck.title}»`;
}

export const RATING_LABELS: Record<Rating, string> = {
  AGAIN: 'Не помню',
  HARD: 'Сложно',
  GOOD: 'Хорошо',
  EASY: 'Легко',
};
