(function () {
    const toggleBtn = document.getElementById('mobileMenuToggle');
    const closeBtn = document.getElementById('mobileMenuClose');
    const drawer = document.getElementById('mobileNavDrawer');
    const overlay = document.getElementById('mobileNavOverlay');
    const desktop = window.matchMedia('(min-width: 960px)');
    let previousOverflow = '';

    function openDrawer() {
        if (!drawer || !overlay || desktop.matches || drawer.classList.contains('open')) return;
        previousOverflow = document.body.style.overflow;
        drawer.inert = false;
        drawer.classList.add('open');
        overlay.classList.add('open');
        drawer.setAttribute('aria-hidden', 'false');
        toggleBtn?.setAttribute('aria-expanded', 'true');
        document.body.style.overflow = 'hidden';
        // Move focus after the visibility/inert changes, including in background tabs.
        window.setTimeout(() => {
            if (drawer.classList.contains('open')) closeBtn?.focus();
        }, 0);
    }

    function closeDrawer() {
        if (!drawer || !overlay || !drawer.classList.contains('open')) return;
        if (drawer.contains(document.activeElement)) toggleBtn?.focus();
        drawer.classList.remove('open');
        overlay.classList.remove('open');
        drawer.setAttribute('aria-hidden', 'true');
        toggleBtn?.setAttribute('aria-expanded', 'false');
        drawer.inert = true;
        document.body.style.overflow = previousOverflow;
    }

    toggleBtn?.addEventListener('click', () => {
        if (drawer?.classList.contains('open')) {
            closeDrawer();
        } else {
            openDrawer();
        }
    });
    closeBtn?.addEventListener('click', closeDrawer);
    overlay?.addEventListener('click', closeDrawer);
    desktop.addEventListener('change', (event) => {
        if (event.matches) closeDrawer();
    });

    document.addEventListener('keydown', (e) => {
        if (e.key === 'Escape' && drawer?.classList.contains('open')) {
            closeDrawer();
        }
        if (e.key === 'Tab' && drawer?.classList.contains('open')) {
            const controls = [...drawer.querySelectorAll('a[href], button, input')]
                .filter(el => !el.disabled && el.getClientRects().length);
            const first = controls[0];
            const last = controls[controls.length - 1];
            if (e.shiftKey && document.activeElement === first) {
                e.preventDefault();
                last?.focus();
            } else if (!drawer.contains(document.activeElement) || (!e.shiftKey && document.activeElement === last)) {
                e.preventDefault();
                first?.focus();
            }
        }
    });

    // Support tap-to-open user dropdown on touch/mobile screens
    const userDropdown = document.querySelector('.user-dropdown');
    const userBtn = userDropdown?.querySelector('.user-btn');
    if (userDropdown && userBtn) {
        function setUserOpen(open) {
            userDropdown.classList.toggle('open', open);
            userBtn.setAttribute('aria-expanded', String(open));
        }
        userBtn.addEventListener('click', (e) => {
            e.stopPropagation();
            setUserOpen(!userDropdown.classList.contains('open'));
        });
        document.addEventListener('click', (e) => {
            if (!userDropdown.contains(e.target)) {
                setUserOpen(false);
            }
        });
        document.addEventListener('keydown', (e) => {
            if (e.key === 'Escape' && userDropdown.classList.contains('open')) {
                setUserOpen(false);
                userBtn.focus();
            }
        });
    }
})();


document.querySelectorAll('.main-nav a, .mobile-nav-list a').forEach(link => {
    if (link.pathname === location.pathname) link.setAttribute('aria-current', 'page');
});

const filterToggle = document.querySelector('.filter-toggle');
if (filterToggle) {
    const form = document.getElementById('catalogFilters');
    const compact = matchMedia('(max-width: 959px)');
    function showFilters(open) {
        form.hidden = !open;
        filterToggle.setAttribute('aria-expanded', String(open));
        filterToggle.textContent = open ? 'Thu gọn bộ lọc' : 'Mở bộ lọc';
    }
    function adaptFilters() {
        filterToggle.hidden = !compact.matches;
        showFilters(!compact.matches || !!location.search);
    }
    filterToggle.addEventListener('click', () => showFilters(form.hidden));
    compact.addEventListener('change', adaptFilters);
    adaptFilters();
}

// Only one conversation may cover the page at a time.
const supportButtons = document.querySelectorAll('#chat-ai-widget .chat-toggle-btn, #chat-admin-widget .chat-toggle-btn');
supportButtons.forEach(button => {
    const panel = button.parentElement.querySelector('.chat-box');
    if (!panel) return;
    button.setAttribute('aria-controls', panel.id);
    button.setAttribute('aria-expanded', 'false');
    button.addEventListener('click', () => {
        const opening = getComputedStyle(panel).display === 'none';
        button.setAttribute('aria-expanded', String(opening));
        if (!opening) return;
        supportButtons.forEach(other => {
            if (other !== button && other.getAttribute('aria-expanded') === 'true') other.click();
        });
    }, true);
    panel.querySelector('.chat-back')?.addEventListener('click', () => {
        button.click();
        button.focus();
    });
    button.addEventListener('click', () => {
        if (button.getAttribute('aria-expanded') === 'true') {
            requestAnimationFrame(() => panel.querySelector('.chat-back')?.focus({preventScroll:true}));
        }
    });
    panel.addEventListener('keydown', event => {
        if (event.key === 'Escape') {
            button.click();
            button.focus();
        }
    });
});

// Keep the existing chat handlers and expose both through one launcher.
if (supportButtons.length === 2) {
    const launcher = document.createElement('button');
    launcher.type = 'button';
    launcher.className = 'support-launcher material-symbols-outlined';
    launcher.setAttribute('aria-controls', 'chat-ai-widget chat-admin-widget');
    document.body.append(launcher);
    const widgets = Array.from(supportButtons, button => button.parentElement);
    function setSupportOpen(open) {
        launcher.textContent = open ? 'close' : 'support_agent';
        launcher.setAttribute('aria-label', open ? 'Đóng hỗ trợ' : 'Mở hỗ trợ');
        launcher.setAttribute('aria-expanded', String(open));
        widgets.forEach(widget => { widget.hidden = !open; });
    }
    function closeSupport() {
        supportButtons.forEach(button => {
            if (button.getAttribute('aria-expanded') === 'true') button.click();
        });
        setSupportOpen(false);
        launcher.focus();
    }
    supportButtons.forEach((button, index) => {
        button.dataset.label = button.closest('#chat-ai-widget') ? 'Tư vấn bằng AI' : 'Chat với nhân viên';
        widgets[index].classList.add('support-option');
        button.addEventListener('keydown', event => {
            if (event.key === 'Escape') closeSupport();
        });
    });
    launcher.addEventListener('click', () => {
        if (launcher.getAttribute('aria-expanded') === 'true') closeSupport();
        else {
            setSupportOpen(true);
            supportButtons[0].focus();
        }
    });
    launcher.addEventListener('keydown', event => {
        if (event.key === 'Escape') closeSupport();
    });
    setSupportOpen(false);
}
