import { expect, Page, test } from '@playwright/test';

async function openExercise(page: Page, argument: string): Promise<void> {
  await page.goto('/deduccion?input=' + encodeURIComponent(argument));
  await expect(page.getByRole('heading', { name: 'Deducción natural' })).toBeVisible();
}

function line(page: Page, n: number) {
  return {
    formula: page.getByLabel(`Enunciado de la línea ${n}`),
    rule: page.getByLabel(`Regla de la línea ${n}`),
  };
}

test('a student writes a proof by hand and the engine accepts it', async ({ page }) => {
  await openExercise(page, 'P → Q, P ∴ Q');
  const rows: [string, string][] = [
    ['P → Q', 'P'],
    ['P', 'P'],
    ['Q', 'E→ 1, 2'],
  ];
  for (const [i, [formula, rule]] of rows.entries()) {
    await page.getByRole('button', { name: 'Añadir línea' }).click();
    await line(page, i + 1).formula.fill(formula);
    await line(page, i + 1).rule.fill(rule);
  }
  await page.getByRole('button', { name: 'Comprobar' }).click();

  await expect(page.getByText('La demostración es correcta.')).toBeVisible();
});

test('a wrong line gets the reason and the proof is not accepted', async ({ page }) => {
  await openExercise(page, 'P → Q, Q ∴ P');
  const rows: [string, string][] = [
    ['P → Q', 'P'],
    ['Q', 'P'],
    ['P', 'E→ 1, 2'],
  ];
  for (const [i, [formula, rule]] of rows.entries()) {
    await page.getByRole('button', { name: 'Añadir línea' }).click();
    await line(page, i + 1).formula.fill(formula);
    await line(page, i + 1).rule.fill(rule);
  }
  await page.getByRole('button', { name: 'Comprobar' }).click();

  await expect(page.getByText('La demostración no es correcta.')).toBeVisible();
  await expect(page.locator('table.proof tbody tr').nth(2)).toHaveClass(/bad/);
});

test('following the level-3 hints finishes a proof with a subproof', async ({ page }) => {
  await openExercise(page, 'P → Q, Q → R ∴ P → R');
  for (let i = 0; i < 8; i++) {
    await page.getByRole('button', { name: '3 · líneas' }).click();
    const add = page.getByRole('button', { name: 'Añadir esta línea' });
    await add.waitFor();
    await add.click();
    await page.getByRole('button', { name: 'Comprobar' }).click();
    if (await page.getByText('La demostración es correcta.').isVisible()) break;
  }

  await expect(page.getByText('La demostración es correcta.')).toBeVisible();
  await expect(page.locator('.bars').filter({ hasText: '|' }).first()).toBeVisible();
});
