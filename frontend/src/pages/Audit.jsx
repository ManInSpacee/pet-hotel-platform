import React, { useState } from 'react';
import { api, query } from '../api/client';
import { useLoad, ErrorMessage, Field, Pagination, Empty } from '../components/UI';
const defaultFilters = { sort: 'occurredAt,desc' };

export default function Audit() {
  const [filters, setFilters] = useState(defaultFilters);
  const [page, setPage] = useState(0);
  const state = useLoad(
    () => api(`/admin/audit?${query({ ...filters, page, size: 20 })}`),
    [filters, page],
  );
  return (
    <>
      <header className="page-header">
        <h1>Журнал событий</h1>
      </header>
      <form
        className="panel filters"
        onReset={() => {
          setFilters(defaultFilters);
          setPage(0);
        }}
        onSubmit={(event) => {
          event.preventDefault();
          setFilters(Object.fromEntries(new FormData(event.currentTarget)));
          setPage(0);
        }}
      >
        <Field label="Поиск">
          <input name="search" placeholder="Пользователь или событие" />
        </Field>
        <Field label="Correlation ID">
          <input name="correlationId" placeholder="UUID запроса" />
        </Field>
        <Field label="Сортировка">
          <select name="sort">
            <option value="occurredAt,desc">Сначала новые</option>
            <option value="occurredAt,asc">Сначала старые</option>
            <option value="actorUsername,asc">По пользователю</option>
            <option value="eventType,asc">По событию</option>
          </select>
        </Field>
        <div className="actions">
          <button className="primary">Найти</button>
          <button type="reset">Сбросить фильтры</button>
        </div>
      </form>
      <ErrorMessage error={state.error} />
      <section className="panel">
        {state.loading ? (
          <p>Загрузка…</p>
        ) : !state.data?.content.length ? (
          <Empty />
        ) : (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Время</th>
                  <th>Пользователь</th>
                  <th>Событие</th>
                  <th>Описание</th>
                </tr>
              </thead>
              <tbody>
                {state.data.content.map((item) => (
                  <tr key={item.id}>
                    <td>{new Date(item.occurredAt).toLocaleString('ru-RU')}</td>
                    <td>{item.actorUsername || 'Система'}</td>
                    <td>
                      {item.eventType}
                      <small>
                        {item.entityType} · {item.entityId}
                      </small>
                    </td>
                    <td>
                      {item.description}
                      <small className="mono">{item.correlationId}</small>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
        <Pagination data={state.data} page={page} onChange={setPage} />
      </section>
    </>
  );
}
