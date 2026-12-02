import React from 'react';
import { formatPhone, roles, sizes, species } from '../labels';

const columnsByKind = {
  owners: [
    ['Имя и фамилия', (row) => row.fullName],
    ['Телефон', (row) => formatPhone(row.phone)],
    ['Логин', (row) => row.login],
  ],
  pets: [
    ['Кличка', (row) => row.name],
    ['Вид', (row) => species[row.species]],
    ['Владелец', (row) => row.ownerName],
  ],
  enclosures: [
    ['Номер', (row) => '№' + row.number],
    ['Размер', (row) => sizes[row.size]],
    ['Статус', (row) => (row.active ? 'Доступен' : 'Отключён')],
  ],
  users: [
    ['Имя', (row) => row.displayName],
    ['Логин', (row) => row.username],
    ['Роль', (row) => roles[row.role] + ' · ' + (row.enabled ? 'Активен' : 'Отключён')],
  ],
};

export default function DirectoryTable({ kind, rows, onEdit, onToggle, onReset }) {
  const columns = columnsByKind[kind];
  return (
    <div className="table-wrap">
      <table>
        <thead>
          <tr>
            {columns.map(([label]) => (
              <th key={label}>{label}</th>
            ))}
            {onEdit && <th>Действия</th>}
          </tr>
        </thead>
        <tbody>
          {rows.map((row) => (
            <tr key={row.id}>
              {columns.map(([label, value], index) => (
                <td key={label}>{index === 0 ? <strong>{value(row)}</strong> : value(row)}</td>
              ))}
              {onEdit && (
                <td className="actions">
                  <button onClick={() => onEdit(row)}>Изменить</button>
                  {onToggle && (
                    <button onClick={() => onToggle(row)}>
                      {row.active ? 'Отключить' : 'Включить'}
                    </button>
                  )}
                  {onReset && <button onClick={() => onReset(row)}>Сброс пароля</button>}
                </td>
              )}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
