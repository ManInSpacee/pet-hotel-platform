import React, { useState } from 'react';
import { api } from '../api/client';
import { Modal, SubmitForm, Field, ErrorMessage, useLoad } from '../components/UI';
import { statuses, transitions, money, date } from '../labels';
import BookingForm from './BookingForm';
import BookingNotes from './BookingNotes';

export default function BookingDetails({ id, user, enclosures, onClose, onChanged }) {
  const state = useLoad(() => api(`/bookings/${id}`), [id]);
  const [editing, setEditing] = useState(false);
  const [error, setError] = useState(null);
  const [busy, setBusy] = useState(false);
  const booking = state.data;
  const canEdit = user.role !== 'VIEWER' && !booking?.archived;
  function changed() {
    state.reload();
    onChanged();
  }
  async function action(path, method, body, close = false) {
    setBusy(true);
    setError(null);
    try {
      await api(`/bookings/${id}${path}`, { method, body });
      onChanged();
      if (close) onClose();
      else state.reload();
    } catch (error) {
      setError(error);
    } finally {
      setBusy(false);
    }
  }
  return (
    <Modal
      title={booking ? `${booking.code} · ${booking.petName}` : 'Бронирование'}
      onClose={onClose}
    >
      <ErrorMessage error={error || state.error} />
      {state.loading ? (
        <p>Загрузка…</p>
      ) : (
        booking && (
          <>
            <div className="detail-summary">
              <span className={`badge ${booking.status.toLowerCase()}`}>
                {statuses[booking.status]}
              </span>
              <strong>{money(booking.totalPrice)}</strong>
              <p>
                {booking.ownerName} · Вольер №{booking.enclosureNumber}
              </p>
              <p>
                {date(booking.startDate)} — {date(booking.endDate)}
              </p>
              {booking.specialCare && <p>✳ Особый уход</p>}
              {booking.comment && <p>{booking.comment}</p>}
              <div className="tags">
                {booking.tags.map((tag) => (
                  <span key={tag}>{tag}</span>
                ))}
              </div>
            </div>
            <div className="actions">
              {canEdit && (
                <>
                  {['PENDING', 'ACCEPTED'].includes(booking.status) && (
                    <button onClick={() => setEditing(!editing)}>Изменить данные</button>
                  )}
                  {(transitions[booking.status] || []).map((status) => (
                    <button
                      disabled={busy}
                      key={status}
                      onClick={() =>
                        action('/status', 'PATCH', { status, version: booking.version })
                      }
                    >
                      {statuses[status]}
                    </button>
                  ))}
                  {['COMPLETED', 'DENIED', 'CANCELLED'].includes(booking.status) && (
                    <button disabled={busy} onClick={() => action('', 'DELETE', null, true)}>
                      В архив
                    </button>
                  )}
                </>
              )}
              {booking.archived && user.role !== 'VIEWER' && (
                <button disabled={busy} onClick={() => action('/restore', 'POST', null, true)}>
                  Восстановить
                </button>
              )}
              {booking.archived && user.role === 'ADMIN' && (
                <button
                  disabled={busy}
                  className="danger"
                  onClick={() => {
                    if (window.confirm('Удалить бронирование навсегда?'))
                      action('/permanent', 'DELETE', null, true);
                  }}
                >
                  Удалить навсегда
                </button>
              )}
            </div>
            {editing && (
              <BookingForm
                key={booking.version}
                booking={booking}
                enclosures={enclosures}
                onSave={async (body) => {
                  await api(`/bookings/${id}`, { method: 'PUT', body });
                  setEditing(false);
                  changed();
                }}
              />
            )}
            {canEdit && (
              <SubmitForm
                key={`tags-${booking.version}`}
                label="Обновить теги"
                onSubmit={async (form) => {
                  const tags = form
                    .get('tags')
                    .split(',')
                    .map((tag) => tag.trim())
                    .filter(Boolean);
                  await api(`/bookings/${id}/tags`, {
                    method: 'PUT',
                    body: { tags, version: booking.version },
                  });
                  changed();
                }}
              >
                <Field label="Теги через запятую (до 20 символов каждый)">
                  <input name="tags" defaultValue={booking.tags.join(', ')} />
                </Field>
              </SubmitForm>
            )}
            <BookingNotes id={id} canEdit={canEdit} />
          </>
        )
      )}
    </Modal>
  );
}
