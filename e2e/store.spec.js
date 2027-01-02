const { test, expect } = require('@playwright/test')
const { login, monitor } = require('./helpers')

async function fetchOtp(email, exclude) {
  const base = process.env.MAILPIT_API_URL.replace(/\/$/, '')
  let code, messageId
  for (let i=0;i<15&&!code;i++) {
    const result = await (await fetch(base+'/api/v1/messages')).json()
    const message = (result.messages||[]).find(m=>(m.To||[]).some(x=>x.Address===email) && (!exclude || m.ID !== exclude))
    if(message) {
      messageId=message.ID
      const body=await (await fetch(base+'/api/v1/message/'+message.ID)).json()
      code=(body.Text||'').match(/mã|Mã/) && (body.Text||'').match(/\b[0-9]{6}\b/)?.[0]
    }
    if(!code)await new Promise(r=>setTimeout(r,500))
  }
  expect(code).toBeTruthy()
  return {code,messageId}
}

test.beforeEach(async ({ context }) => monitor(context))

test('Register, sign in, check access and sign out', async ({ page }) => {
  test.skip(!process.env.MAILPIT_API_URL, 'OTP E2E requires local Mailpit and MAIL_ENABLED=true');
  const email = 'shopper-e2e-' + Date.now() + '@example.invalid'
  await page.goto('/auth/register')
  await page.fill('#fullName', 'Nguyen Minh An')
  await page.fill('#email', email)
  await page.fill('#password', 'TestPcGear@123')
  await page.fill('#confirmPassword', 'TestPcGear@123')
  await page.click('.register-form button[type=submit]')
  await expect(page).toHaveURL(/\/auth\/verify-email/)
  const initial = await fetchOtp(email)
  const code = initial.code
  await page.fill('#code',code)
  await page.locator('form').first().locator('button').click()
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
  await page.goto('/auth/forgot-password')
  await page.fill('#email',email)
  await page.locator('form').first().locator('button').click()
  await expect(page).toHaveURL(/auth\/reset-password/)
  const recovery = await fetchOtp(email, initial.messageId)
  await page.fill('#code',recovery.code)
  await page.fill('#password','UpdatedTest@123')
  await page.fill('#confirmPassword','UpdatedTest@123')
  await page.locator('form').first().locator('button').click()
  await expect(page).toHaveURL(/auth\/login/)
  await page.fill('#email',email)
  await page.fill('#password','TestPcGear@123')
  await page.click('.login-form button[type=submit]')
  await expect(page).toHaveURL(/login\?error/)
  await page.fill('#email',email)
  await page.fill('#password','UpdatedTest@123')
  await page.click('.login-form button[type=submit]')
  await expect(page.locator('#accountDropdown .user-name')).toHaveText('Nguyen Minh An')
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
