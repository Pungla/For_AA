import { studyApi } from '../api';
import { NetworkError } from '../api/client';
import type { Card, Rating, Settings } from '../types';
import { addPendingReview, syncPendingReviews } from './offline';

export type ReviewResult =
  | { status: 'saved'; card: Card }
  | { status: 'offline' };

/**
 * Отправляет оценку на сервер. Если сети нет, ответ сохраняется на устройстве
 * и уйдёт на сервер позже. Ошибки сервера (например, карточку удалили) пробрасываются.
 */
export async function submitReview(cardId: number, rating: Rating): Promise<ReviewResult> {
  const reviewedAt = new Date().toISOString();
  try {
    const card = await studyApi.review(cardId, rating);
    // связь есть - заодно отправляем то, что накопилось без сети
    syncPendingReviews().catch(() => undefined);
    return { status: 'saved', card };
  } catch (e) {
    if (e instanceof NetworkError) {
      addPendingReview({ cardId, rating, reviewedAt });
      return { status: 'offline' };
    }
    throw e;
  }
}

const DEFAULT_INTERVALS = { againMinutes: 10, hardDays: 1, goodDays: 3, easyDays: 7 };

/** Интервалы первого повторения из настроек, в минутах - для кнопок оценки. */
export function firstIntervals(settings: Settings | null): Record<Rating, number> {
  const s = settings ?? DEFAULT_INTERVALS;
  return {
    AGAIN: s.againMinutes,
    HARD: s.hardDays * 24 * 60,
    GOOD: s.goodDays * 24 * 60,
    EASY: s.easyDays * 24 * 60,
  };
}
