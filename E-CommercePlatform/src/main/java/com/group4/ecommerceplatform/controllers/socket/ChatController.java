package com.group4.ecommerceplatform.controllers.socket;

import com.group4.ecommerceplatform.dto.ChatMessageDto;
import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import com.group4.ecommerceplatform.services.socket.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;

import java.security.Principal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Controller
public class ChatController {

    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @Autowired
    private ChatService chatService;

    @Autowired
    private CurrentUserHelper currentUserHelper;

    @Autowired
    private UserRepository userRepository;

    // Khách hàng gửi tới Admin qua đường dẫn: /app/chat.sendToAdmin
    @MessageMapping("/chat.sendToAdmin")
    public void sendToAdmin(@Payload ChatMessageDto chatMessage, Principal principal) {
        User sender = currentUserHelper.getCurrentUser(principal)
                .orElseThrow(() -> new AccessDeniedException("Vui lòng đăng nhập để nhắn tin"));

        if (chatMessage == null || chatMessage.getContent() == null || chatMessage.getContent().trim().isEmpty()) {
            return;
        }

        // Bắt buộc suy ra sender từ Principal, không tin senderId từ client
        ChatMessageDto sanitized = ChatMessageDto.builder()
                .senderId(sender.getId().longValue())
                .senderName(sender.getFullName())
                .receiverId(null)
                .content(chatMessage.getContent().trim())
                .type(ChatMessageDto.MessageType.CHAT)
                .timestamp(LocalDateTime.now().format(TIMESTAMP_FORMATTER))
                .build();

        chatService.saveMessage(sanitized);
        messagingTemplate.convertAndSend("/topic/admin/messages", sanitized);
    }

    // Admin gửi tin nhắn riêng cho 1 khách hàng cụ thể
    @MessageMapping("/chat.sendToUser")
    public void sendToUser(@Payload ChatMessageDto chatMessage, Principal principal) {
        if (!currentUserHelper.isAdmin(principal)) {
            throw new AccessDeniedException("Chỉ quản trị viên mới có quyền gửi tin nhắn cho khách hàng");
        }

        User admin = currentUserHelper.getCurrentUser(principal)
                .orElseThrow(() -> new AccessDeniedException("Không xác định được quản trị viên"));

        if (chatMessage == null || chatMessage.getReceiverId() == null
                || chatMessage.getContent() == null || chatMessage.getContent().trim().isEmpty()) {
            return;
        }

        Long receiverId = chatMessage.getReceiverId();
        if (receiverId <= 0 || receiverId > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Không tìm thấy khách hàng nhận tin nhắn");
        }

        User receiver = userRepository.findById(receiverId.intValue())
                .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy khách hàng nhận tin nhắn"));

        ChatMessageDto sanitized = ChatMessageDto.builder()
                .senderId(admin.getId().longValue())
                .senderName(admin.getFullName())
                .receiverId(receiver.getId().longValue())
                .content(chatMessage.getContent().trim())
                .type(ChatMessageDto.MessageType.CHAT)
                .timestamp(LocalDateTime.now().format(TIMESTAMP_FORMATTER))
                .build();

        chatService.saveMessage(sanitized);

        // Định tuyến theo Principal username (email) của khách hàng
        messagingTemplate.convertAndSendToUser(
                receiver.getEmail(),
                "/topic/messages",
                sanitized
        );
    }
}
