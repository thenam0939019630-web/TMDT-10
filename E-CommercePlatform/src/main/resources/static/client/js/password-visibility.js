document.querySelectorAll('[data-show-password]').forEach(toggle => {
    const fields = toggle.form.querySelectorAll('input[type="password"]');
    toggle.addEventListener('change', () => {
        fields.forEach(field => { field.type = toggle.checked ? 'text' : 'password'; });
    });
});
