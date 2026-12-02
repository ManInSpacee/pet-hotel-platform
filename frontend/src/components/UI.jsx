import React, { useEffect, useRef, useState } from 'react';

const fieldLabels = { phone: 'Телефон', fullName: 'Имя и фамилия', login: 'Логин' };

export function Alert({ notice, error = false, children }) {
  const [dismissed, setDismissed] = useState(null);
  useEffect(() => {
    if (!notice) return;
    const timeout = setTimeout(() => setDismissed(notice), 8000);
    return () => clearTimeout(timeout);
  }, [notice]);

  if (!notice || dismissed === notice) return null;
  return (
    <div className={error ? 'alert error' : 'alert'} role={error ? 'alert' : 'status'}>
      <button
        type="button"
        className="alert-dismiss"
        aria-label="Закрыть сообщение"
        onClick={() => setDismissed(notice)}
      >
        ×
      </button>
      {children}
    </div>
  );
}

export function ErrorMessage({ error }) {
  if (!error) return null;
  return (
    <Alert notice={error} error>
      {error.message}
      {Object.entries(error.fields || {}).map(([name, message]) => (
        <div key={name}>
          {fieldLabels[name] || name}: {message}
        </div>
      ))}
    </Alert>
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
    <form
      onSubmit={submit}
      onChange={() => {
        if (error) setError(null);
      }}
    >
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
