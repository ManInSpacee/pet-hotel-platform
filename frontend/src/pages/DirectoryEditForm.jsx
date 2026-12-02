import React from 'react';
import { Field, Options, SubmitForm } from '../components/UI';
import { formatPhone, roles, sizes, species } from '../labels';

export default function DirectoryEditForm({ kind, entry, owners, onSave }) {
  function submit(form) {
    if (kind === 'owners') {
      const firstName = form.get('firstName').trim();
      const lastName = form.get('lastName').trim();
      const patronymic = form.get('patronymic').trim();
      const letters = /^\p{L}+$/u;
      if (
        !letters.test(firstName) ||
        !letters.test(lastName) ||
        (patronymic && !letters.test(patronymic))
      ) {
        throw new Error('В имени, фамилии и отчестве используйте только буквы');
      }
      return onSave({
        login: form.get('login').trim(),
        fullName: [firstName, lastName, patronymic].filter(Boolean).join(' '),
        phone: form.get('phone').trim(),
      });
    }
    const body = Object.fromEntries(form);
    if (kind === 'pets') body.ownerId = Number(body.ownerId);
    if (kind === 'enclosures') body.number = Number(body.number);
    if (kind === 'users' && entry.id) body.enabled = form.get('enabled') === 'on';
    return onSave(body);
  }

  return (
    <SubmitForm onSubmit={submit}>
      {kind === 'owners' && <OwnerFields owner={entry} />}
      {kind === 'pets' && <PetFields pet={entry} owners={owners} />}
      {kind === 'enclosures' && (
        <>
          <Field label="Номер вольера">
            <input name="number" type="number" min="1" defaultValue={entry.number} required />
          </Field>
          <SizeField size={entry.size} />
        </>
      )}
      {kind === 'users' && <UserFields user={entry} />}
    </SubmitForm>
  );
}

function OwnerFields({ owner }) {
  const [firstName, lastName, ...patronymic] = (owner.fullName || '').trim().split(/\s+/);
  return (
    <>
      <div className="form-grid">
        <Field label="Имя">
          <input name="firstName" defaultValue={firstName} maxLength="50" required />
        </Field>
        <Field label="Фамилия">
          <input name="lastName" defaultValue={lastName} maxLength="50" required />
        </Field>
      </div>
      <Field label="Отчество (необязательно)">
        <input name="patronymic" defaultValue={patronymic.join(' ')} maxLength="50" />
      </Field>
      <Field label="Логин владельца">
        <input
          name="login"
          defaultValue={owner.login}
          maxLength="12"
          required
          aria-describedby="owner-login-hint"
        />
      </Field>
      <small id="owner-login-hint">Только буквы.</small>
      <Field label="Телефон">
        <input
          name="phone"
          type="tel"
          autoComplete="tel"
          defaultValue={formatPhone(owner.phone)}
          placeholder="8 999 123-45-67"
          aria-describedby="owner-phone-hint"
          maxLength="40"
          onBlur={(event) => {
            event.currentTarget.value = formatPhone(event.currentTarget.value);
          }}
          required
        />
      </Field>
      <small id="owner-phone-hint">Например, 8 999 123-45-67 или +7 (999) 123-45-67.</small>
    </>
  );
}

function PetFields({ pet, owners }) {
  return (
    <>
      <Field label="Кличка">
        <input name="name" defaultValue={pet.name} maxLength="20" required />
      </Field>
      <Field label="Владелец">
        <select name="ownerId" defaultValue={pet.ownerId || ''} required>
          <option value="">Выберите владельца</option>
          {owners.map((owner) => (
            <option key={owner.id} value={owner.id}>
              {owner.fullName}
            </option>
          ))}
        </select>
      </Field>
      <Field label="Вид">
        <select name="species" defaultValue={pet.species || 'CAT'}>
          <Options values={species} />
        </select>
      </Field>
      <SizeField size={pet.size} />
    </>
  );
}

function SizeField({ size }) {
  return (
    <Field label="Размер">
      <select name="size" defaultValue={size || 'SMALL'}>
        <Options values={sizes} />
      </select>
    </Field>
  );
}

function UserFields({ user }) {
  return (
    <>
      <Field label="Имя сотрудника">
        <input name="displayName" defaultValue={user.displayName} maxLength="100" required />
      </Field>
      <Field label="Логин">
        <input
          name="username"
          defaultValue={user.username}
          maxLength="20"
          pattern="[A-Za-z0-9_.\-]+"
          required
        />
      </Field>
      <Field label="Роль">
        <select name="role" defaultValue={user.role || 'VIEWER'}>
          <Options values={roles} />
        </select>
      </Field>
      {user.id ? (
        <label className="check">
          <input type="checkbox" name="enabled" defaultChecked={user.enabled} />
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
  );
}
