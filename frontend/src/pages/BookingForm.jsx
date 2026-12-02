import React, { useState } from 'react';
import { api, query } from '../api/client';
import { ErrorMessage, Field, SubmitForm, useLoad } from '../components/UI';
import { sizes } from '../labels';
import DateField, { displayDate, parseDate } from '../components/DateField';

function matchesSearch(text, search) {
  return text.toLowerCase().includes(search.trim().toLowerCase());
}

export default function BookingForm({ booking = {}, pets = [], enclosures = [], onSave }) {
  const creating = !booking.id;
  const [petSearch, setPetSearch] = useState('');
  const [petId, setPetId] = useState('');
  const [startInput, setStartInput] = useState(displayDate(booking.startDate));
  const [endInput, setEndInput] = useState(displayDate(booking.endDate));
  const startDate = parseDate(startInput);
  const endDate = parseDate(endInput);
  const duration = (Date.parse(endDate) - Date.parse(startDate)) / 86400000;
  const canCheck = creating && petId && duration >= 2 && duration <= 30;
  const availabilityQuery = canCheck ? query({ petId, startDate, endDate }) : '';
  const availability = useLoad(async () => {
    if (!availabilityQuery) return null;
    const items = await api('/enclosures/available?' + availabilityQuery);
    return { query: availabilityQuery, items };
  }, [availabilityQuery]);
  const available = availability.data?.query === availabilityQuery ? availability.data.items : [];
  const petLabel = (pet) => [pet.name, pet.ownerName, sizes[pet.size]].filter(Boolean).join(' · ');
  const visiblePets = pets.filter((pet) => matchesSearch(petLabel(pet), petSearch));

  return (
    <SubmitForm
      onSubmit={(form) =>
        onSave({
          ...(creating ? { petId: Number(petId) } : { version: booking.version }),
          enclosureId: Number(form.get('enclosureId')),
          startDate,
          endDate,
          specialCare: form.get('specialCare') === 'on',
          comment: form.get('comment'),
        })
      }
    >
      {creating && (
        <>
          <Field label="Поиск питомца">
            <input
              type="search"
              placeholder="Кличка или имя владельца"
              value={petSearch}
              onChange={(event) => {
                setPetSearch(event.target.value);
                setPetId('');
              }}
            />
          </Field>
          <Field label="Питомец">
            <select
              name="petId"
              required
              value={petId}
              onChange={(event) => setPetId(event.target.value)}
            >
              <option value="">
                {visiblePets.length ? 'Выберите питомца' : 'Питомцы не найдены'}
              </option>
              {visiblePets.map((pet) => (
                <option key={pet.id} value={pet.id}>
                  {petLabel(pet)}
                </option>
              ))}
            </select>
          </Field>
        </>
      )}
      <div className="form-grid">
        <DateField label="Дата заезда" value={startInput} onChange={setStartInput} />
        <DateField label="Дата выезда" value={endInput} onChange={setEndInput} />
      </div>
      {creating ? (
        <AvailableEnclosures
          key={availabilityQuery}
          canCheck={Boolean(canCheck)}
          items={available}
          loading={
            availability.loading ||
            (!!availabilityQuery &&
              !availability.error &&
              availability.data?.query !== availabilityQuery)
          }
          error={availabilityQuery ? availability.error : null}
        />
      ) : (
        <Field label="Вольер">
          <select name="enclosureId" required defaultValue={booking.enclosureId || ''}>
            <option value="">Выберите вольер</option>
            {enclosures
              .filter((item) => item.active || item.id === booking.enclosureId)
              .map((item) => (
                <EnclosureOption key={item.id} item={item} />
              ))}
          </select>
        </Field>
      )}
      <label className="check">
        <input type="checkbox" name="specialCare" defaultChecked={booking.specialCare} />
        Особый уход
      </label>
      <Field label="Комментарий">
        <textarea name="comment" maxLength="500" defaultValue={booking.comment || ''} />
      </Field>
    </SubmitForm>
  );
}

function AvailableEnclosures({ canCheck, items, loading, error }) {
  const [search, setSearch] = useState('');
  const [selected, setSelected] = useState('');
  const options = items.filter((item) =>
    matchesSearch('№' + item.number + ' ' + sizes[item.size], search),
  );
  let prompt = 'Выберите вольер';
  if (!canCheck) prompt = 'Выберите питомца и даты на 2–30 суток';
  else if (loading) prompt = 'Проверяем доступность…';
  else if (error) prompt = 'Не удалось получить доступные вольеры';
  else if (!items.length) prompt = 'На эти даты нет доступных вольеров';
  else if (!options.length) prompt = 'Поиск не нашёл вольеров';

  return (
    <>
      <ErrorMessage error={error} />
      <Field label="Поиск вольера">
        <input
          type="search"
          placeholder="Номер или размер"
          disabled={!items.length}
          value={search}
          onChange={(event) => {
            setSearch(event.target.value);
            setSelected('');
          }}
        />
      </Field>
      <Field label="Вольер">
        <select
          name="enclosureId"
          required
          value={selected}
          onChange={(event) => setSelected(event.target.value)}
        >
          <option value="">{prompt}</option>
          {options.map((item) => (
            <EnclosureOption key={item.id} item={item} />
          ))}
        </select>
      </Field>
    </>
  );
}

function EnclosureOption({ item }) {
  return (
    <option value={item.id}>
      №{item.number} · {sizes[item.size]}
      {item.active ? '' : ' · отключён'}
    </option>
  );
}
