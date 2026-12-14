export type Rating = 'AGAIN' | 'HARD' | 'GOOD' | 'EASY';
export type CardStatus = 'NEW' | 'LEARNING' | 'REVIEW' | 'LEARNED';
export type CardDirection = 'FOREIGN_FIRST' | 'NATIVE_FIRST' | 'MIXED';

export interface User {
  id: number;
  email: string;
  name: string | null;
  nativeLanguage: string;
  targetLanguage: string;
  role: 'USER' | 'ADMIN';
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  user: User;
}

export interface RegisterData {
  email: string;
  password: string;
  name?: string;
  nativeLanguage: string;
  targetLanguage: string;
  timezone: string;
}

export interface Card {
  id: number;
  word: string;
  translation: string;
  transcription: string | null;
  example: string | null;
  deckId: number | null;
  status: CardStatus;
  createdAt: string;
  nextReviewAt: string;
  lastReviewAt: string | null;
  intervalMinutes: number;
  repetitionCount: number;
  easeFactor: number;
  lapses: number;
}

export interface CardInput {
  word: string;
  translation: string;
  transcription: string;
  example: string;
  deckId: number | null;
}

export interface ReviewHistoryItem {
  rating: Rating;
  reviewedAt: string;
  nextReviewAt: string;
  intervalMinutes: number;
}

export interface Deck {
  id: number;
  title: string;
  description: string | null;
  language: string;
  sourceSetId: number | null;
  cardCount: number;
  dueCount: number;
  createdAt: string;
}

export interface StudyCard {
  id: number;
  word: string;
  translation: string;
  transcription: string | null;
  example: string | null;
  deckId: number | null;
  status: CardStatus;
  repetitionCount: number;
  nextReviewAt: string;
  intervals: Record<Rating, number>;
}

export interface StudyQueue {
  dueCount: number;
  newCount: number;
  cards: StudyCard[];
}

export interface DayActivity {
  date: string;
  reviews: number;
  correct: number;
}

export interface Summary {
  dueNow: number;
  dueToday: number;
  newAvailable: number;
  reviewedToday: number;
  streak: number;
  nextReviewAt: string | null;
  totalCards: number;
  week: DayActivity[];
}

export interface Stats {
  totalCards: number;
  newCards: number;
  learningCards: number;
  reviewCards: number;
  learnedCards: number;
  dueNow: number;
  totalReviews: number;
  successfulReviews: number;
  currentStreak: number;
  bestStreak: number;
  studyDays: number;
  activity: DayActivity[];
  forecast: { date: string; cards: number }[];
}

export interface Settings {
  notificationsEnabled: boolean;
  notificationTime: string;
  timezone: string;
  intervalReminders: boolean;
  quietFrom: string;
  quietTo: string;
  newCardsPerDay: number;
  cardDirection: CardDirection;
  autoSpeak: boolean;
  againMinutes: number;
  hardDays: number;
  goodDays: number;
  easyDays: number;
}

export interface DictionarySet {
  id: number;
  title: string;
  description: string | null;
  level: string | null;
  wordCount: number;
  added: boolean;
}

export interface DictionaryWord {
  id: number;
  word: string;
  translation: string;
  transcription: string | null;
  example: string | null;
}

export interface DictionaryDetails {
  id: number;
  language: string;
  title: string;
  description: string | null;
  level: string | null;
  added: boolean;
  words: DictionaryWord[];
}

export interface ImportResult {
  deck: Deck;
  added: number;
  moved: number;
  skipped: number;
}

export type NotificationType = 'DAILY' | 'INTERVAL' | 'MISSED' | 'TEST';

export interface SentNotification {
  type: NotificationType;
  title: string;
  body: string;
  sentAt: string;
  delivered: number;
}

export interface PushStatus {
  devices: number;
  recent: SentNotification[];
}

export interface AdminOverview {
  users: number;
  activeUsersWeek: number;
  cards: number;
  reviewsToday: number;
  reviewsWeek: number;
  activeSubscriptions: number;
  notificationsWeek: number;
  notificationsDeliveredWeek: number;
  dictionarySets: number;
  dictionaryWords: number;
}

export interface AdminUser {
  id: number;
  email: string;
  name: string | null;
  targetLanguage: string;
  role: 'USER' | 'ADMIN';
  createdAt: string;
  cards: number;
  devices: number;
  lastActivity: string | null;
}

export interface AdminDictionarySet {
  id: number;
  language: string;
  nativeLanguage: string;
  title: string;
  description: string | null;
  level: string | null;
  wordCount: number;
}

export interface DictionarySetInput {
  language: string;
  nativeLanguage: string;
  title: string;
  description: string;
  level: string;
}

export interface DictionaryWordInput {
  word: string;
  translation: string;
  transcription: string;
  example: string;
}
