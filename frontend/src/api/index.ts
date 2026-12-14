import { http } from './client';
import type {
  AdminDictionarySet,
  AdminOverview,
  AdminUser,
  AuthResponse,
  Card,
  CardInput,
  Deck,
  DictionaryDetails,
  DictionarySet,
  DictionarySetInput,
  DictionaryWord,
  DictionaryWordInput,
  ImportResult,
  PushStatus,
  Rating,
  RegisterData,
  ReviewHistoryItem,
  Settings,
  Stats,
  StudyQueue,
  Summary,
  User,
} from '../types';

export const authApi = {
  login: (email: string, password: string) => http.post<AuthResponse>('/auth/login', { email, password }),
  register: (data: RegisterData) => http.post<AuthResponse>('/auth/register', data),
};

export const profileApi = {
  get: () => http.get<User>('/me'),
  update: (data: { name: string | null; nativeLanguage: string; targetLanguage: string }) =>
    http.put<User>('/me', data),
};

export const settingsApi = {
  get: () => http.get<Settings>('/settings'),
  update: (settings: Settings) => http.put<Settings>('/settings', settings),
};

export const cardsApi = {
  list: () => http.get<Card[]>('/cards'),
  create: (data: CardInput) => http.post<Card>('/cards', data),
  update: (id: number, data: CardInput) => http.put<Card>(`/cards/${id}`, data),
  remove: (id: number) => http.delete(`/cards/${id}`),
  resetProgress: (id: number) => http.post<Card>(`/cards/${id}/reset`),
  history: (id: number) => http.get<ReviewHistoryItem[]>(`/cards/${id}/history`),
};

export const decksApi = {
  list: () => http.get<Deck[]>('/decks'),
  create: (data: { title: string; description: string }) => http.post<Deck>('/decks', data),
  update: (id: number, data: { title: string; description: string }) => http.put<Deck>(`/decks/${id}`, data),
  remove: (id: number, withCards: boolean) => http.delete(`/decks/${id}?withCards=${withCards}`),
};

export const studyApi = {
  queue: (deckId?: number) => http.get<StudyQueue>(deckId ? `/study/queue?deckId=${deckId}` : '/study/queue'),
  summary: () => http.get<Summary>('/study/summary'),
  review: (cardId: number, rating: Rating) => http.post<Card>('/study/review', { cardId, rating }),
  sync: (reviews: { cardId: number; rating: Rating; reviewedAt: string }[]) =>
    http.post<{ applied: number; skipped: number }>('/study/sync', { reviews }),
};

export const statsApi = {
  get: () => http.get<Stats>('/stats'),
};

export const dictionaryApi = {
  list: () => http.get<DictionarySet[]>('/dictionaries'),
  get: (id: number) => http.get<DictionaryDetails>(`/dictionaries/${id}`),
  add: (id: number) => http.post<ImportResult>(`/dictionaries/${id}/import`),
};

export const pushApi = {
  publicKey: () => http.get<{ publicKey: string }>('/push/key'),
  subscribe: (subscription: PushSubscriptionJSON) => http.post<void>('/push/subscribe', subscription),
  unsubscribe: (endpoint: string) => http.post<void>('/push/unsubscribe', { endpoint }),
  test: () => http.post<{ delivered: number }>('/push/test'),
  status: () => http.get<PushStatus>('/push/status'),
};

export const adminApi = {
  overview: () => http.get<AdminOverview>('/admin/overview'),
  users: () => http.get<AdminUser[]>('/admin/users'),
  dictionaries: () => http.get<AdminDictionarySet[]>('/admin/dictionaries'),
  dictionary: (id: number) => http.get<DictionaryDetails>(`/admin/dictionaries/${id}`),
  createDictionary: (data: DictionarySetInput) => http.post<AdminDictionarySet>('/admin/dictionaries', data),
  updateDictionary: (id: number, data: DictionarySetInput) =>
    http.put<AdminDictionarySet>(`/admin/dictionaries/${id}`, data),
  deleteDictionary: (id: number) => http.delete(`/admin/dictionaries/${id}`),
  addWord: (setId: number, data: DictionaryWordInput) =>
    http.post<DictionaryWord>(`/admin/dictionaries/${setId}/words`, data),
  updateWord: (id: number, data: DictionaryWordInput) => http.put<DictionaryWord>(`/admin/words/${id}`, data),
  deleteWord: (id: number) => http.delete(`/admin/words/${id}`),
};
