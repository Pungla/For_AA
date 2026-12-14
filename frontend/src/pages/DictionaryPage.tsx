import { useState } from 'react';
import { Link, useParams } from 'react-router';
import { dictionaryApi } from '../api';
import { errorMessage } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import Icon from '../components/Icon';
import { useToast } from '../components/Toast';
import { useApi } from '../hooks/useApi';
import { importMessage } from '../lib/format';
import { canSpeak, speak } from '../lib/speech';
import './LibraryPage.css';

export default function DictionaryPage() {
  const { id } = useParams();
  const { user } = useAuth();
  const { showToast } = useToast();
  const { data: dictionary, setData, loading, error } = useApi(() => dictionaryApi.get(Number(id)), [id]);
  const [adding, setAdding] = useState(false);

  async function add() {
    if (!dictionary) return;
    setAdding(true);
    try {
      showToast(importMessage(await dictionaryApi.add(dictionary.id)));
      setData({ ...dictionary, added: true });
    } catch (e) {
      showToast(errorMessage(e), { error: true });
    } finally {
      setAdding(false);
    }
  }

  return (
    <div>
      <Link to="/library" className="back-link">
        <Icon name="back" size={18} />
        Все словари
      </Link>

      {loading && !dictionary && <div className="loader" />}
      {error && !dictionary && <div className="error-box">{error}</div>}

      {dictionary && (
        <>
          <div className="page-header">
            <div>
              <h1>{dictionary.title}</h1>
              <p className="muted" style={{ margin: 0 }}>
                {dictionary.level && `Уровень ${dictionary.level}. `}
                {dictionary.description}
              </p>
            </div>
            {dictionary.added ? (
              <div className="dictionary-added">
                <span className="badge badge--learned">
                  <Icon name="check" size={14} />
                  Уже добавлен
                </span>
                <button className="btn btn--sm" onClick={add} disabled={adding}>
                  Проверить новые слова
                </button>
              </div>
            ) : (
              <button className="btn btn--primary" onClick={add} disabled={adding}>
                <Icon name="plus" />
                Добавить к себе
              </button>
            )}
          </div>

          {dictionary.added && (
            <p className="muted small">
              Слова этого словаря лежат в наборе «{dictionary.title}» в разделе{' '}
              <Link to="/cards?tab=decks">Мои карточки</Link>.
            </p>
          )}

          <ul className="word-list">
            {dictionary.words.map((word) => (
              <li key={word.id}>
                <div className="word-list__text">
                  <div className="word-list__word">
                    {word.word}
                    {word.transcription && <span className="transcription">{word.transcription}</span>}
                  </div>
                  <div className="word-list__translation">{word.translation}</div>
                  {word.example && <div className="word-list__example">{word.example}</div>}
                </div>
                {canSpeak() && user && (
                  <button
                    className="icon-btn"
                    aria-label={`Произнести ${word.word}`}
                    onClick={() => speak(word.word, user.targetLanguage)}
                  >
                    <Icon name="sound" />
                  </button>
                )}
              </li>
            ))}
          </ul>
        </>
      )}
    </div>
  );
}
