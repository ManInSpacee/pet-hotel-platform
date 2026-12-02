import React, { useEffect, useState } from 'react';
import { api, login, logout, refresh, clearSession } from './api/client';
import { Field, SubmitForm, ErrorMessage } from './components/UI';
import { roles } from './labels';
import Bookings from './pages/Bookings';
import Directory from './pages/Directory';
import Analytics from './pages/Analytics';
import Audit from './pages/Audit';
import CsvImport from './pages/CsvImport';

const navigation = [
  ['bookings', 'Бронирования', '▤'],
  ['analytics', 'Обзор отеля', '◈'],
  ['owners', 'Владельцы', '◎'],
  ['pets', 'Питомцы', '♧'],
  ['enclosures', 'Вольеры', '▦'],
  ['import', 'Импорт CSV', '↥'],
  ['users', 'Сотрудники', '♙'],
  ['audit', 'Журнал событий', '≡'],
];

export default function App() {
  const [user, setUser] = useState(null);
  const [ready, setReady] = useState(false);
  const [page, setPage] = useState('bookings');
  const [error, setError] = useState(null);
  useEffect(() => {
    refresh()
      .then(() => api('/auth/me'))
      .then(setUser)
      .catch(() => {})
      .finally(() => setReady(true));
    const expired = () => {
      setUser(null);
      setError(new Error('Сессия истекла. Войдите снова.'));
    };
    window.addEventListener('session-expired', expired);
    return () => window.removeEventListener('session-expired', expired);
  }, []);
  if (!ready)
    return (
      <div className="splash">
        Pet Hotel <span>Подключаемся к отелю…</span>
      </div>
    );
  if (!user)
    return (
      <div className="login-screen">
        <div className="login-story">
          <div className="brand">✳ Pet Hotel</div>
          <h1>
            Забота о гостях.
            <br />
            Порядок в деталях.
          </h1>
          <p>Бронирования, питомцы и команда — в одном пространстве.</p>
          <div className="pet-art">♧</div>
          <small>ПРОСТРАНСТВО КОМАНДЫ</small>
        </div>
        <div className="login-card">
          <span className="eyebrow">РАДЫ ВАС ВИДЕТЬ</span>
          <h2>Вход в систему</h2>
          <p>Используйте учётную запись сотрудника.</p>
          <ErrorMessage error={error} />
          <SubmitForm
            label="Войти →"
            onSubmit={async (form) => {
              setUser(await login(form.get('username'), form.get('password')));
              setError(null);
              setPage('bookings');
            }}
          >
            <Field label="Логин">
              <input name="username" autoComplete="username" required autoFocus />
            </Field>
            <Field label="Пароль">
              <input type="password" name="password" autoComplete="current-password" required />
            </Field>
          </SubmitForm>
        </div>
      </div>
    );
  const canEdit = user.role !== 'VIEWER';
  async function signOut() {
    try {
      await logout();
      setUser(null);
    } catch (error) {
      setError(error);
    }
  }
  return (
    <div className="app">
      <aside>
        <div className="brand">✳ Pet Hotel</div>
        <span className="nav-caption">УПРАВЛЕНИЕ ОТЕЛЕМ</span>
        <nav>
          {navigation
            .filter(
              ([key]) =>
                !(['users', 'audit'].includes(key) && user.role !== 'ADMIN') &&
                !(key === 'import' && !canEdit),
            )
            .map(([key, title, icon]) => (
              <button
                key={key}
                disabled={user.mustChangePassword}
                className={page === key ? 'selected' : ''}
                onClick={() => {
                  setPage(key);
                  setError(null);
                }}
              >
                <span>{icon}</span>
                {title}
              </button>
            ))}
        </nav>
        <div className="sidebar-bottom">
          <span className="avatar">{user.username.slice(0, 1).toUpperCase()}</span>
          <strong>{user.username}</strong>
          <small>{roles[user.role]}</small>
          <button onClick={() => setPage('password')}>Сменить пароль</button>
          <button onClick={signOut}>Выйти ↗</button>
        </div>
      </aside>
      <main>
        <div className="topline">
          <span>Рабочее пространство</span>
          <span className="live-dot">Pet Hotel / Команда</span>
        </div>
        <ErrorMessage error={error} />
        {user.mustChangePassword || page === 'password' ? (
          <section className="panel narrow">
            <h1>Смена пароля</h1>
            <p>
              {user.mustChangePassword
                ? 'Перед началом работы замените временный пароль.'
                : 'После смены пароля потребуется повторный вход.'}
            </p>
            <SubmitForm
              onSubmit={async (form) => {
                if (form.get('newPassword') !== form.get('confirm'))
                  throw new Error('Пароли не совпадают');
                await api('/auth/change-password', {
                  method: 'POST',
                  body: {
                    oldPassword: form.get('oldPassword'),
                    newPassword: form.get('newPassword'),
                  },
                });
                clearSession();
                setUser(null);
              }}
            >
              <Field label="Текущий пароль">
                <input
                  type="password"
                  name="oldPassword"
                  autoComplete="current-password"
                  required
                />
              </Field>
              <Field label="Новый пароль">
                <input
                  type="password"
                  name="newPassword"
                  minLength="12"
                  autoComplete="new-password"
                  required
                />
              </Field>
              <small>
                От 12 символов: заглавная и строчная буквы, цифра и спецсимвол, без пробелов.
              </small>
              <Field label="Повторите пароль">
                <input type="password" name="confirm" autoComplete="new-password" required />
              </Field>
            </SubmitForm>
          </section>
        ) : (
          <React.Fragment key={page}>
            {page === 'bookings' && <Bookings user={user} />}{' '}
            {page === 'analytics' && <Analytics />}
            {['owners', 'pets', 'enclosures', 'users'].includes(page) && (
              <Directory kind={page} user={user} />
            )}{' '}
            {page === 'audit' && <Audit />}
            {page === 'import' && <CsvImport />}
          </React.Fragment>
        )}
      </main>
    </div>
  );
}
