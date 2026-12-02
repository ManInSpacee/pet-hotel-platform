import React from 'react';
import { api } from '../api/client';
import { useLoad, ErrorMessage } from '../components/UI';
import { statuses, stages, money } from '../labels';
export default function Analytics() {
  const { data, error, loading } = useLoad(() => api('/analytics/summary'));
  return (
    <>
      <header className="page-header">
        <div>
          <span className="eyebrow">ОБЩАЯ КАРТИНА</span>
          <h1>Обзор отеля</h1>
          <p>Бронирования в цифрах. Сводка включает архив.</p>
        </div>
      </header>
      <ErrorMessage error={error} />
      {loading ? (
        <p>Загрузка…</p>
      ) : (
        data && (
          <>
            <div className="stats">
              {[
                ['Всего бронирований', data.total],
                ['Вне архива', data.active],
                ['В архиве', data.archived],
                ['Особый уход', data.specialCare],
                ['Средняя стоимость', money(data.averagePrice)],
              ].map(([label, value]) => (
                <section className="panel stat" key={label}>
                  <span>{label}</span>
                  <strong>{value}</strong>
                </section>
              ))}
            </div>
            <div className="analytics-grid">
              <Bars
                title="По статусам"
                items={Object.entries(data.byStatus).map(([key, value]) => [statuses[key], value])}
              />
              <Bars
                title="По этапам размещения"
                items={Object.entries(data.byStage).map(([key, value]) => [stages[key], value])}
              />
              <Bars
                title="По вольерам"
                items={data.byEnclosure.map((item) => [
                  `Вольер №${item.enclosureNumber}`,
                  item.count,
                ])}
              />
            </div>
          </>
        )
      )}
    </>
  );
}
function Bars({ title, items }) {
  const max = Math.max(1, ...items.map(([, value]) => value));
  return (
    <section className="panel chart">
      <h2>{title}</h2>
      {!items.length && <p>Данных пока нет.</p>}
      {items.map(([label, value]) => (
        <div className="bar-row" key={label}>
          <div>
            <span>{label}</span>
            <strong>{value}</strong>
          </div>
          <div className="bar-track">
            <div style={{ width: `${(value / max) * 100}%` }} />
          </div>
        </div>
      ))}
    </section>
  );
}
