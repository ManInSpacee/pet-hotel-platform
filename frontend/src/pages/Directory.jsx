import React, {useState} from 'react';
import {api, query} from '../api/client';
import {Empty, ErrorMessage, Field, Modal, Options, Pagination, SubmitForm, useLoad,} from '../components/UI';
import {roles, sizes, species} from '../labels';

const titles = {owners: 'Владельцы', pets: 'Питомцы', enclosures: 'Вольеры', users: 'Сотрудники'};

export default function Directory({kind, user}) {
    const [page, setPage] = useState(0);
    const [editing, setEditing] = useState(null);
    const [reset, setReset] = useState(null);
    const [error, setError] = useState(null);
    const path = kind === 'users' ? '/admin/users' : `/${kind}`;
    const state = useLoad(() => api(`${path}?${query({page, size: 20})}`), [kind, page]);
    const owners = useLoad(() => (kind === 'pets' ? api('/owners') : Promise.resolve([])), [kind]);
    const rows = kind === 'users' ? state.data?.content : state.data;
    const canEdit =
        kind === 'users' || kind === 'enclosures' ? user.role === 'ADMIN' : user.role !== 'VIEWER';

    async function save(form) {
        const body = Object.fromEntries(form);
        if (kind === 'pets') body.ownerId = Number(body.ownerId);
        if (kind === 'enclosures') body.number = Number(body.number);
        if (kind === 'users' && editing.id) body.enabled = form.get('enabled') === 'on';
        await api(`${path}${editing.id ? '/' + editing.id : ''}`, {
            method: editing.id ? 'PUT' : 'POST',
            body,
        });
        setEditing(null);
        state.reload();
    }

    async function toggle(row) {
        try {
            await api(`${path}/${row.id}/active`, {method: 'PATCH', body: {active: !row.active}});
            state.reload();
        } catch (error) {
            setError(error);
        }
    }

    return (
        <>
            <header className="page-header">
                <div>
                    <span className="eyebrow">СПРАВОЧНИК</span>
                    <h1>{titles[kind]}</h1>
                    <p>Актуальная информация для работы команды.</p>
                </div>
                {canEdit && (
                    <button className="primary" onClick={() => setEditing({})}>
                        ＋ Добавить
                    </button>
                )}
            </header>
            <ErrorMessage error={state.error || error || owners.error}/>
            <section className="panel">
                {state.loading ? (
                    <p className="loading">Загрузка…</p>
                ) : !rows?.length ? (
                    <Empty/>
                ) : (
                    <div className="table-wrap">
                        <table>
                            <thead>
                            <tr>
                                <th>{kind === 'enclosures' ? 'Номер' : 'Имя'}</th>
                                <th>Данные</th>
                                <th>Дополнительно</th>
                                {canEdit && <th>Действия</th>}
                            </tr>
                            </thead>
                            <tbody>
                            {rows.map((row) => (
                                <tr key={row.id}>
                                    <td>
                                        <strong>
                                            {row.fullName || row.name || row.displayName || `Вольер №${row.number}`}
                                        </strong>
                                    </td>
                                    <td>
                                        {kind === 'owners'
                                            ? row.phone
                                            : kind === 'pets'
                                                ? species[row.species]
                                                : kind === 'users'
                                                    ? row.username
                                                    : sizes[row.size]}
                                    </td>
                                    <td>
                                        {kind === 'owners'
                                            ? row.login
                                            : kind === 'pets'
                                                ? row.ownerName
                                                : kind === 'users'
                                                    ? `${roles[row.role]} · ${row.enabled ? 'Активен' : 'Отключён'}`
                                                    : row.active
                                                        ? 'Доступен'
                                                        : 'Отключён'}
                                    </td>
                                    {canEdit && (
                                        <td className="actions">
                                            <button onClick={() => setEditing(row)}>Изменить</button>
                                            {kind === 'enclosures' && (
                                                <button onClick={() => toggle(row)}>
                                                    {row.active ? 'Отключить' : 'Включить'}
                                                </button>
                                            )}
                                            {kind === 'users' && (
                                                <button onClick={() => setReset(row)}>Сброс пароля</button>
                                            )}
                                        </td>
                                    )}
                                </tr>
                            ))}
                            </tbody>
                        </table>
                    </div>
                )}
                {kind === 'users' && <Pagination data={state.data} page={page} onChange={setPage}/>}
            </section>
            {editing && (
                <Modal
                    title={editing.id ? 'Редактирование' : 'Новая запись'}
                    onClose={() => setEditing(null)}
                >
                    <SubmitForm onSubmit={save}>
                        {kind === 'owners' && (
                            <>
                                <Field label="Имя владельца">
                                    <input
                                        name="fullName"
                                        defaultValue={editing.fullName}
                                        minLength="10"
                                        maxLength="50"
                                        required
                                    />
                                </Field>
                                <Field label="Логин владельца">
                                    <input name="login" defaultValue={editing.login} maxLength="12" required/>
                                </Field>
                                <small>
                                    Только буквы.
                                </small>
                                <Field label="Телефон">
                                    <input name="phone" type="tel" defaultValue={editing.phone} required/>
                                </Field>
                            </>
                        )}
                        {kind === 'pets' && (
                            <>
                                <Field label="Кличка">
                                    <input name="name" defaultValue={editing.name} maxLength="20" required/>
                                </Field>
                                <Field label="Владелец">
                                    <select name="ownerId" defaultValue={editing.ownerId || ''} required>
                                        <option value="">Выберите владельца</option>
                                        {owners.data?.map((owner) => (
                                            <option key={owner.id} value={owner.id}>
                                                {owner.fullName}
                                            </option>
                                        ))}
                                    </select>
                                </Field>
                                <Field label="Вид">
                                    <select name="species" defaultValue={editing.species || 'CAT'}>
                                        <Options values={species}/>
                                    </select>
                                </Field>
                            </>
                        )}
                        {['pets', 'enclosures'].includes(kind) && (
                            <Field label="Размер">
                                <select name="size" defaultValue={editing.size || 'SMALL'}>
                                    <Options values={sizes}/>
                                </select>
                            </Field>
                        )}
                        {kind === 'enclosures' && (
                            <Field label="Номер вольера">
                                <input name="number" type="number" min="1" defaultValue={editing.number} required/>
                            </Field>
                        )}
                        {kind === 'users' && (
                            <>
                                <Field label="Имя сотрудника">
                                    <input
                                        name="displayName"
                                        defaultValue={editing.displayName}
                                        maxLength="100"
                                        required
                                    />
                                </Field>
                                <Field label="Логин">
                                    <input
                                        name="username"
                                        defaultValue={editing.username}
                                        maxLength="20"
                                        pattern="[A-Za-z0-9_.\-]+"
                                        required
                                    />
                                </Field>
                                <Field label="Роль">
                                    <select name="role" defaultValue={editing.role || 'VIEWER'}>
                                        <Options values={roles}/>
                                    </select>
                                </Field>
                                {editing.id ? (
                                    <label className="check">
                                        <input type="checkbox" name="enabled" defaultChecked={editing.enabled}/>
                                        Активен
                                    </label>
                                ) : (
                                    <Field label="Временный пароль">
                                        <input
                                            name="temporaryPassword"
                                            type="password"
                                            minLength="12"
                                            required
                                            autoComplete="new-password"
                                        />
                                    </Field>
                                )}
                            </>
                        )}
                    </SubmitForm>
                </Modal>
            )}
            {reset && (
                <Modal title={`Сброс пароля · ${reset.username}`} onClose={() => setReset(null)}>
                    <SubmitForm
                        onSubmit={async (form) => {
                            await api(`${path}/${reset.id}/reset-password`, {
                                method: 'POST',
                                body: {temporaryPassword: form.get('temporaryPassword')},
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
