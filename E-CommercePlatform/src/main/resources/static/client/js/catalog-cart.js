(() => {
    const grid = document.querySelector('.catalog-grid');
    if (!grid) return;
    const feedback = document.getElementById('cart-feedback');
    let timer;
    // Serialize updates so a slower response cannot overwrite a newer cart count.
    let pending = Promise.resolve();

    function notify(message, failed = false) {
        clearTimeout(timer);
        feedback.classList.toggle('failed', failed);
        feedback.textContent = message;
        timer = setTimeout(() => { feedback.textContent = ''; }, 4000);
    }

    grid.addEventListener('submit', event => {
        const form = event.target;
        if (!form.matches('.catalog-cart')) return;
        event.preventDefault();
        const button = form.querySelector('button');
        if (button.disabled) return;
        const data = new FormData(form);
        data.set('quick', 'true');
        const label = button.lastElementChild;
        const original = label.textContent;
        button.setAttribute('aria-busy', 'true');
        button.disabled = true;
        label.textContent = 'Đang thêm…';
        pending = pending.then(() => add(form, data)).finally(() => {
            label.textContent = original;
            button.disabled = false;
            button.removeAttribute('aria-busy');
        });
    });

    async function add(form, data) {
        try {
            const response = await fetch(form.action, {
                method: 'POST', body: new URLSearchParams(data), headers: {Accept: 'application/json'}
            });
            if (response.status === 401) {
                location.assign('/auth/login');
                return;
            }
            const result = await response.json();
            if (!response.ok || !Number.isInteger(result.count)) {
                notify(result.error || 'Không thể thêm sản phẩm vào giỏ hàng.', true);
                return;
            }
            document.querySelectorAll('.cart-counter').forEach(node => { node.textContent = result.count; });
            notify('Đã thêm sản phẩm vào giỏ hàng.');
        } catch {
            notify('Không thể xác nhận thay đổi. Vui lòng kiểm tra giỏ hàng.', true);
        }
    }
})();
