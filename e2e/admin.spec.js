const { test, expect } = require('@playwright/test')
const { login, monitor } = require('./helpers')

test.beforeEach(async ({ context }) => monitor(context))
test.beforeEach(async ({ page }) => { await login(page, 'admin') })

test('Dashboard and Excel export', async ({ page }) => {
  const download = page.waitForEvent('download')
  await page.click('button[onclick="exportExcel()"]')
  const file = await download
  expect(file.suggestedFilename()).toMatch(/^ThongKe_.*\.xlsx$/)
  const data = require('node:fs').readFileSync(await file.path())
  expect(data.includes(Buffer.from('xl/worksheets/sheet1.xml'))).toBeTruthy()
})

test('Create brand, category and product', async ({ page }) => {
  for (const group of ['brands', 'categories']) {
    await page.goto('/admin/' + group + '/create')
    await page.fill('[name=name]', 'PCGear E2E ' + group)
    await page.fill('[name=slug]', 'pcgear-e2e-' + group)
    if (group === 'categories') await page.fill('[name=code]', 'E2ETEST')
    await page.selectOption('[name=isActive]', 'true')
    await page.click('form[action="/admin/' + group + '"] button[type=submit]')
    await expect(page).toHaveURL(new RegExp('/admin/' + group + '$'))
  }
  await page.goto('/admin/products/create')
  await page.fill('[name=name]', 'PCGear E2E Monitor')
  await page.fill('[name=sku]', 'E2E-MONITOR')
  for (const [key, group] of [['category', 'categories'], ['brand', 'brands']]) {
    const select = page.locator('select[name=' + key + ']')
    const option = select.locator('option').filter({ hasText: 'PCGear E2E ' + group })
    await select.selectOption(await option.getAttribute('value'))
  }
  await page.fill('[name=price]', '500000')
  await page.fill('[name=stockQuantity]', '5')
  await page.selectOption('[name=isActive]', 'true')
  await page.click('#form-create-product button[type=submit]')
  await expect(page).toHaveURL(/\/admin\/products$/)
  await page.fill('[name=keyword]', 'PCGear E2E Monitor')
  await page.press('[name=keyword]', 'Enter')
  await expect(page.locator('tbody')).toContainText('PCGear E2E Monitor')
})

test('Lock and unlock customer', async ({ page }) => {
  await page.goto('/admin/users')
  const row = page.locator('tr').filter({ hasText: 'khach3@pcgear.vn' })
  await row.locator('input[name=reason]').fill('E2E lock')
  await row.getByText('Khóa tài khoản').click()
  await expect(row).toContainText('Đã khóa')
  await row.locator('input[name=reason]').fill('E2E unlock')
  await row.getByText('Mở khóa').click()
  await expect(row).toContainText('Đang hoạt động')
})

test('Advance COD order to packing', async ({ page }) => {
  await page.goto('/admin/orders')
  const row = page.locator('tr').filter({ hasText: 'PCG-2026-0005' })
  await row.getByText('Đang xử lý').click()
  await expect(row).toContainText('Đang đóng gói')
})
