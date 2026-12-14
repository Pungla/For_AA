import { useState } from 'react';
import { Link } from 'react-router';
import { dictionaryApi } from '../api';
import { errorMessage } from '../api/client';
import { useAuth } from '../auth/AuthContext';
import { useToast } from '../components/Toast';
import { useApi } from '../hooks/useApi';
import { importMessage, plural } from '../lib/format';
import { languageName } from '../lib/languages';
import type { DictionarySet } from '../types';
import './LibraryPage.css';

export default function LibraryPage() {
  const { user } = useAuth();
  const { showToast } = useToast();
  const { data: sets, setData, loading, error } = useApi(() => dictionaryApi.list(), [user?.targetLanguage]);
  const [adding, setAdding] = useState<number | null>(null);

  async function add(set: DictionarySet) {
    setAdding(set.id);
    try {
      const result = await dictionaryApi.add(set.id);
      setData((list) => (list ?? []).map((item) => (item.id === set.id ? { ...item, added: true } : item)));
      showToast(importMessage(result));
    } catch (e) {
      showToast(errorMessage(e), { error: true });
    } finally {
      setAdding(null);
    }
  }

  return (
    <div>
      <div className="page-header">
        <div>
          <h1>Словари</h1>
          <p className="muted" style={{ margin: 0 }}>
            Готовые тематические подборки: {user && languageName(user.targetLanguage).toLowerCase()} язык. Слова
            добавляются в отдельный набор, дальше с ними можно делать что угодно.
          </p>
        </div>
      </div>

      {loading && !sets && <div className="loader" />}
      {error && !sets && <div className="error-box">{error}</div>}

      {sets && sets.length === 0 && (
        <div className="empty">
          <h2>Для этого языка словарей пока нет</h2>
          <p>Добавляйте слова вручную в разделе «Карточки».</p>
        </div>
      )}

      <div className="library">
        {sets?.map((set) => (
          <article key={set.id} className="dictionary">
            <div className="dictionary__head">
              <h2>{set.title}</h2>
              {set.level && <span className="badge">{set.level}</span>}
            </div>
            {set.description && <p className="muted">{set.description}</p>}
            <p className="small dictionary__count">
              {set.wordCount} {plural(set.wordCount, 'слово', 'слова', 'слов')}
            </p>
            <div className="form-actions">
              <button
                className={set.added ? 'btn btn--sm' : 'btn btn--primary btn--sm'}
                disabled={adding === set.id}
                onClick={() => add(set)}
              >
                {set.added ? 'Уже добавлен' : 'Добавить к себе'}
              </button>
              <Link to={`/library/${set.id}`} className="btn btn--sm btn--ghost">
                Посмотреть слова
              </Link>
            </div>
          </article>
        ))}
      </div>
    </div>
  );
}
