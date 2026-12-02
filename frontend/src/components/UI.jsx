import React, { useEffect, useRef, useState } from 'react';

export function ErrorMessage({ error }) {
  if (!error) return null;
  return (
    <div className="alert error" role="alert">
      {error.message}
      {Object.entries(error.fields || {}).map(([name, message]) => (
        <div key={name}>
          {name}: {message}
        </div>
      ))}
    </div>
  );
}
export function Field({ label, children }) {
  return (
    <label className="field">
      <span>{label}</span>
      {children}
    </label>
  );
}
export function Options({ values }) {
  return Object.entries(values).map(([key, label]) => (
    <option key={key} value={key}>
      {label}
    </option>
  ));
}
export function Empty({ text = 'Здесь пока нет записей' }) {
  return (
    <div className="empty">
      <span>◇</span>
      <h3>{text}</h3>
      <p>Добавьте запись или измените условия поиска.</p>
    </div>
  );
}
export function Modal({ title, children, onClose }) {
  const ref = useRef(null);
  useEffect(() => {
    ref.current.showModal();
  }, []);
  return (
    <dialog ref={ref} onCancel={onClose}>
      <header>
        <h2>{title}</h2>
        <button className="icon" onClick={onClose} aria-label="Закрыть">
          ×
        </button>
      </header>
      {children}
    </dialog>
  );
}
export function SubmitForm({ onSubmit, children, label = 'Сохранить' }) {
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(null);
  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError(null);
    try {
      await onSubmit(new FormData(event.currentTarget));
    } catch (error) {
      setError(error);
    } finally {
      setBusy(false);
    }
  }
  return (
    <form onSubmit={submit}>
      <fieldset disabled={busy}>{children}</fieldset>
      <ErrorMessage error={error} />
      <footer>
        <button className="primary" disabled={busy}>
          {busy ? 'Сохранение…' : label}
        </button>
      </footer>
    </form>
  );
}
export function Pagination({ data, page, onChange }) {
  const info = data?.page || data || {};
  const total = info.totalPages || 0;
  return (
    <div className="pagination">
      <span>Всего: {info.totalElements || 0}</span>
      <div>
        <button disabled={page === 0} onClick={() => onChange(page - 1)}>
          ←
        </button>
        <span>
          {total ? page + 1 : 0} / {total}
        </span>
        <button disabled={page + 1 >= total} onClick={() => onChange(page + 1)}>
          →
        </button>
      </div>
    </div>
  );
}
export function useLoad(loader, dependencies = []) {
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);
  const [loading, setLoading] = useState(true);
  const [revision, setRevision] = useState(0);
  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    loader()
      .then((value) => {
        if (active) setData(value);
      })
      .catch((error) => {
        if (active) setError(error);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [...dependencies, revision]);
  return { data, error, loading, reload: () => setRevision((value) => value + 1) };
}
