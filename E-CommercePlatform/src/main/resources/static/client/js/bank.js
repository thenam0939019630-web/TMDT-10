const qrImage = document.getElementById('qr')
function showTransferFallback() {
    qrImage.hidden = true
    document.getElementById('download').hidden = true
    document.getElementById('fallback').hidden = false
}
if (qrImage) {
    qrImage.addEventListener('error', showTransferFallback)
    if (qrImage.complete && !qrImage.naturalWidth) showTransferFallback()
}
for (const button of document.querySelectorAll('button[data-copy]')) {
    button.addEventListener('click', async () => {
        const feedback = document.getElementById('feedback')
        try {
            await navigator.clipboard.writeText(button.dataset.copy)
            feedback.textContent = 'Đã sao chép ' + button.getAttribute('aria-label').slice(9).trim() + '.'
        } catch {
            feedback.textContent = 'Hãy chọn và sao chép thủ công giá trị hiển thị.'
        }
    })
}
