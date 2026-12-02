import React, { useRef } from 'react';
import { Field } from './UI';

export function parseDate(value) {
  const match = /^(\d{2})\/(\d{2})\/(\d{4})$/.exec(value);
  if (!match) return '';
  const [, day, month, year] = match;
  const iso = [year, month, day].join('-');
  const timestamp = Date.parse(iso);
  return Number.isFinite(timestamp) && new Date(timestamp).toISOString().slice(0, 10) === iso
    ? iso
    : '';
}

export function displayDate(iso = '') {
  return iso.split('-').reverse().join('/');
}

export default function DateField({ label, value, onChange }) {
  const text = useRef(null);
  const calendar = useRef(null);
  const canOpenCalendar = typeof HTMLInputElement.prototype.showPicker === 'function';

  function update(display) {
    text.current.setCustomValidity(
      display.length === 10 && !parseDate(display) ? 'Укажите существующую дату' : '',
    );
    onChange(display);
  }

  return (
    <div className="calendar-date">
      <Field label={label}>
        <input
          ref={text}
          type="text"
          inputMode="numeric"
          placeholder="ДД/ММ/ГГГГ"
          pattern="[0-9]{2}/[0-9]{2}/[0-9]{4}"
          value={value}
          onChange={(event) => {
            const digits = event.target.value.replace(/\D/g, '').slice(0, 8);
            update(
              [digits.slice(0, 2), digits.slice(2, 4), digits.slice(4)].filter(Boolean).join('/'),
            );
          }}
          required
        />
      </Field>
      {canOpenCalendar && (
        <>
          <button
            type="button"
            className="calendar-button"
            aria-label={'Календарь: ' + label}
            onClick={() => calendar.current.showPicker()}
          >
            ▦
          </button>
          <input
            ref={calendar}
            className="native-calendar"
            type="date"
            tabIndex="-1"
            aria-hidden="true"
            value={parseDate(value)}
            onChange={(event) => update(displayDate(event.target.value))}
          />
        </>
      )}
    </div>
  );
}
