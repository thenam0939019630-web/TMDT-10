const { expect, test } = require('@playwright/test')

async function login(page, role = 'customer') {
  const admin = role === 'admin'
  await page.goto('/auth/login')
  await page.fill('#email', admin ? 'admin@pcgear.vn' : 'khach1@pcgear.vn')
  await page.fill('#password', admin ? 'Admin@123' : 'User@123')
  await page.click('.login-form button[type=submit]')
  await expect(page).toHaveURL(admin ? /\/admin\/dashboard/ : /\/products/)
  return page
}

function monitor(context) {
  context.on('page', page => {
    page.on('pageerror', error => expect.soft(error.message, 'Uncaught browser error').toBe(''))
    page.on('console', msg => {
      if (msg.type() === 'error') console.warn('Browser:', msg.location().url.split('?')[0], msg.text().slice(0, 180))
    })
  })
  context.on('response', res => {
    if (res.url().startsWith('http://127.0.0.1:' + (process.env.SERVER_PORT || 8080) + '/')) {
      expect.soft(res.status(), new URL(res.url()).pathname).toBeLessThan(500)
    }
  })
}

module.exports = { login, monitor }
