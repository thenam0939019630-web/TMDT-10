// Đảm bảo DOM đã load xong mới gán sự kiện
document.addEventListener('DOMContentLoaded', function() {
    const btn = document.querySelector('#chat-ai-widget .chat-toggle-btn');
    const chatBox = document.getElementById('chatBox');

    if (btn && chatBox) {
        btn.addEventListener('click', () => {
            const chatIcon = btn.querySelector('.chat-icon');
            const closeIcon = btn.querySelector('.close-icon');

            const isHidden = chatBox.style.display === 'none' || chatBox.style.display === '';

            if (isHidden) {
                chatBox.style.display = 'flex';
                chatIcon.style.display = 'none';
                closeIcon.style.display = 'block';
            } else {
                chatBox.style.display = 'none';
                chatIcon.style.display = 'block';
                closeIcon.style.display = 'none';
            }
        });
    }
});

async function sendChatMessage() {
    const input = document.getElementById('aiInput');
    const chatMessages = document.getElementById('chatMessages');
    const typingIndicator = document.getElementById('typingIndicator');
    if (!input || !chatMessages) return;

    const message = input.value.trim();
    if (!message) return;

    appendMessage(message, 'user');
    input.value = '';

    if (typingIndicator) {
        typingIndicator.style.display = 'flex';
        chatMessages.appendChild(typingIndicator);
    }
    chatMessages.scrollTop = chatMessages.scrollHeight;

    try {
        const headers = { 'Content-Type': 'application/json' };
        const csrfToken = document.querySelector('meta[name="_csrf"]')?.getAttribute('content');
        const csrfHeader = document.querySelector('meta[name="_csrf_header"]')?.getAttribute('content');
        if (csrfToken && csrfHeader) {
            headers[csrfHeader] = csrfToken;
        }

        const response = await fetch('/chat', {
            method: 'POST',
            headers: headers,
            body: JSON.stringify({ message: message })
        });

        const reply = await response.text();

        if (typingIndicator) {
            typingIndicator.style.display = 'none';
        }

        appendMessage(reply, 'bot');
    } catch (error) {
        console.error('Lỗi API:', error);
        if (typingIndicator) {
            typingIndicator.style.display = 'none';
        }
        appendMessage("Xin lỗi, hệ thống đang bận. Thử lại sau nhé!", 'bot');
    }
}

function appendMessage(text, sender) {
    const chatMessages = document.getElementById('chatMessages');
    const typingIndicator = document.getElementById('typingIndicator');

    const msgDiv = document.createElement('div');
    msgDiv.className = `message ${sender}`;

    // Escape HTML trước để tránh XSS rồi mới render link nội bộ an toàn
    const escaped = text
        .replace(/&/g, '&amp;')
        .replace(/</g, '&lt;')
        .replace(/>/g, '&gt;');
    let formattedText = escaped.replace(
        /\[(.*?)\]\((\/products\/\d+)\)/g,
        '<a href="$2" style="color: #174dbb; text-decoration: underline;">$1</a>'
    );
    formattedText = formattedText.replace(/\n/g, '<br>');

    msgDiv.innerHTML = formattedText;

    if (typingIndicator) {
        chatMessages.insertBefore(msgDiv, typingIndicator);
    } else {
        chatMessages.appendChild(msgDiv);
    }
    chatMessages.scrollTop = chatMessages.scrollHeight;
}

function handleChatKey(e) {
    if (e.key === 'Enter') {
        sendChatMessage();
    }
}
