// Execute the actual checkout script against a minimal DOM, with controlled HTTP timing.
// Run: node src/test/js/phase6-ui.test.cjs
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const path = require('node:path');
const html = fs.readFileSync(path.join(__dirname, '../../main/resources/templates/client/checkout.html'), 'utf8');
const script = html.match(/<script>([\s\S]*?)<\/script>/)[1];
const ids = ['orderSummary', 'couponInput', 'appliedCouponCode', 'btnApplyCoupon', 'btnRemoveCoupon',
    'couponFeedback', 'discountRow', 'discountCodeBadge', 'summaryDiscount', 'summaryFinalTotal', 'checkoutForm','checkoutToken','quoteToken'];
const elements = Object.fromEntries(ids.map(id => [id, {
    value: '', textContent: '', className: '', style: {}, dataset: { subtotal: '100000' }, events: {},
    addEventListener(name, callback) { this.events[name] = callback; }, focus() { this.focused = true; }
}]));
elements.checkoutToken.value='test-nonce'; elements.quoteToken.value='base-quote';
const requests = [];
const context = {
    document: {
        getElementById: id => elements[id], querySelectorAll: () => [],
        querySelector: selector => ({ getAttribute: () => selector.includes('_csrf_header') ? 'X-CSRF-TOKEN' : 'test-token' })
    },
    fetch: (url, options) => new Promise(resolve => requests.push({ url, options, resolve }))
};
vm.runInNewContext(script, context);
const flush = () => new Promise(resolve => setImmediate(resolve));
const input = code => { elements.couponInput.value = code; elements.couponInput.events.input(); };
const submitBlocked = () => {
    let blocked = false;
    elements.checkoutForm.events.submit({ preventDefault: () => { blocked = true; } });
    return blocked;
};
const respond = (index, code, valid = true) => requests[index].resolve({
    ok: true, json: async () => ({ valid, code, quoteToken:'signed-'+code, discountAmount: 10000, finalPrice: 90000 })
});
(async () => {
    assert.equal(submitBlocked(), false, 'Checkout without coupon stays available');
    input('FIRST');
    assert.equal(submitBlocked(), true, 'Typed but unapplied code blocks submission');
    elements.btnApplyCoupon.events.click();
    assert.equal(requests[0].options.headers['X-CSRF-TOKEN'], 'test-token');
    assert.equal(requests[0].options.body, 'couponCode=FIRST&checkoutToken=test-nonce&baseQuote=base-quote');
    respond(0, 'FIRST'); await flush();
    assert.equal(elements.appliedCouponCode.value, 'FIRST');
    assert.equal(elements.quoteToken.value,'signed-FIRST');
    assert.equal(submitBlocked(), false);
    input('SECOND');
    assert.equal(elements.appliedCouponCode.value, '');
    assert.equal(elements.discountRow.style.display, 'none');
    assert.equal(submitBlocked(), true, 'Edited code cannot submit previous coupon');
    elements.btnApplyCoupon.events.click();
    input('THIRD');
    elements.btnApplyCoupon.events.click();
    respond(2, 'THIRD'); await flush();
    respond(1, 'SECOND'); await flush();
    assert.equal(elements.appliedCouponCode.value, 'THIRD', 'Older response cannot replace latest coupon');
    elements.btnApplyCoupon.events.click();
    elements.btnRemoveCoupon.events.click();
    respond(3, 'THIRD'); await flush();
    assert.equal(elements.appliedCouponCode.value, '', 'Removed coupon stays removed after pending response');
    assert.equal(submitBlocked(), false);
    assert.equal(elements.quoteToken.value,'base-quote');
    console.log('PASS: checkout coupon input, submit, CSRF, remove, and stale response checks');
})().catch(error => { console.error(error); process.exitCode = 1; });
