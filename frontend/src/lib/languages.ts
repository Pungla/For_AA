export interface LanguageInfo {
  code: string;
  name: string;
  // код для синтеза речи в браузере
  speech: string;
  // "по-английски" - для заданий вида «Напишите по-английски»
  adverb: string;
}

export const LANGUAGES: LanguageInfo[] = [
  { code: 'en', name: 'Английский', speech: 'en-GB', adverb: 'по-английски' },
  { code: 'de', name: 'Немецкий', speech: 'de-DE', adverb: 'по-немецки' },
  { code: 'fr', name: 'Французский', speech: 'fr-FR', adverb: 'по-французски' },
  { code: 'es', name: 'Испанский', speech: 'es-ES', adverb: 'по-испански' },
  { code: 'it', name: 'Итальянский', speech: 'it-IT', adverb: 'по-итальянски' },
  { code: 'ru', name: 'Русский', speech: 'ru-RU', adverb: 'по-русски' },
];

export function findLanguage(code: string): LanguageInfo | undefined {
  return LANGUAGES.find((language) => language.code === code);
}

export function languageName(code: string): string {
  return findLanguage(code)?.name ?? code;
}
