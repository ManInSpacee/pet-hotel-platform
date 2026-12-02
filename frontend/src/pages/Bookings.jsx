import React, { useState } from 'react';
import { api, query, download } from '../api/client';
import { Alert, ErrorMessage, Empty, Pagination, useLoad, Modal } from '../components/UI';
import { statuses, stages, money, date } from '../labels';
import BookingDetails from './BookingDetails';
import BookingFilters from './BookingFilters';
import BookingForm from './BookingForm';
import BulkBookingDialog from './BulkBookingDialog';

const defaultFilters = { archived: 'false', sort: 'startDate,asc' };

export default function Bookings({ user }) {
  const [filters, setFilters] = useState(defaultFilters);
  const [page, setPage] = useState(0);
  const [selected, setSelected] = useState([]);
  const [details, setDetails] = useState(null);
  const [creating, setCreating] = useState(false);
  const [bulk, setBulk] = useState(false);
  const [result, setResult] = useState(null);
  const [error, setError] = useState(null);
  const canEdit = user.role !== 'VIEWER';
  const state = useLoad(
    () => api(`/bookings?${query({ ...filters, page, size: 15 })}`),
    [filters, page],
  );
  const refs = useLoad(async () => {
    const [pets, enclosures] = await Promise.all([api('/pets'), api('/enclosures')]);
    return { pets, enclosures };
  });
  function changeFilters(values) {
    setFilters(values);
    setPage(0);
    setSelected([]);
    setError(null);
    setResult(null);
  }
  function toggle(id) {
    setSelected(
      selected.includes(id) ? selected.filter((value) => value !== id) : [...selected, id],
    );
  }
  async function exportCsv() {
    try {
      await download(`/bookings/export?${query(filters)}`, 'bookings.csv');
    } catch (error) {
      setError(error);
    }
  }
  return (
    <>
      <header className="page-header">
        <h1>Бронирования</h1>
        <div className="actions">
          <button onClick={exportCsv}>↓ Экспорт CSV</button>
          {canEdit && (
            <button className="primary" onClick={() => setCreating(true)}>
              ＋ Новая бронь
            </button>
          )}
        </div>
      </header>
      <BookingFilters
        enclosures={refs.data?.enclosures || []}
        onApply={changeFilters}
        onReset={() => changeFilters(defaultFilters)}
      />
      <ErrorMessage error={error || state.error || refs.error} />
      {result && (
        <Alert notice={result} error={result.errors.length > 0}>
          Успешно: {result.successful.length}. Ошибок: {result.errors.length}.
          {result.errors.map((item) => (
            <div key={item.id}>
              {item.id}: {item.message}
            </div>
          ))}
        </Alert>
      )}
      <section className="panel">
        <div className="section-heading">
          <h2>{filters.archived === 'true' ? 'Архив бронирований' : 'Список бронирований'}</h2>
          {canEdit && (
            <button disabled={!selected.length} onClick={() => setBulk(true)}>
              Действия с выбранными ({selected.length})
            </button>
          )}
        </div>
        {state.loading ? (
          <p className="loading">Загружаем бронирования…</p>
        ) : !state.data?.content.length ? (
          <Empty text="Бронирования не найдены" />
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  {canEdit && (
                    <th>
                      <input
                        type="checkbox"
                        aria-label="Выбрать страницу"
                        checked={
                          !!state.data.content.length &&
                          state.data.content.every((item) => selected.includes(item.id))
                        }
                        onChange={(event) =>
                          setSelected(
                            event.target.checked ? state.data.content.map((item) => item.id) : [],
                          )
                        }
                      />
                    </th>
                  )}
                  <th>Гость / бронь</th>
                  <th>Пребывание</th>
                  <th>Вольер</th>
                  <th>Статус</th>
                  <th>Стоимость</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {state.data.content.map((item) => (
                  <tr key={item.id}>
                    {canEdit && (
                      <td>
                        <input
                          type="checkbox"
                          aria-label={`Выбрать ${item.code}`}
                          checked={selected.includes(item.id)}
                          onChange={() => toggle(item.id)}
                        />
                      </td>
                    )}
                    <td>
                      <strong>{item.petName}</strong>
                      <small>
                        {item.code} · {item.ownerName}
                      </small>
                    </td>
                    <td>
                      {date(item.startDate)} — {date(item.endDate)}
                      <small>{stages[item.stage]}</small>
                    </td>
                    <td>
                      №{item.enclosureNumber}
                      {item.specialCare && <small>Особый уход</small>}
                    </td>
                    <td>
                      <span className={`badge ${item.status.toLowerCase()}`}>
                        {statuses[item.status]}
                      </span>
                    </td>
                    <td className="price">{money(item.totalPrice)}</td>
                    <td>
                      <button onClick={() => setDetails(item.id)}>Открыть ↗</button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        <Pagination
          data={state.data}
          page={page}
          onChange={(value) => {
            setPage(value);
            setSelected([]);
          }}
        />
      </section>
      {details && (
        <BookingDetails
          id={details}
          user={user}
          enclosures={refs.data?.enclosures || []}
          onClose={() => setDetails(null)}
          onChanged={state.reload}
        />
      )}
      {creating && (
        <Modal title="Новое бронирование" onClose={() => setCreating(false)}>
          <BookingForm
            pets={refs.data?.pets || []}
            enclosures={refs.data?.enclosures || []}
            onSave={async (body) => {
              await api('/bookings', { method: 'POST', body });
              setCreating(false);
              state.reload();
            }}
          />
        </Modal>
      )}
      {bulk && (
        <BulkBookingDialog
          count={selected.length}
          onClose={() => setBulk(false)}
          onApply={async (options) => {
            setResult(
              await api('/bookings/bulk', { method: 'POST', body: { ...options, ids: selected } }),
            );
            setBulk(false);
            setSelected([]);
            state.reload();
          }}
        />
      )}
    </>
  );
}
