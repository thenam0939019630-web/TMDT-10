const { test, expect } = require('@playwright/test')
const { login } = require('./helpers')
const { randomUUID } = require('node:crypto')

// The test records manual decisions only against a disposable catalog with dummy details.
test('VietQR checkout, admin reconciliation and refund', async ({browser, page, baseURL}) => {
  test.skip(!/^PCGearBankQA\d+$/.test(process.env.PCGEAR_TEST_CATALOG || '') ||
    !process.env.DB_URL?.includes('databaseName='+process.env.PCGEAR_TEST_CATALOG+';') ||
    process.env.BANK_CODE !== '999999' || process.env.BANK_ACCOUNT_NUMBER !== '0000000000',
    'Requires a disposable bank QA catalog and mock beneficiary')
  const admin = await browser.newPage({baseURL})
  const errors = []
  for (const tab of [admin,page]) {
    tab.on('pageerror',error=>errors.push(error.message))
    tab.on('response',res=>{ if(res.status()>=500 && res.url().startsWith(baseURL)) errors.push(res.url()) })
  }
  try {
    await login(page)
    await page.goto('/products')
    await page.fill('#searchFilter','RTX 4070 Super')
    await page.click('#catalogFilters button.filter-submit-btn')
    await page.locator('.product-grid .product-card a.product-link').first().click()
    await page.click('.add-to-cart-form button[type=submit]')
    await page.goto('/cart/checkout')
    await page.fill('#address','QA address - test data only')
    await page.fill('#phone','0900000000')
    await expect(page.locator('input[name=paymentMethod]')).toHaveCount(2)
    await expect(page.locator('input[value=MOMO],input[value=MOMO_PERSONAL],input[value=SIMULATED]')).toHaveCount(0)
    await page.check('input[value=BANK_TRANSFER]')
    await page.fill('#couponInput','PCGEAR10')
    await page.click('#btnApplyCoupon')
    await expect(page.locator('#appliedCouponCode')).toHaveValue('PCGEAR10')
    const expectedAmount=await page.locator('#summaryFinalTotal').count() ? (await page.locator('#summaryFinalTotal').innerText()).replace(/\D/g,'') : null
    await page.click('#checkoutForm button[type=submit]')
    await expect(page).toHaveURL(/payment\/bank-transfer\/\d+$/)
    const id = page.url().split('/').pop()
    if(expectedAmount) expect((await page.locator('.amount').innerText()).replace(/\D/g,'')).toBe(expectedAmount)
    else await expect(page.locator('.amount')).toHaveText(/[0-9]/)
    await expect(page.locator('dl')).toContainText('PCGEAR'+id)
    await expect(page.locator('dl')).toContainText('QA TEST ONLY')
    await expect.poll(()=>page.locator('#qr').evaluate(el=>el.naturalWidth)).toBe(512)
    for (const width of [1440,375]) {
      await page.setViewportSize({width,height:812})
      expect(await page.evaluate(()=>document.documentElement.scrollWidth<=innerWidth)).toBeTruthy()
      if(process.env.PCGEAR_SCREENSHOTS)await page.screenshot({path:'test-results/bank-'+width+'.png',fullPage:true})
    }
    const download=page.waitForEvent('download')
    await page.click('#download')
    expect((await download).suggestedFilename()).toBe('PCGEAR'+id+'.png')
    await page.route('**/bank-transfer/*/qr',route=>route.abort())
    await page.reload()
    await expect(page.locator('#fallback')).toBeVisible()
    await expect(page.locator('dl')).toContainText('0000000000')
    await page.click('.report')
    await expect(page.locator('.status')).toHaveText('Chờ xác nhận chuyển khoản')
    await expect(page.locator('#qr')).toHaveCount(0)
    await login(admin,'admin')
    const detail='/admin/orders/detail/'+id
    async function confirm(label) {
      await admin.goto(detail)
      await admin.getByRole('button',{name:label}).click()
      await expect(admin.locator('#bankReview')).toContainText('PCGEAR'+id)
      await admin.fill('#bankReview input[name=reference]',randomUUID())
      await admin.fill('#bankReview textarea','QA only')
      await admin.click('#bankReview button[type=submit]')
      await expect(admin.locator('.alert-success')).toContainText('Đã ghi nhận')
    }
    await confirm('Xác nhận đã nhận tiền')
    await page.reload()
    await expect(page.locator('.status')).toHaveText('Đã thanh toán')
    await page.goto('/orders')
    page.once('dialog',dialog=>dialog.accept('QA cancellation'))
    await page.locator('.order-card').filter({has:page.locator('a[href="/payment/bank-transfer/'+id+'"]')}).locator('.btn-cancel').click()
    await expect(page.locator('body')).toContainText('Chờ hoàn tiền')
    await confirm('Xác nhận đã hoàn tiền')
    await page.goto('/payment/bank-transfer/'+id)
    await expect(page.locator('.status')).toHaveText('Đã hoàn tiền')
    expect(errors).toEqual([])
  } finally { await admin.close() }
})
