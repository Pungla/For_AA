import { studyApi } from '../api';
import type { Rating } from '../types';

/*
 * Ответы, данные без интернета. Хранятся в localStorage и отправляются на сервер,
 * когда соединение восстановится. Сервер применяет их по времени ответа.
 */

const KEY = 'repetitio.pendingReviews';

export interface PendingReview {
  cardId: number;
  rating: Rating;
  reviewedAt: string;
}

export function getPendingReviews(): PendingReview[] {
  try {
    return JSON.parse(localStorage.getItem(KEY) ?? '[]');
  } catch {
    return [];
  }
}

export function addPendingReview(review: PendingReview) {
  localStorage.setItem(KEY, JSON.stringify([...getPendingReviews(), review]));
}

export function clearPendingReviews() {
  localStorage.removeItem(KEY);
}

// событие для страниц, которые показывают прогресс: после синхронизации данные устарели
export const SYNCED_EVENT = 'repetitio:reviews-synced';

let syncing = false;

/** Возвращает, сколько ответов сервер принял. */
export async function syncPendingReviews(): Promise<number> {
  const pending = getPendingReviews();
  if (pending.length === 0 || syncing) return 0;
  syncing = true;
  try {
    const result = await studyApi.sync(pending);
    // пока шёл запрос, могли появиться новые ответы - их оставляем
    localStorage.setItem(KEY, JSON.stringify(getPendingReviews().slice(pending.length)));
    if (result.applied > 0) {
      window.dispatchEvent(new Event(SYNCED_EVENT));
    }
    return result.applied;
  } finally {
    syncing = false;
  }
}
