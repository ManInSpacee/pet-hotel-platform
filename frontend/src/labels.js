export const statuses = {
  PENDING: 'Ожидает решения',
  ACCEPTED: 'Подтверждено',
  DENIED: 'Отклонено',
  CANCELLED: 'Отменено',
  COMPLETED: 'Завершено',
};
export const stages = {
  NOT_APPLICABLE: 'Без размещения',
  UPCOMING: 'Ожидается заезд',
  IN_HOTEL: 'В отеле',
  FINISHED: 'Пребывание завершено',
};
export const sizes = { SMALL: 'Маленький', MEDIUM: 'Средний', LARGE: 'Большой' };
export const species = { CAT: 'Кошка', DOG: 'Собака', RODENT: 'Грызун', BIRD: 'Птица' };
export const roles = { VIEWER: 'Наблюдатель', MANAGER: 'Менеджер', ADMIN: 'Администратор' };
export const transitions = {
  PENDING: ['ACCEPTED', 'DENIED', 'CANCELLED'],
  ACCEPTED: ['COMPLETED', 'CANCELLED'],
};
export const money = (value) =>
  new Intl.NumberFormat('ru-RU', {
    style: 'currency',
    currency: 'RUB',
    maximumFractionDigits: 0,
  }).format(value ?? 0);
export function formatPhone(phone = '') {
  const compact = phone.replace(/[\s()-]/g, '');
  const match = /^(\+?)(\d)(\d{3})(\d{3})(\d{2})(\d{2})$/.exec(compact);
  if (!match) return phone;
  const [, plus, prefix, area, start, middle, end] = match;
  const country = (plus || prefix === '7' ? '+' : '') + prefix;
  return country + ' ' + area + ' ' + start + '-' + middle + '-' + end;
}

export function date(value) {
  if (!value) return '—';
  if (/^\d{4}-\d{2}-\d{2}$/.test(value)) return value.split('-').reverse().join('/');
  return new Date(value).toLocaleDateString('en-GB');
}
