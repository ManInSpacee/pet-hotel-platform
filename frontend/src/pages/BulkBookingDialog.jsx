import React, { useState } from 'react';
import { Field, Modal, Options, SubmitForm } from '../components/UI';
import { statuses } from '../labels';

export default function BulkBookingDialog({ count, onClose, onApply }) {
  const [operation, setOperation] = useState('ARCHIVE');
  return (
    <Modal title={'Массовая операция · ' + count} onClose={onClose}>
      <SubmitForm
        label="Выполнить"
        onSubmit={(form) =>
          onApply({ operation, status: form.get('status'), tag: form.get('tag') })
        }
      >
        <Field label="Операция">
          <select value={operation} onChange={(event) => setOperation(event.target.value)}>
            <option value="ARCHIVE">В архив</option>
            <option value="RESTORE">Восстановить</option>
            <option value="CHANGE_STATUS">Изменить статус</option>
            <option value="ADD_TAG">Добавить тег</option>
            <option value="REMOVE_TAG">Удалить тег</option>
          </select>
        </Field>
        {operation === 'CHANGE_STATUS' && (
          <Field label="Новый статус">
            <select name="status" defaultValue="" required>
              <option value="">Выберите статус</option>
              <Options values={statuses} />
            </select>
          </Field>
        )}
        {(operation === 'ADD_TAG' || operation === 'REMOVE_TAG') && (
          <Field label="Тег">
            <input name="tag" maxLength="20" required />
          </Field>
        )}
      </SubmitForm>
    </Modal>
  );
}
