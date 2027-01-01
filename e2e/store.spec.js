const { test, expect } = require('@playwright/test')
const { login, monitor } = require('./helpers')

test.beforeEach(async ({ context }) => monitor(context))

test('Register, sign in, check access and sign out', async ({ page }) => {
  const email = 'shopper-e2e@example.com'
  await page.goto('/auth/register')
  await page.fill('#fullName', 'Nguyen Minh An')
  await page.fill('#email', email)
  await page.fill('#password', 'TestPcGear@123')
  await page.fill('#confirmPassword', 'TestPcGear@123')
  await page.click('.register-form button[type=submit]')
  await expect(page).toHaveURL(/\/auth\/login/)
  await page.fill('#email', email)
  await page.fill('#password', 'TestPcGear@123')
  await page.click('.login-form button[type=submit]')
  await expect(page.locator('#accountDropdown .user-name')).toHaveText('Nguyen Minh An')
  expect((await page.goto('/admin/dashboard')).status()).toBe(403)
  await page.goto('/products')
  await page.locator('.user-btn').hover()
  await page.locator('#accountDropdown .logout').click()
  await expect(page).toHaveURL(/login\?logout/)
  await page.goto('/orders')
  await expect(page).toHaveURL(/auth\/login/)
})

for (const [width, height] of [[390, 844], [768, 1024], [1440, 900]]) {
  test('Store navigation at ' + width, async ({ page }) => {
    await page.setViewportSize({ width, height })
    for (const path of ['/', '/products', '/products/1', '/pc-builder']) {
      expect((await page.goto(path)).ok(), path).toBeTruthy()
      await page.evaluate(() => document.fonts.ready)
      const overflow = await page.evaluate(() => document.documentElement.scrollWidth - innerWidth)
      expect.soft(overflow, path).toBeLessThanOrEqual(1)
    }
    if (width === 390) {
      await page.click('#mobileMenuToggle')
      await expect(page.locator('#mobileNavDrawer')).toHaveAttribute('aria-hidden', 'false')
      await page.click('#mobileMenuClose')
      await expect(page.locator('#mobileNavDrawer')).toHaveAttribute('aria-hidden', 'true')
    }
  })
}

test('Two-way live chat without reloading', async ({ browser, page }) => {
  await login(page, 'admin')
  await page.goto('/admin/messages')
  await page.locator('.user-item').filter({ hasText: 'Nguyễn Minh Khoa' }).click()
  const buyer = await browser.newPage({ baseURL: page.url() })
  try {
    await login(buyer)
    await buyer.goto('/')
    await buyer.click('.support-launcher')
    await buyer.click('.admin-theme-btn')
    await buyer.waitForFunction(() => typeof isChatConnected !== 'undefined' && isChatConnected)
    const text = 'PCGear E2E question ' + Date.now()
    const reply = 'Reply to ' + text
    await buyer.fill('#adminInput', text)
    await buyer.press('#adminInput', 'Enter')
    await expect(page.locator('#chatContainer')).toContainText(text)
    await page.fill('#messageInput', reply)
    await page.click('#btnSendMessage')
    await expect(buyer.locator('#adminChatBox')).toContainText(reply)
  } finally {
    await buyer.close()
  }
})
