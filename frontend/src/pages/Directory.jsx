import React, { useState } from 'react';
import { api, query } from '../api/client';
import {
  Empty,
  ErrorMessage,
  Field,
  Modal,
  Pagination,
  SubmitForm,
  useLoad,
} from '../components/UI';
import DirectoryEditForm from './DirectoryEditForm';
import DirectoryTable from './DirectoryTable';

const titles = { owners: 'Владельцы', pets: 'Питомцы', enclosures: 'Вольеры', users: 'Сотрудники' };
const editTitles = {
  owners: ['Новый владелец', 'Редактирование владельца'],
  pets: ['Новый питомец', 'Редактирование питомца'],
  enclosures: ['Новый вольер', 'Редактирование вольера'],
  users: ['Новый сотрудник', 'Редактирование сотрудника'],
};

export default function Directory({ kind, user }) {
  const [page, setPage] = useState(0);
  const [editing, setEditing] = useState(null);
  const [reset, setReset] = useState(null);
  const [error, setError] = useState(null);
  const paginated = kind === 'users';
  const path = paginated ? '/admin/users' : '/' + kind;
  const state = useLoad(
    () => api(paginated ? path + '?' + query({ page, size: 20 }) : path),
    [kind, page],
  );
  const owners = useLoad(() => (kind === 'pets' ? api('/owners') : Promise.resolve([])), [kind]);
  const rows = paginated ? state.data?.content : state.data;
  const canEdit =
    paginated || kind === 'enclosures' ? user.role === 'ADMIN' : user.role !== 'VIEWER';

  async function save(body) {
    await api(editing.id ? path + '/' + editing.id : path, {
      method: editing.id ? 'PUT' : 'POST',
      body,
    });
    setEditing(null);
    state.reload();
  }

  async function toggleEnclosure(row) {
    setError(null);
    try {
      await api(path + '/' + row.id + '/active', {
        method: 'PATCH',
        body: { active: !row.active },
      });
      state.reload();
    } catch (error) {
      setError(error);
    }
  }

  return (
    <>
      <header className="page-header">
        <h1>{titles[kind]}</h1>
        {canEdit && (
          <button className="primary" onClick={() => setEditing({})}>
            ＋ Добавить
          </button>
        )}
      </header>
      <ErrorMessage error={state.error || error || owners.error} />
      <section className="panel">
        {state.loading ? (
          <p className="loading">Загрузка…</p>
        ) : rows?.length ? (
          <DirectoryTable
            kind={kind}
            rows={rows}
            onEdit={canEdit ? setEditing : null}
            onToggle={canEdit && kind === 'enclosures' ? toggleEnclosure : null}
            onReset={canEdit && paginated ? setReset : null}
          />
        ) : (
          <Empty />
        )}
        {paginated && <Pagination data={state.data} page={page} onChange={setPage} />}
      </section>
      {editing && (
        <Modal title={editTitles[kind][editing.id ? 1 : 0]} onClose={() => setEditing(null)}>
          <DirectoryEditForm kind={kind} entry={editing} owners={owners.data || []} onSave={save} />
        </Modal>
      )}
      {reset && (
        <Modal title={'Сброс пароля · ' + reset.username} onClose={() => setReset(null)}>
          <SubmitForm
            onSubmit={async (form) => {
              await api(path + '/' + reset.id + '/reset-password', {
                method: 'POST',
                body: { temporaryPassword: form.get('temporaryPassword') },
              });
              setReset(null);
              state.reload();
            }}
          >
            <p>Пользователь должен будет сменить временный пароль при входе.</p>
            <Field label="Временный пароль">
              <input
                type="password"
                name="temporaryPassword"
                minLength="12"
                required
                autoComplete="new-password"
              />
            </Field>
          </SubmitForm>
        </Modal>
      )}
    </>
  );
}
