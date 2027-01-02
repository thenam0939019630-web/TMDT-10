let stompAdminClient = null;
let currentCustomerId = null;
let currentCustomerName = null;
let connecting = false;
let isChatConnected = false;
let isChatHistoryLoaded = false;

const chatToggle = document.querySelector('#chat-admin-widget .chat-toggle-btn');
const chatBack = document.querySelector('#adminChatBox .chat-back');
chatToggle.addEventListener('click', toggleAdminChat);
chatBack.addEventListener('click', toggleAdminChat);
document.getElementById('chat-admin-widget').addEventListener('keydown', event => {
    if (event.key === 'Escape' && chatToggle.getAttribute('aria-expanded') === 'true') toggleAdminChat();
});

function toggleAdminChat() {
    const chatBox = document.getElementById('adminChatBox');
    const adminIcon = document.querySelector('.admin-icon');
    const closeIcon = document.querySelector('.close-icon-admin');

    if (chatBox.style.display === 'none' || chatBox.style.display === '') {
        chatBox.style.display = 'flex';
        chatToggle.setAttribute('aria-expanded', 'true');
        chatToggle.setAttribute('aria-label', 'Đóng trò chuyện');
        chatBack.focus({preventScroll:true});
        adminIcon.style.display = 'none';
        closeIcon.style.display = 'block';

        // Khởi tạo thông tin user từ session/localStorage nếu chưa có
        initializeUserInfo();

        // Load lịch sử chat nếu chưa load
        if(!isChatHistoryLoaded && currentCustomerId) {
            loadChatHistory();
        }

        if(currentCustomerId && !isChatConnected) {
            connectToChatServer();
        }
    } else {
        chatBox.style.display = 'none';
        chatToggle.setAttribute('aria-expanded', 'false');
        chatToggle.setAttribute('aria-label', 'Chat với nhân viên PCGear');
        chatToggle.focus({preventScroll:true});
        adminIcon.style.display = 'block';
        closeIcon.style.display = 'none';
    }
}

async function connectToChatServer() {
    if (!currentCustomerId) {
        console.error("Không thể kết nối: Chưa có thông tin user");
        return;
    }

    if (connecting || isChatConnected) return;
    connecting = true;
    let socket;
    try {
        socket = await chatTransport.open();
    } catch {
        connecting = false;
        setTimeout(connectToChatServer, 5000);
        return;
    }
    stompAdminClient = Stomp.over(socket);

    stompAdminClient.debug = null;
    stompAdminClient.connect({}, function (frame) {
        connecting = false;
        chatTransport.ready();
        isChatConnected = true;

        // Subscribe đúng kênh cá nhân của user đã đăng nhập (Spring Security tự định tuyến theo Principal)
        stompAdminClient.subscribe('/user/topic/messages', function (message) {
            const msgData = JSON.parse(message.body);
            displayAdminReply(msgData.content, msgData.timestamp, msgData.senderName);
        });
        loadChatHistory();
    }, function() {
        chatTransport.retry();
        isChatConnected = connecting = false;
        setTimeout(connectToChatServer, 4000);
    });
}

function sendAdminChatMessage() {
    const input = document.getElementById('adminInput');
    const text = input.value.trim();

    if (text !== "" && stompAdminClient && isChatConnected) {
        const chatMessage = {
            content: text,
            type: 'CHAT'
        };

        stompAdminClient.send("/app/chat.sendToAdmin", {}, JSON.stringify(chatMessage));

        const container = document.getElementById('adminChatMessages');
        const msgDiv = document.createElement('div');
        msgDiv.className = 'message user';
        msgDiv.textContent = text;
        container.appendChild(msgDiv);

        input.value = '';
        container.scrollTop = container.scrollHeight;
    } else {
        input.setCustomValidity('Hãy đăng nhập và đợi chat kết nối trước khi gửi.');
        input.reportValidity();
        input.setCustomValidity('');
    }
}

function displayAdminReply(text, timestamp, name) {
    const container = document.getElementById('adminChatMessages');
    const msgDiv = document.createElement('div');
    msgDiv.className = 'message bot';

    const textNode = document.createElement('span');
    textNode.textContent = (name || 'PCGear') + ' · ';
    for (const part of text.split(/(https?:\/\/[^\s]+\/products\/\d+)/g)) {
        if (part.startsWith(location.origin + '/products/') && /^\d+$/.test(part.split('/').pop())) {
            const link = document.createElement('a');
            link.href = part;
            link.textContent = 'Xem sản phẩm';
            textNode.append(link);
        } else textNode.append(part);
    }
    msgDiv.appendChild(textNode);

    if (timestamp) {
        const timeNode = document.createElement('small');
        timeNode.className = 'message-time';
        timeNode.textContent = timestamp;
        msgDiv.appendChild(timeNode);
    }

    container.appendChild(msgDiv);
    container.scrollTop = container.scrollHeight;
}

function displayUserMessage(text, timestamp) {
    const container = document.getElementById('adminChatMessages');
    const msgDiv = document.createElement('div');
    msgDiv.className = 'message user';

    const textNode = document.createElement('span');
    textNode.textContent = text;
    msgDiv.appendChild(textNode);

    if (timestamp) {
        const timeNode = document.createElement('small');
        timeNode.className = 'message-time';
        timeNode.textContent = timestamp;
        msgDiv.appendChild(timeNode);
    }

    container.appendChild(msgDiv);
}

// Hàm khởi tạo thông tin user từ session
function initializeUserInfo() {
    // Kiểm tra xem đã có thông tin user chưa
    if (currentCustomerId) {
        return;
    }

    // Lấy thông tin từ element có id userId và userName (thường được set bởi Thymeleaf)
    const userIdElement = document.getElementById('userId');
    const userNameElement = document.getElementById('userName');

    if (userIdElement && userIdElement.value) {
        currentCustomerId = parseInt(userIdElement.value);
    }

    if (userNameElement && userNameElement.value) {
        currentCustomerName = userNameElement.value;
    }

    // Nếu không tìm thấy, thử lấy từ localStorage hoặc từ data attribute
    if (!currentCustomerId) {
        const savedUserId = localStorage.getItem('userId');
        const savedUserName = localStorage.getItem('userName');

        if (savedUserId) {
            currentCustomerId = parseInt(savedUserId);
            currentCustomerName = savedUserName || 'Khách hàng';
        }
    }


}

// Hàm load lịch sử chat
function loadChatHistory() {
    if (!currentCustomerId) {
        console.error("Không có userId để load lịch sử");
        return;
    }

    fetch(`/api/chat/history/${currentCustomerId}`)
        .then(response => {
            if (!response.ok) {
                throw new Error('Không thể tải lịch sử chat');
            }
            return response.json();
        })
        .then(messages => {
            isChatHistoryLoaded = true;

            // Xóa tin nhắn mặc định nếu có
            const container = document.getElementById('adminChatMessages');
            container.innerHTML = '';

            // Hiển thị từng tin nhắn
            messages.forEach(msg => {
                // msg.senderId === currentCustomerId nghĩa là tin nhắn do user gửi
                if (msg.senderId === currentCustomerId) {
                    displayUserMessage(msg.content, msg.timestamp);
                } else {
                    // Tin nhắn từ admin
                    displayAdminReply(msg.content, msg.timestamp, msg.senderName);
                }
            });

            // Scroll xuống cuối
            container.scrollTop = container.scrollHeight;
        })
        .catch(error => {
            console.error('Lỗi khi load lịch sử chat:', error);
        });
}

function handleAdminChatKey(event) {
    if (event.key === 'Enter') {
        sendAdminChatMessage();
    }
}