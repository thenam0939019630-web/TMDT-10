(function () {
    const root = document.getElementById('pc-builder-app');
    if (!root) return;

    const isAuthenticated = root.dataset.authenticated === 'true';
    let currentBuildId = root.dataset.buildId ? parseInt(root.dataset.buildId, 10) : null;

    const csrfToken = document.querySelector('meta[name="_csrf"]')?.getAttribute('content');
    const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content');

    const selects = Array.from(document.querySelectorAll('.slot-select'));
    const qtyInputs = Array.from(document.querySelectorAll('.slot-qty-input'));
    const clearButtons = Array.from(document.querySelectorAll('.btn-clear-slot'));

    const compatBanner = document.getElementById('compatBanner');
    const compatIcon = document.getElementById('compatIcon');
    const compatText = document.getElementById('compatText');
    const issuesList = document.getElementById('issuesList');
    const metricWattage = document.getElementById('metricWattage');
    const metricRecommendedPsu = document.getElementById('metricRecommendedPsu');
    const totalPriceEl = document.getElementById('totalPriceDisplay');
    const selectedCountEl = document.getElementById('selectedCountDisplay');
    const toastEl = document.getElementById('builderToast');

    const saveBtn = document.getElementById('btnSaveBuild');
    const addToCartBtn = document.getElementById('btnAddBuildToCart');
    const resetBtn = document.getElementById('btnResetBuild');
    const buildNameInput = document.getElementById('buildNameInput');
    const buildPurposeInput = document.getElementById('buildPurposeInput');

    function formatVnd(value) {
        const num = Number(value || 0);
        return num.toLocaleString('en-US', { maximumFractionDigits: 0 }) + 'đ';
    }

    function buildHeaders() {
        const headers = { 'Content-Type': 'application/json', 'Accept': 'application/json' };
        if (csrfToken && csrfHeader) {
            headers[csrfHeader] = csrfToken;
        }
        return headers;
    }

    function showToast(type, message) {
        if (!toastEl) return;
        toastEl.className = 'builder-toast ' + type;
        toastEl.textContent = message;
    }

    function clearToast() {
        if (!toastEl) return;
        toastEl.className = 'builder-toast';
        toastEl.textContent = '';
    }

    function collectSelections() {
        const items = [];
        selects.forEach(select => {
            const slot = select.dataset.slot;
            const productId = select.value ? parseInt(select.value, 10) : null;
            if (!productId) return;
            const qtyInput = document.querySelector(`.slot-qty-input[data-slot="${slot}"]`);
            let qty = 1;
            if (qtyInput) {
                qty = parseInt(qtyInput.value, 10);
                if (isNaN(qty) || qty < 1) qty = 1;
                if (qty > 10) qty = 10;
                qtyInput.value = String(qty);
            }
            items.push({ slotType: slot, productId: productId, quantity: qty });
        });
        return items;
    }

    function updateSlotPreviews() {
        selects.forEach(select => {
            const slot = select.dataset.slot;
            const card = document.querySelector(`.slot-card[data-slot="${slot}"]`);
            const preview = document.querySelector(`.slot-selected-preview[data-slot="${slot}"]`);
            const option = select.selectedOptions[0];
            if (!preview || !card) return;

            if (!select.value || !option) {
                card.classList.remove('has-selection');
                preview.classList.remove('visible');
                return;
            }

            card.classList.add('has-selection');
            preview.classList.add('visible');

            const qtyInput = document.querySelector(`.slot-qty-input[data-slot="${slot}"]`);
            const qty = qtyInput ? Math.max(1, parseInt(qtyInput.value, 10) || 1) : 1;
            const unitPrice = Number(option.dataset.price || 0);
            const specs = option.dataset.specs || '';
            const stock = option.dataset.stock || '0';

            const specsEl = preview.querySelector('.slot-preview-specs');
            const linkEl = preview.querySelector('.slot-preview-link');
            const priceEl = preview.querySelector('.slot-preview-price');

            if (specsEl) {
                specsEl.textContent = (specs ? specs + ' • ' : '') + 'Tồn kho: ' + stock;
            }
            if (linkEl) {
                linkEl.setAttribute('href', '/products/' + encodeURIComponent(select.value));
            }
            if (priceEl) {
                priceEl.textContent = formatVnd(unitPrice * qty);
            }
        });
    }

    function clearSlotHighlights() {
        document.querySelectorAll('.slot-card').forEach(card => {
            card.classList.remove('slot-error', 'slot-warning');
        });
    }

    function renderCompatibility(data) {
        clearSlotHighlights();
        if (issuesList) {
            issuesList.textContent = '';
        }

        const items = Array.isArray(data.items) ? data.items : [];
        const errors = Array.isArray(data.errors) ? data.errors : [];
        const warnings = Array.isArray(data.warnings) ? data.warnings : [];

        if (selectedCountEl) selectedCountEl.textContent = String(items.length);
        if (totalPriceEl) totalPriceEl.textContent = formatVnd(data.totalPrice || 0);
        if (metricWattage) metricWattage.textContent = (data.estimatedWattage || 0) + ' W';
        if (metricRecommendedPsu) metricRecommendedPsu.textContent = (data.recommendedPsuWattage || 0) + ' W';

        if (items.length === 0) {
            compatBanner.className = 'compat-banner neutral';
            compatIcon.textContent = 'info';
            compatText.textContent = 'Chọn linh kiện để kiểm tra độ tương thích của cấu hình.';
            return;
        }

        if (errors.length > 0) {
            compatBanner.className = 'compat-banner err';
            compatIcon.textContent = 'error';
            compatText.textContent = 'Phát hiện ' + errors.length + ' lỗi không tương thích! Vui lòng điều chỉnh linh kiện đánh dấu đỏ.';
        } else if (warnings.length > 0) {
            compatBanner.className = 'compat-banner warn';
            compatIcon.textContent = 'warning';
            compatText.textContent = 'Có ' + warnings.length + ' lưu ý cần cân nhắc.';
        } else if (items.length === 1) {
            compatBanner.className = 'compat-banner neutral';
            compatIcon.textContent = 'info';
            compatText.textContent = 'Chọn thêm linh kiện để kiểm tra độ tương thích.';
        } else {
            compatBanner.className = 'compat-banner ok';
            compatIcon.textContent = 'check_circle';
            compatText.textContent = 'Chưa phát hiện xung đột giữa các linh kiện đã chọn.';
        }

        errors.forEach(issue => {
            const li = document.createElement('li');
            li.className = 'issue-item error';
            li.textContent = '[Lỗi] ' + (issue.message || '');
            issuesList.appendChild(li);
            (issue.slots || []).forEach(slot => {
                document.querySelector(`.slot-card[data-slot="${slot}"]`)?.classList.add('slot-error');
            });
        });

        warnings.forEach(issue => {
            const li = document.createElement('li');
            li.className = 'issue-item warning';
            li.textContent = '[Lưu ý] ' + (issue.message || '');
            issuesList.appendChild(li);
            (issue.slots || []).forEach(slot => {
                const card = document.querySelector(`.slot-card[data-slot="${slot}"]`);
                if (card && !card.classList.contains('slot-error')) {
                    card.classList.add('slot-warning');
                }
            });
        });
    }

    let compatibilityRequest = 0;
    async function refreshCompatibility() {
        const requestId = ++compatibilityRequest;
        updateSlotPreviews();
        const items = collectSelections();
        if (items.length === 0) {
            renderCompatibility({ items: [], errors: [], warnings: [], totalPrice: 0, estimatedWattage: 0, recommendedPsuWattage: 0 });
            return;
        }
        try {
            const resp = await fetch('/pc-builder/check-compatibility', {
                method: 'POST',
                headers: buildHeaders(),
                body: JSON.stringify({ items })
            });
            const data = await resp.json();
            if (requestId !== compatibilityRequest) return;
            if (!resp.ok) {
                showToast('error', data.error || 'Không thể kiểm tra tương thích');
                return;
            }
            renderCompatibility(data);
        } catch (err) {
            if (requestId !== compatibilityRequest) return;
            showToast('error', 'Lỗi kết nối khi kiểm tra tương thích');
        }
    }

    selects.forEach(select => {
        select.addEventListener('change', () => {
            clearToast();
            refreshCompatibility();
        });
    });

    qtyInputs.forEach(input => {
        input.addEventListener('change', () => {
            clearToast();
            refreshCompatibility();
        });
    });

    clearButtons.forEach(btn => {
        btn.addEventListener('click', () => {
            const slot = btn.dataset.slot;
            const select = document.querySelector(`.slot-select[data-slot="${slot}"]`);
            const qtyInput = document.querySelector(`.slot-qty-input[data-slot="${slot}"]`);
            if (select) select.value = '';
            if (qtyInput) qtyInput.value = '1';
            clearToast();
            refreshCompatibility();
        });
    });

    if (resetBtn) {
        resetBtn.addEventListener('click', () => {
            selects.forEach(s => { s.value = ''; });
            qtyInputs.forEach(q => { q.value = '1'; });
            currentBuildId = null;
            if (buildNameInput) buildNameInput.value = '';
            if (buildPurposeInput) buildPurposeInput.value = '';
            clearToast();
            refreshCompatibility();
        });
    }

    if (saveBtn) {
        saveBtn.addEventListener('click', async () => {
            clearToast();
            if (!isAuthenticated) {
                window.location.href = '/auth/login';
                return;
            }
            const items = collectSelections();
            if (items.length === 0) {
                showToast('error', 'Vui lòng chọn ít nhất 1 linh kiện trước khi lưu cấu hình.');
                return;
            }
            const name = buildNameInput ? buildNameInput.value.trim() : '';
            if (!name) {
                showToast('error', 'Vui lòng nhập tên cấu hình PC.');
                buildNameInput?.focus();
                return;
            }
            const purpose = buildPurposeInput ? buildPurposeInput.value.trim() : '';
            try {
                const resp = await fetch('/pc-builder/save', {
                    method: 'POST',
                    headers: buildHeaders(),
                    body: JSON.stringify({
                        buildId: currentBuildId,
                        name: name,
                        purpose: purpose,
                        items: items
                    })
                });
                if (resp.status === 401) {
                    window.location.href = '/auth/login';
                    return;
                }
                const data = await resp.json();
                if (!resp.ok || !data.success) {
                    showToast('error', data.error || 'Không thể lưu cấu hình PC.');
                    return;
                }
                currentBuildId = data.buildId;
                showToast('success', data.message || 'Đã lưu cấu hình PC thành công!');
            } catch (err) {
                showToast('error', 'Lỗi kết nối khi lưu cấu hình PC.');
            }
        });
    }

    if (addToCartBtn) {
        addToCartBtn.addEventListener('click', async () => {
            clearToast();
            if (!isAuthenticated) {
                window.location.href = '/auth/login';
                return;
            }
            const items = collectSelections();
            if (items.length === 0) {
                showToast('error', 'Vui lòng chọn ít nhất 1 linh kiện trước khi thêm vào giỏ hàng.');
                return;
            }
            try {
                const resp = await fetch('/pc-builder/add-to-cart', {
                    method: 'POST',
                    headers: buildHeaders(),
                    body: JSON.stringify({ items })
                });
                if (resp.status === 401) {
                    window.location.href = '/auth/login';
                    return;
                }
                const data = await resp.json();
                if (!resp.ok || !data.success) {
                    showToast('error', data.error || 'Không thể thêm cấu hình vào giỏ hàng.');
                    return;
                }
                const counter = document.querySelector('.cart-counter');
                if (counter && typeof data.cartItemCount === 'number') {
                    counter.textContent = String(data.cartItemCount);
                }
                showToast('success', data.message || 'Đã thêm tất cả linh kiện vào giỏ hàng!');
            } catch (err) {
                showToast('error', 'Lỗi kết nối khi thêm vào giỏ hàng.');
            }
        });
    }

    // Initial evaluation (especially when loading an existing build)
    refreshCompatibility();
})();
