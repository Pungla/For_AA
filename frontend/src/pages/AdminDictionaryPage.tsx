import { useState, type FormEvent } from 'react';
import { Link, useParams } from 'react-router';
import { adminApi } from '../api';
import { ApiError, errorMessage } from '../api/client';
import Field from '../components/Field';
import Icon from '../components/Icon';
import Modal from '../components/Modal';
import { useToast } from '../components/Toast';
import { useApi } from '../hooks/useApi';
import { languageName } from '../lib/languages';
import type { DictionaryWord, DictionaryWordInput } from '../types';
import './AdminPage.css';

export default function AdminDictionaryPage() {
  const { id } = useParams();
  const setId = Number(id);
  const { showToast } = useToast();
  const { data, loading, error, reload } = useApi(() => adminApi.dictionary(setId), [setId]);
  const [editing, setEditing] = useState<DictionaryWord | 'new' | null>(null);

  async function remove(word: DictionaryWord) {
    if (!window.confirm(`Удалить слово «${word.word}» из словаря?`)) return;
    try {
      await adminApi.deleteWord(word.id);
      reload();
    } catch (e) {
      showToast(errorMessage(e), { error: true });
    }
  }

  return (
    <div className="admin">
      <Link to="/admin?tab=dictionaries" className="back-link">
        <Icon name="back" size={18} />
        Все словари
      </Link>

      {loading && !data && <div className="loader" />}
      {error && !data && <div className="error-box">{error}</div>}

      {data && (
        <>
          <div className="page-header">
            <div>
              <h1>{data.title}</h1>
              <p className="muted" style={{ margin: 0 }}>
                {languageName(data.language)}
                {data.level && `, уровень ${data.level}`}. Слов: {data.words.length}
              </p>
            </div>
            <button className="btn btn--primary" onClick={() => setEditing('new')}>
              <Icon name="plus" />
              Добавить слово
            </button>
          </div>

          <div className="table-wrap">
            <table className="table">
              <thead>
                <tr>
                  <th>Слово</th>
                  <th>Транскрипция</th>
                  <th>Перевод</th>
                  <th>Пример</th>
                  <th aria-label="Действия" />
                </tr>
              </thead>
              <tbody>
                {data.words.map((word) => (
                  <tr key={word.id}>
                    <td className="serif">
                      <b>{word.word}</b>
                    </td>
                    <td className="muted">{word.transcription ?? '—'}</td>
                    <td>{word.translation}</td>
                    <td className="muted small">{word.example ?? '—'}</td>
                    <td className="table__actions">
                      <button className="icon-btn" aria-label="Изменить" onClick={() => setEditing(word)}>
                        <Icon name="edit" />
                      </button>
                      <button className="icon-btn" aria-label="Удалить" onClick={() => remove(word)}>
                        <Icon name="trash" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </>
      )}

      {editing && (
        <WordForm
          setId={setId}
          word={editing === 'new' ? null : editing}
          onClose={() => setEditing(null)}
          onSaved={() => {
            setEditing(null);
            reload();
          }}
        />
      )}
    </div>
  );
}

interface WordFormProps {
  setId: number;
  word: DictionaryWord | null;
  onClose: () => void;
  onSaved: () => void;
}

function WordForm({ setId, word, onClose, onSaved }: WordFormProps) {
  const { showToast } = useToast();
  const [form, setForm] = useState<DictionaryWordInput>({
    word: word?.word ?? '',
    translation: word?.translation ?? '',
    transcription: word?.transcription ?? '',
    example: word?.example ?? '',
  });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [saving, setSaving] = useState(false);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    setErrors({});
    try {
      if (word) {
        await adminApi.updateWord(word.id, form);
      } else {
        await adminApi.addWord(setId, form);
      }
      onSaved();
    } catch (e) {
      if (e instanceof ApiError && Object.keys(e.errors).length > 0) setErrors(e.errors);
      else showToast(errorMessage(e), { error: true });
    } finally {
      setSaving(false);
    }
  }

  return (
    <Modal title={word ? 'Слово' : 'Новое слово'} onClose={onClose}>
      <form onSubmit={handleSubmit} noValidate>
        <Field label="Слово или выражение" error={errors.word}>
          <input className="input" value={form.word} onChange={(e) => setForm({ ...form, word: e.target.value })} autoFocus />
        </Field>
        <Field label="Транскрипция" hint="Необязательно" error={errors.transcription}>
          <input className="input" value={form.transcription} onChange={(e) => setForm({ ...form, transcription: e.target.value })} />
        </Field>
        <Field label="Перевод" error={errors.translation}>
          <input className="input" value={form.translation} onChange={(e) => setForm({ ...form, translation: e.target.value })} />
        </Field>
        <Field label="Пример" hint="Необязательно" error={errors.example}>
          <textarea className="textarea" rows={2} value={form.example} onChange={(e) => setForm({ ...form, example: e.target.value })} />
        </Field>
        <div className="form-actions">
          <button className="btn btn--primary" disabled={saving}>
            Сохранить
          </button>
        </div>
      </form>
    </Modal>
  );
}
