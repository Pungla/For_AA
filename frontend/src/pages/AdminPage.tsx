import { useState, type FormEvent } from 'react';
import { Link, useSearchParams } from 'react-router';
import { adminApi } from '../api';
import { ApiError, errorMessage } from '../api/client';
import Field from '../components/Field';
import Icon from '../components/Icon';
import Modal from '../components/Modal';
import { useToast } from '../components/Toast';
import { useApi } from '../hooks/useApi';
import { formatDate } from '../lib/format';
import { LANGUAGES, languageName } from '../lib/languages';
import type { AdminDictionarySet, DictionarySetInput } from '../types';
import './AdminPage.css';

type Tab = 'overview' | 'dictionaries' | 'users';

const TABS: { value: Tab; label: string }[] = [
  { value: 'overview', label: 'Обзор' },
  { value: 'dictionaries', label: 'Словари' },
  { value: 'users', label: 'Пользователи' },
];

export default function AdminPage() {
  const [searchParams, setSearchParams] = useSearchParams();
  const tab = (searchParams.get('tab') as Tab | null) ?? 'overview';

  return (
    <div className="admin">
      <div className="page-header">
        <div>
          <h1>Администрирование</h1>
          <p className="muted" style={{ margin: 0 }}>
            Встроенные словари и сведения о работе приложения
          </p>
        </div>
      </div>

      <div className="tabs" role="tablist">
        {TABS.map((item) => (
          <button
            key={item.value}
            role="tab"
            aria-selected={tab === item.value}
            onClick={() => setSearchParams(item.value === 'overview' ? {} : { tab: item.value }, { replace: true })}
          >
            {item.label}
          </button>
        ))}
      </div>

      {tab === 'overview' && <Overview />}
      {tab === 'dictionaries' && <Dictionaries />}
      {tab === 'users' && <Users />}
    </div>
  );
}

function Overview() {
  const { data, loading, error } = useApi(() => adminApi.overview(), []);
  if (loading && !data) return <div className="loader" />;
  if (error || !data) return <div className="error-box">{error}</div>;

  const tiles: { label: string; value: number; note?: string }[] = [
    { label: 'Пользователей', value: data.users, note: `занимались за неделю: ${data.activeUsersWeek}` },
    { label: 'Карточек у пользователей', value: data.cards },
    { label: 'Повторений сегодня', value: data.reviewsToday, note: `за 7 дней: ${data.reviewsWeek}` },
    { label: 'Подписок на push', value: data.activeSubscriptions, note: 'активные устройства' },
    {
      label: 'Уведомлений за 7 дней',
      value: data.notificationsWeek,
      note: `доставлено: ${data.notificationsDeliveredWeek}`,
    },
    { label: 'Встроенных словарей', value: data.dictionarySets, note: `слов: ${data.dictionaryWords}` },
  ];

  return (
    <div className="tiles">
      {tiles.map((tile) => (
        <div key={tile.label} className="tile">
          <span className="tile__label">{tile.label}</span>
          <span className="tile__value">{tile.value}</span>
          {tile.note && <span className="tile__note">{tile.note}</span>}
        </div>
      ))}
    </div>
  );
}

function Dictionaries() {
  const { showToast } = useToast();
  const { data, loading, error, reload } = useApi(() => adminApi.dictionaries(), []);
  const [editing, setEditing] = useState<AdminDictionarySet | 'new' | null>(null);

  async function remove(set: AdminDictionarySet) {
    if (!window.confirm(`Удалить словарь «${set.title}» и все его слова (${set.wordCount})? Карточки, которые пользователи уже добавили себе, останутся.`)) {
      return;
    }
    try {
      await adminApi.deleteDictionary(set.id);
      showToast('Словарь удалён');
      reload();
    } catch (e) {
      showToast(errorMessage(e), { error: true });
    }
  }

  return (
    <>
      <div className="admin-toolbar">
        <button className="btn btn--primary" onClick={() => setEditing('new')}>
          <Icon name="plus" />
          Новый словарь
        </button>
      </div>
      {loading && !data && <div className="loader" />}
      {error && !data && <div className="error-box">{error}</div>}
      {data && (
        <div className="table-wrap">
          <table className="table">
            <thead>
              <tr>
                <th>Язык</th>
                <th>Название</th>
                <th>Уровень</th>
                <th>Слов</th>
                <th aria-label="Действия" />
              </tr>
            </thead>
            <tbody>
              {data.map((set) => (
                <tr key={set.id}>
                  <td>{languageName(set.language)}</td>
                  <td>
                    <Link to={`/admin/dictionaries/${set.id}`}>{set.title}</Link>
                    {set.description && <div className="muted small">{set.description}</div>}
                  </td>
                  <td>{set.level ?? '—'}</td>
                  <td>{set.wordCount}</td>
                  <td className="table__actions">
                    <button className="icon-btn" aria-label="Изменить" onClick={() => setEditing(set)}>
                      <Icon name="edit" />
                    </button>
                    <button className="icon-btn" aria-label="Удалить" onClick={() => remove(set)}>
                      <Icon name="trash" />
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {editing && (
        <DictionaryForm
          set={editing === 'new' ? null : editing}
          onClose={() => setEditing(null)}
          onSaved={() => {
            setEditing(null);
            reload();
          }}
        />
      )}
    </>
  );
}

function DictionaryForm({ set, onClose, onSaved }: { set: AdminDictionarySet | null; onClose: () => void; onSaved: () => void }) {
  const { showToast } = useToast();
  const [form, setForm] = useState<DictionarySetInput>({
    language: set?.language ?? 'en',
    nativeLanguage: set?.nativeLanguage ?? 'ru',
    title: set?.title ?? '',
    description: set?.description ?? '',
    level: set?.level ?? '',
  });
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [saving, setSaving] = useState(false);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    setErrors({});
    try {
      if (set) {
        await adminApi.updateDictionary(set.id, form);
      } else {
        await adminApi.createDictionary(form);
      }
      showToast('Словарь сохранён');
      onSaved();
    } catch (e) {
      if (e instanceof ApiError && Object.keys(e.errors).length > 0) setErrors(e.errors);
      else showToast(errorMessage(e), { error: true });
    } finally {
      setSaving(false);
    }
  }

  return (
    <Modal title={set ? 'Словарь' : 'Новый словарь'} onClose={onClose}>
      <form onSubmit={handleSubmit} noValidate>
        <div className="form-row">
          <Field label="Язык слов" error={errors.language}>
            <select className="select" value={form.language} onChange={(e) => setForm({ ...form, language: e.target.value })}>
              {LANGUAGES.map((l) => (
                <option key={l.code} value={l.code}>
                  {l.name}
                </option>
              ))}
            </select>
          </Field>
          <Field label="Язык перевода" error={errors.nativeLanguage}>
            <select
              className="select"
              value={form.nativeLanguage}
              onChange={(e) => setForm({ ...form, nativeLanguage: e.target.value })}
            >
              {LANGUAGES.map((l) => (
                <option key={l.code} value={l.code}>
                  {l.name}
                </option>
              ))}
            </select>
          </Field>
        </div>
        <Field label="Название" error={errors.title}>
          <input className="input" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
        </Field>
        <Field label="Описание" hint="Необязательно" error={errors.description}>
          <input className="input" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
        </Field>
        <Field label="Уровень" hint="Например, A1, A2, B1" error={errors.level}>
          <input className="input" value={form.level} onChange={(e) => setForm({ ...form, level: e.target.value })} />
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

function Users() {
  const { data, loading, error } = useApi(() => adminApi.users(), []);
  if (loading && !data) return <div className="loader" />;
  if (error || !data) return <div className="error-box">{error}</div>;

  return (
    <div className="table-wrap">
      <table className="table">
        <thead>
          <tr>
            <th>Пользователь</th>
            <th>Язык</th>
            <th>Регистрация</th>
            <th>Карточек</th>
            <th>Устройств с push</th>
            <th>Последнее занятие</th>
          </tr>
        </thead>
        <tbody>
          {data.map((user) => (
            <tr key={user.id}>
              <td>
                {user.email}
                {user.role === 'ADMIN' && <span className="badge badge--new admin-badge">админ</span>}
                {user.name && <div className="muted small">{user.name}</div>}
              </td>
              <td>{languageName(user.targetLanguage)}</td>
              <td>{formatDate(user.createdAt)}</td>
              <td>{user.cards}</td>
              <td>{user.devices}</td>
              <td>{user.lastActivity ? formatDate(user.lastActivity) : '—'}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
