const { test, expect } = require('@playwright/test')
const { login, monitor } = require('./helpers')

test.beforeEach(async ({ context }) => monitor(context))

test('Detect socket mismatch, save AM5 build and add all parts to cart', async ({ page }) => {
  await login(page)
  await page.goto('/pc-builder')
  async function choose(slot, name) {
    const select = page.locator('select[data-slot="' + slot + '"]')
    const item = select.locator('option').filter({ hasText: name })
    await select.selectOption(await item.getAttribute('value'))
  }

  await choose('CPU', 'Ryzen 5 7600')
  await choose('MAINBOARD', 'B760M-Plus')
  await expect(page.locator('#compatBanner')).toHaveClass(/err/)
  await expect(page.locator('#issuesList')).toContainText(/socket/i)

  for (const [slot, name] of Object.entries({
    MAINBOARD: 'B650M AORUS',
    RAM: 'Trident Z5 Neo',
    GPU: 'RTX 4070 Super',
    SSD: 'Samsung 980 PRO',
    PSU: 'RM750e',
    CASE: 'H5 Flow',
    COOLER: 'Peerless Assassin'
  })) await choose(slot, name)

  await expect(page.locator('#selectedCountDisplay')).toHaveText('8')
  await expect(page.locator('#compatBanner')).toHaveClass(/\bok\b/)
  await page.fill('#buildNameInput', 'PCGear AM5 E2E')
  await page.click('#btnSaveBuild')
  await expect(page.locator('#builderToast')).toHaveClass(/success/)
  const added = page.waitForResponse(r => r.url().endsWith('/pc-builder/add-to-cart'))
  await page.click('#btnAddBuildToCart')
  expect((await added).ok()).toBeTruthy()
  await page.goto('/cart')
  await expect(page.locator('.cart-item')).toHaveCount(8)
  await expect(page.locator('.cart-items')).toContainText('Ryzen 5 7600')
  page.once('dialog', dialog => dialog.accept())
  await page.click('.btn-clear')
  await expect(page.locator('.cart-item')).toHaveCount(0)
  await page.goto('/pc-builder/my-builds')
  await expect(page.locator('body')).toContainText('PCGear AM5 E2E')
})
