import React, { useState } from 'react';
import { api, query, download } from '../api/client';
import {
  Field,
  Options,
  ErrorMessage,
  Empty,
  Pagination,
  useLoad,
  Modal,
  SubmitForm,
} from '../components/UI';
import { statuses, stages, money, date } from '../labels';
import BookingDetails from './BookingDetails';

export default function Bookings({ user }) {
  const [filters, setFilters] = useState({ archived: 'false', sort: 'startDate,asc' });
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
  function applyFilters(event) {
    event.preventDefault();
    setFilters(Object.fromEntries(new FormData(event.currentTarget)));
    setPage(0);
    setSelected([]);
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
        <div>
          <span className="eyebrow">ПРИЁМ И РАЗМЕЩЕНИЕ</span>
          <h1>Бронирования</h1>
          <p>Каждый гость под заботливым контролем.</p>
        </div>
        <div className="actions">
          <button onClick={exportCsv}>↓ Экспорт CSV</button>
          {canEdit && (
            <button className="primary" onClick={() => setCreating(true)}>
              ＋ Новая бронь
            </button>
          )}
        </div>
      </header>
      <form className="panel filters" onSubmit={applyFilters}>
        <Field label="Поиск">
          <input name="search" placeholder="Код, питомец, комментарий" />
        </Field>
        <Field label="Статус">
          <select name="status">
            <option value="">Все статусы</option>
            <Options values={statuses} />
          </select>
        </Field>
        <Field label="Размещение">
          <select name="stage">
            <option value="">Все этапы</option>
            <Options values={stages} />
          </select>
        </Field>
        <Field label="Вольер">
          <select name="enclosureId">
            <option value="">Все вольеры</option>
            {refs.data?.enclosures.map((item) => (
              <option key={item.id} value={item.id}>
                №{item.number}
              </option>
            ))}
          </select>
        </Field>
        <Field label="Архив">
          <select name="archived">
            <option value="false">Текущие записи</option>
            <option value="true">Архив</option>
          </select>
        </Field>
        <Field label="Особый уход">
          <select name="specialCare">
            <option value="">Любой</option>
            <option value="true">Нужен</option>
            <option value="false">Не нужен</option>
          </select>
        </Field>
        <Field label="Тег">
          <input name="tag" placeholder="Например, аллергия" maxLength="20" />
        </Field>
        <Field label="Цена">
          <div className="inline">
            <select name="priceComparison" aria-label="Сравнение цены">
              <option value="">—</option>
              <option value="EQ">=</option>
              <option value="GT">&gt;</option>
              <option value="GTE">≥</option>
              <option value="LT">&lt;</option>
              <option value="LTE">≤</option>
            </select>
            <input name="price" type="number" min="0" step="0.01" placeholder="₽" />
          </div>
        </Field>
        <Field label="Сортировка">
          <select name="sort">
            <option value="startDate,asc">Заезд: сначала ближайшие</option>
            <option value="createdAt,desc">Сначала новые</option>
            <option value="totalPrice,desc">Цена по убыванию</option>
            <option value="totalPrice,asc">Цена по возрастанию</option>
          </select>
        </Field>
        <button className="primary">Применить фильтры</button>
      </form>
      <ErrorMessage error={error || state.error || refs.error} />
      {result && (
        <div className="alert">
          Успешно: {result.successful.length}. Ошибок: {result.errors.length}.
          {result.errors.map((item) => (
            <div key={item.id}>
              {item.id}: {item.message}
            </div>
          ))}
        </div>
      )}
      <section className="panel">
        <div className="section-heading">
          <h2>{filters.archived === 'true' ? 'Архив бронирований' : 'Список гостей'}</h2>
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
        <Modal title={`Массовая операция · ${selected.length}`} onClose={() => setBulk(false)}>
          <SubmitForm
            label="Выполнить"
            onSubmit={async (form) => {
              setResult(
                await api('/bookings/bulk', {
                  method: 'POST',
                  body: {
                    ids: selected,
                    operation: form.get('operation'),
                    status: form.get('status') || null,
                    tag: form.get('tag') || null,
                  },
                }),
              );
              setBulk(false);
              setSelected([]);
              state.reload();
            }}
          >
            <p>Каждая запись обрабатывается отдельно. Ошибки будут показаны после выполнения.</p>
            <Field label="Операция">
              <select name="operation">
                <option value="ARCHIVE">В архив</option>
                <option value="RESTORE">Восстановить</option>
                <option value="CHANGE_STATUS">Изменить статус</option>
                <option value="ADD_TAG">Добавить тег</option>
                <option value="REMOVE_TAG">Удалить тег</option>
              </select>
            </Field>
            <Field label="Статус (для смены статуса)">
              <select name="status">
                <option value="">Не выбран</option>
                <Options values={statuses} />
              </select>
            </Field>
            <Field label="Тег (для операции с тегами)">
              <input name="tag" maxLength="20" />
            </Field>
          </SubmitForm>
        </Modal>
      )}
    </>
  );
}

export function BookingForm({ booking = {}, pets = [], enclosures, onSave }) {
  return (
    <SubmitForm
      onSubmit={(form) =>
        onSave({
          petId: Number(form.get('petId')),
          enclosureId: Number(form.get('enclosureId')),
          startDate: form.get('startDate'),
          endDate: form.get('endDate'),
          specialCare: form.get('specialCare') === 'on',
          comment: form.get('comment'),
          version: booking.version,
        })
      }
    >
      {!booking.id && (
        <Field label="Питомец">
          <select name="petId" required defaultValue="">
            <option value="">Выберите питомца</option>
            {pets.map((pet) => (
              <option key={pet.id} value={pet.id}>
                {pet.name} · {pet.ownerName}
              </option>
            ))}
          </select>
        </Field>
      )}
      <Field label="Вольер">
        <select name="enclosureId" required defaultValue={booking.enclosureId || ''}>
          <option value="">Выберите вольер</option>
          {enclosures
            .filter((item) => item.active || item.id === booking.enclosureId)
            .map((item) => (
              <option key={item.id} value={item.id}>
                №{item.number} · {item.size}
                {!item.active ? ' · отключён' : ''}
              </option>
            ))}
        </select>
      </Field>
      <div className="form-grid">
        <Field label="Дата заезда">
          <input type="date" name="startDate" defaultValue={booking.startDate} required />
        </Field>
        <Field label="Дата выезда">
          <input type="date" name="endDate" defaultValue={booking.endDate} required />
        </Field>
      </div>
      <small>Продолжительность — от 2 до 30 дней. Доступность проверяется при сохранении.</small>
      <label className="check">
        <input type="checkbox" name="specialCare" defaultChecked={booking.specialCare} />
        Особый уход
      </label>
      <Field label="Комментарий">
        <textarea name="comment" maxLength="500" defaultValue={booking.comment || ''} />
      </Field>
    </SubmitForm>
  );
}
