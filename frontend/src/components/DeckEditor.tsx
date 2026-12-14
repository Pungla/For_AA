import { useState, type FormEvent } from 'react';
import { decksApi } from '../api';
import { ApiError, errorMessage } from '../api/client';
import type { Deck } from '../types';
import Field from './Field';
import Modal from './Modal';
import { useToast } from './Toast';

interface DeckEditorProps {
  deck: Deck | null;
  onClose: () => void;
  onChanged: () => void;
}

export default function DeckEditor({ deck, onClose, onChanged }: DeckEditorProps) {
  const { showToast } = useToast();
  const [title, setTitle] = useState(deck?.title ?? '');
  const [description, setDescription] = useState(deck?.description ?? '');
  const [errors, setErrors] = useState<Record<string, string>>({});
  const [saving, setSaving] = useState(false);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const [withCards, setWithCards] = useState(false);

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setSaving(true);
    setErrors({});
    try {
      const data = { title, description };
      if (deck) {
        await decksApi.update(deck.id, data);
      } else {
        await decksApi.create(data);
      }
      onChanged();
      onClose();
    } catch (e) {
      if (e instanceof ApiError && Object.keys(e.errors).length > 0) {
        setErrors(e.errors);
      } else {
        showToast(errorMessage(e), { error: true });
      }
    } finally {
      setSaving(false);
    }
  }

  async function remove() {
    if (!deck) return;
    try {
      await decksApi.remove(deck.id, withCards);
      showToast(withCards ? 'Набор и его карточки удалены' : 'Набор удалён, карточки остались');
      onChanged();
      onClose();
    } catch (e) {
      showToast(errorMessage(e), { error: true });
    }
  }

  return (
    <Modal title={deck ? 'Набор' : 'Новый набор'} onClose={onClose}>
      <form onSubmit={handleSubmit} noValidate>
        <Field label="Название" error={errors.title}>
          <input className="input" value={title} onChange={(e) => setTitle(e.target.value)} autoFocus={!deck} />
        </Field>
        <Field label="Описание" hint="Необязательно" error={errors.description}>
          <textarea className="textarea" rows={2} value={description} onChange={(e) => setDescription(e.target.value)} />
        </Field>
        <div className="form-actions">
          <button type="submit" className="btn btn--primary" disabled={saving}>
            Сохранить
          </button>
        </div>
      </form>

      {deck && (
        <div className="editor-danger">
          {confirmDelete ? (
            <>
              <label className="checkbox">
                <input type="checkbox" checked={withCards} onChange={(e) => setWithCards(e.target.checked)} />
                Удалить и карточки этого набора ({deck.cardCount})
              </label>
              <div className="form-actions">
                <button type="button" className="btn btn--danger btn--sm" onClick={remove}>
                  Удалить набор
                </button>
                <button type="button" className="btn btn--sm" onClick={() => setConfirmDelete(false)}>
                  Отмена
                </button>
              </div>
            </>
          ) : (
            <button type="button" className="btn btn--danger btn--sm" onClick={() => setConfirmDelete(true)}>
              Удалить набор
            </button>
          )}
        </div>
      )}
    </Modal>
  );
}
