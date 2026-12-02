import React, { useState } from 'react';
import { api } from '../api/client';
import { ErrorMessage, Field, SubmitForm, useLoad } from '../components/UI';
import { date } from '../labels';

export default function BookingNotes({ id, canEdit }) {
  const notes = useLoad(() => api('/bookings/' + id + '/notes'), [id]);
  const [note, setNote] = useState(null);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);

  return (
    <section>
      <div className="section-heading">
        <h2>Заметки</h2>
        {canEdit && <button onClick={() => setNote({})}>＋ Заметка</button>}
      </div>
      <ErrorMessage error={error || notes.error} />
      {notes.loading ? (
        <p>Загрузка…</p>
      ) : notes.data?.length ? (
        notes.data.map((item) => (
          <article className="note" key={item.id}>
            <strong>
              {item.pinned ? '⚑ Закреплено · ' : ''}
              {item.authorName}
            </strong>
            <small>{date(item.createdAt)}</small>
            <p>{item.body}</p>
            {canEdit && (
              <div className="actions">
                <button onClick={() => setNote(item)}>Изменить</button>
                <button
                  disabled={busy}
                  onClick={async () => {
                    if (!window.confirm('Удалить заметку?')) return;
                    setBusy(true);
                    try {
                      await api(`/bookings/${id}/notes/${item.id}`, { method: 'DELETE' });
                      notes.reload();
                    } catch (error) {
                      setError(error);
                    } finally {
                      setBusy(false);
                    }
                  }}
                >
                  Удалить
                </button>
              </div>
            )}
          </article>
        ))
      ) : (
        <p className="muted">Заметок пока нет.</p>
      )}
      {note && (
        <section className="note-editor">
          <h3>{note.id ? 'Изменить заметку' : 'Новая заметка'}</h3>
          <SubmitForm
            key={note.id || 'new'}
            onSubmit={async (form) => {
              await api(`/bookings/${id}/notes${note.id ? '/' + note.id : ''}`, {
                method: note.id ? 'PUT' : 'POST',
                body: { body: form.get('body'), pinned: form.get('pinned') === 'on' },
              });
              setNote(null);
              notes.reload();
            }}
          >
            <Field label="Текст">
              <textarea name="body" required maxLength="2000" defaultValue={note.body} />
            </Field>
            <label className="check">
              <input type="checkbox" name="pinned" defaultChecked={note.pinned} />
              Закрепить
            </label>
          </SubmitForm>
          <button onClick={() => setNote(null)}>Отмена</button>
        </section>
      )}
    </section>
  );
}
