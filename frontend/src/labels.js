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
export const date = (value) => (value ? new Date(value).toLocaleDateString('ru-RU') : '—');
