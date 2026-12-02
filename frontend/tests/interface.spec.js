import { test, expect } from '@playwright/test';

test('login, navigation, booking dialog and mobile layout', async ({ page }) => {
  const errors = [];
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
    else if (path === '/api/bookings' || path === '/api/admin/users' || path === '/api/admin/audit')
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
  await page.goto('/');
  await page.getByLabel('Логин', { exact: true }).fill('admin');
  await page.getByLabel('Пароль', { exact: true }).fill('test-password');
  await page.getByRole('button', { name: 'Войти →' }).click();
  await expect(page.getByRole('heading', { name: 'Бронирования', exact: true })).toBeVisible();
  await page.getByRole('button', { name: '＋ Новая бронь' }).click();
  await expect(page.getByRole('dialog')).toBeVisible();
  await page.getByRole('button', { name: 'Закрыть', exact: true }).click();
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
