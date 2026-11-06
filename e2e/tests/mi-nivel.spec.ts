import { expect, test } from '@playwright/test';

test(
  'muestra nivel, puntos, lo que falta y beneficios',
  { tag: ['@PIL-14', '@CA-01'] },
  async ({ page }) => {
    await page.goto('/');
    await page.getByLabel('Número de participante').fill('3');
    await page.getByRole('button', { name: 'Consultar' }).click();

    await expect(page).toHaveURL(/\/mi-nivel\/3$/);
    await expect(page.getByTestId('nivel')).toHaveText('Plata');
    await expect(page.getByTestId('puntos')).toHaveText('4.999');
    await expect(page.getByTestId('siguiente')).toHaveText('Te faltan 1 punto para Oro.');
    await expect(page.getByTestId('beneficios')).toContainText('Envío gratuito en los canjes');
    await expect(page.locator('.niveles .actual')).toContainText('Tu nivel');
  },
);

test(
  'un participante dado de baja ve que no tiene nivel',
  { tag: ['@PIL-14', '@CA-02'] },
  async ({ page }) => {
    await page.goto('/mi-nivel/7');
    await expect(page.getByTestId('sin-nivel')).toContainText('no tiene nivel');
    await expect(page.getByTestId('resumen')).toHaveCount(0);
  },
);

test('en Oro se indica el nivel máximo', { tag: ['@PIL-14', '@CA-03'] }, async ({ page }) => {
  await page.goto('/mi-nivel/4');
  await expect(page.getByTestId('nivel')).toHaveText('Oro');
  await expect(page.getByTestId('siguiente')).toHaveText(
    'Has alcanzado el nivel máximo del programa.',
  );
});
