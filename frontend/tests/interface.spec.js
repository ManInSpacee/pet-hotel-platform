import { test, expect } from '@playwright/test';

test('login, navigation, booking dialog and mobile layout', async ({ page }) => {
  const errors = [];
  let ownerRequest;
  page.on('pageerror', (error) => errors.push(error.message));
  await page.route('**/api/**', async (route) => {
    const path = new URL(route.request().url()).pathname;
    if (!path.startsWith('/api/')) return route.continue();
    let body = [];
    if (path.endsWith('/csrf')) body = { headerName: 'X-XSRF-TOKEN', token: 'test' };
    else if (path.endsWith('/refresh'))
      return route.fulfill({ status: 401, json: { message: 'No session' } });
    else if (path.endsWith('/login')) body = { accessToken: 'test' };
    else if (path.endsWith('/me'))
      body = { username: 'admin', role: 'ADMIN', mustChangePassword: false };
    else if (path === '/api/pets')
      body = [
        { id: 1, name: 'Рекс', ownerName: 'Анна Смирнова', size: 'LARGE' },
        { id: 2, name: 'Муся', ownerName: 'Анна Смирнова', size: 'SMALL' },
      ];
    else if (path === '/api/enclosures')
      body = [
        { id: 1, number: 101, size: 'MEDIUM', active: true },
        { id: 2, number: 203, size: 'LARGE', active: true },
      ];
    else if (path === '/api/enclosures/available')
      body = [{ id: 2, number: 203, size: 'LARGE', active: true }];
    else if (path === '/api/owners' && route.request().method() === 'POST') {
      const input = route.request().postDataJSON();
      if (input.phone === '123') {
        return route.fulfill({
          status: 400,
          json: { message: 'Ошибка валидации', fields: { phone: 'Проверьте номер' } },
        });
      }
      ownerRequest = input;
      return route.fulfill({ status: 201, json: { id: 1, ...ownerRequest } });
    } else if (
      path === '/api/bookings' ||
      path === '/api/admin/users' ||
      path === '/api/admin/audit'
    )
      body = { content: [], page: { totalElements: 0, totalPages: 0 } };
    else if (path.endsWith('/summary'))
      body = {
        total: 0,
        active: 0,
        archived: 0,
        specialCare: 0,
        averagePrice: 0,
        byEnclosure: [],
        byStatus: {},
        byStage: {},
      };
    await route.fulfill({ json: body });
  });
  await page.clock.install();
  await page.goto('/');
  await page.getByLabel('Логин', { exact: true }).fill('admin');
  await page.getByLabel('Пароль', { exact: true }).fill('test-password');
  await page.getByRole('button', { name: 'Войти →' }).click();
  await expect(page.getByRole('heading', { name: 'Бронирования', exact: true })).toBeVisible();
  await page.getByLabel('Поиск', { exact: true }).fill('рекс');
  const filtered = page.waitForRequest(
    (request) => new URL(request.url()).searchParams.get('search') === 'рекс',
  );
  await page.getByRole('button', { name: 'Применить фильтры' }).click();
  await filtered;
  const reset = page.waitForRequest((request) => {
    const url = new URL(request.url());
    return (
      url.pathname === '/api/bookings' &&
      !url.searchParams.has('search') &&
      url.searchParams.get('page') === '0'
    );
  });
  await page.getByRole('button', { name: 'Сбросить фильтры' }).click();
  await reset;
  await expect(page.getByLabel('Поиск', { exact: true })).toHaveValue('');

  await page.getByRole('button', { name: '＋ Новая бронь' }).click();
  const booking = page.getByRole('dialog');
  await expect(booking).toBeVisible();
  await booking.getByLabel('Поиск питомца').fill('рекс');
  const pet = booking.getByRole('combobox', { name: 'Питомец', exact: true });
  await expect(pet.locator('option')).toHaveText([
    'Выберите питомца',
    'Рекс · Анна Смирнова · Большой',
  ]);
  await pet.selectOption('1');
  await booking.getByLabel('Дата заезда', { exact: true }).fill('15/01/2027');
  const availability = page.waitForRequest((request) =>
    request
      .url()
      .includes('/api/enclosures/available?petId=1&startDate=2027-01-15&endDate=2027-01-18'),
  );
  await booking.getByLabel('Дата выезда', { exact: true }).fill('18/01/2027');
  await availability;
  const enclosure = booking.getByRole('combobox', { name: 'Вольер', exact: true });
  await expect(enclosure.locator('option')).toHaveText(['Выберите вольер', '№203 · Большой']);
  await booking.getByLabel('Поиск вольера').fill('101');
  await expect(enclosure.locator('option')).toHaveText(['Поиск не нашёл вольеров']);
  await page.getByRole('button', { name: 'Закрыть', exact: true }).click();

  await page.locator('nav').getByRole('button', { name: 'Владельцы' }).click();
  await page.getByRole('button', { name: '＋ Добавить' }).click();
  const owner = page.getByRole('dialog');
  await owner.getByLabel('Имя', { exact: true }).fill('Ия');
  await owner.getByLabel('Фамилия', { exact: true }).fill('Ли');
  await owner.getByLabel('Логин владельца', { exact: true }).fill('iya');
  await owner.getByLabel('Телефон', { exact: true }).fill('123');
  await owner.getByRole('button', { name: 'Сохранить' }).click();
  await expect(owner.getByRole('alert')).toContainText('Телефон: Проверьте номер');
  await page.clock.fastForward(8001);
  await expect(owner.getByRole('alert')).toBeHidden();

  await owner.getByLabel('Телефон', { exact: true }).fill('89991234567');
  await owner.getByLabel('Телефон', { exact: true }).press('Tab');
  await expect(owner.getByLabel('Телефон', { exact: true })).toHaveValue('8 999 123-45-67');
  await owner.getByRole('button', { name: 'Сохранить' }).click();
  await expect(owner).toBeHidden();
  expect(ownerRequest).toEqual({ login: 'iya', fullName: 'Ия Ли', phone: '8 999 123-45-67' });
  for (const title of [
    'Владельцы',
    'Питомцы',
    'Вольеры',
    'Сотрудники',
    'Журнал событий',
    'Обзор отеля',
    'Импорт CSV',
  ]) {
    await page.locator('nav').getByRole('button', { name: title }).click();
    await expect(page.locator('main h1')).toBeVisible();
  }
  await page.locator('nav').getByRole('button', { name: 'Бронирования' }).click();
  await page.screenshot({ path: 'test-results/desktop.png', fullPage: true });
  await page.setViewportSize({ width: 390, height: 844 });
  await page.screenshot({ path: 'test-results/mobile.png', fullPage: true });
  expect(await page.evaluate(() => document.documentElement.scrollWidth <= window.innerWidth)).toBe(
    true,
  );
  expect(errors).toEqual([]);
});
