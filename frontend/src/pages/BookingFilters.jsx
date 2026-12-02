import React from 'react';
import { Field, Options } from '../components/UI';
import { stages, statuses } from '../labels';

export default function BookingFilters({ enclosures, onApply, onReset }) {
  function apply(event) {
    event.preventDefault();
    onApply(Object.fromEntries(new FormData(event.currentTarget)));
  }

  return (
    <form className="panel booking-filters" onSubmit={apply} onReset={onReset}>
      <div className="filter-fields">
        <Field label="Поиск">
          <input name="search" placeholder="Код, питомец, комментарий" />
        </Field>
        <Field label="Статус">
          <select name="status">
            <option value="">Все статусы</option>
            <Options values={statuses} />
          </select>
        </Field>
        <Field label="Вольер">
          <select name="enclosureId">
            <option value="">Все вольеры</option>
            {enclosures.map((item) => (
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
        <Field label="Сортировка">
          <select name="sort">
            <option value="startDate,asc">Заезд: сначала ближайшие</option>
            <option value="createdAt,desc">Сначала новые</option>
            <option value="totalPrice,desc">Цена по убыванию</option>
            <option value="totalPrice,asc">Цена по возрастанию</option>
          </select>
        </Field>
      </div>
      <details className="advanced-filters">
        <summary>Дополнительные фильтры</summary>
        <div className="filter-fields">
          <Field label="Этап">
            <select name="stage">
              <option value="">Все этапы</option>
              <Options values={stages} />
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
        </div>
      </details>
      <div className="actions">
        <button className="primary">Применить фильтры</button>
        <button type="reset">Сбросить фильтры</button>
      </div>
    </form>
  );
}
