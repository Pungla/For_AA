import { findLanguage } from './languages';

export function canSpeak(): boolean {
  return 'speechSynthesis' in window;
}

/** Произносит слово встроенным синтезатором речи браузера. */
export function speak(text: string, languageCode: string) {
  if (!canSpeak()) return;
  const lang = findLanguage(languageCode)?.speech ?? languageCode;
  const utterance = new SpeechSynthesisUtterance(text);
  utterance.lang = lang;
  utterance.rate = 0.9;
  const voice = window.speechSynthesis
    .getVoices()
    .find((v) => v.lang.replace('_', '-').toLowerCase().startsWith(lang.slice(0, 2)));
  if (voice) {
    utterance.voice = voice;
  }
  window.speechSynthesis.cancel();
  window.speechSynthesis.speak(utterance);
}
