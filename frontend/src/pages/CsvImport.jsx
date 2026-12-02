import React, { useState } from 'react';
import { api } from '../api/client';
import { Field, ErrorMessage } from '../components/UI';
export default function CsvImport() {
  const [file, setFile] = useState(null);
  const [mode, setMode] = useState('CREATE_ONLY');
  const [result, setResult] = useState(null);
  const [previewed, setPreviewed] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  async function send(action) {
    setBusy(true);
    setError(null);
    try {
      const body = new FormData();
      body.append('file', file);
      setResult(await api(`/bookings/import/${action}?mode=${mode}`, { method: 'POST', body }));
      setPreviewed(action === 'preview');
    } catch (error) {
      setError(error);
      setPreviewed(false);
    } finally {
      setBusy(false);
    }
  }
  function reset() {
    setResult(null);
    setPreviewed(false);
    setError(null);
  }
  return (
    <>
      <header className="page-header">
        <div>
          <span className="eyebrow">РАБОТА С ДАННЫМИ</span>
          <h1>Импорт бронирований</h1>
          <p>Сначала проверка файла, затем применение изменений.</p>
        </div>
      </header>
      <section className="panel narrow">
        <h2>1. Выберите файл</h2>
        <p>CSV в UTF-8 с разделителем-запятой. Обязательные заголовки:</p>
        <code className="csv-example">
          code,petId,enclosureId,startDate,endDate,specialCare,comment
        </code>
        <Field label="Режим">
          <select
            disabled={busy}
            value={mode}
            onChange={(event) => {
              setMode(event.target.value);
              reset();
            }}
          >
            <option value="CREATE_ONLY">Создать новые бронирования</option>
            <option value="UPDATE_BY_CODE">Обновить по коду</option>
          </select>
        </Field>
        <p className="muted">
          При создании оставьте code пустым. При обновлении укажите существующий код брони. Даты:
          YYYY-MM-DD.
        </p>
        <Field label="CSV-файл">
          <input
            disabled={busy}
            type="file"
            accept=".csv,text/csv"
            onChange={(event) => {
              setFile(event.target.files[0]);
              reset();
            }}
          />
        </Field>
        <div className="actions">
          <button className="primary" disabled={!file || busy} onClick={() => send('preview')}>
            {busy ? 'Обработка…' : 'Проверить файл'}
          </button>
          <button disabled={!previewed || busy || !result?.validRows} onClick={() => send('apply')}>
            Применить корректные строки
          </button>
        </div>
        <ErrorMessage error={error} />
      </section>
      {result && (
        <section className="panel">
          <h2>{previewed ? '2. Результат проверки' : 'Результат импорта'}</h2>
          <p>
            Корректных: {result.validRows} · Ошибок: {result.invalidRows} · Создано:{' '}
            {result.created} · Обновлено: {result.updated}
          </p>
          {previewed && (
            <p className="muted">
              Данные ещё не сохранены. При применении сервер повторно проверит строки.
            </p>
          )}
          {result.errors.map((item, index) => (
            <div className="alert error" key={index}>
              Строка {item.row}: {item.message}
            </div>
          ))}
        </section>
      )}
    </>
  );
}
