package com.group4.ecommerceplatform.services.socket;

import com.group4.ecommerceplatform.dto.ChatMessageDto;
import com.group4.ecommerceplatform.dto.CustomerChatSummaryDto;
import com.group4.ecommerceplatform.entities.ChatMessage;
import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.repositories.ChatMessageRepository;
import com.group4.ecommerceplatform.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ChatService {

    @Autowired
    private ChatMessageRepository chatMessageRepository;

    @Autowired
    private UserRepository userRepository;

    @Transactional
    public void saveMessage(ChatMessageDto dto) {
        if (dto == null || dto.getSenderId() == null || dto.getSenderId() <= 0 || dto.getSenderId() > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("ID người gửi tin nhắn không hợp lệ!");
        }
        User sender = userRepository.findById(dto.getSenderId().intValue())
                .orElseThrow(() -> new RuntimeException("Không tìm thấy User gửi tin nhắn!"));

        User receiver = null;
        if (dto.getReceiverId() != null) {
            if (dto.getReceiverId() <= 0 || dto.getReceiverId() > Integer.MAX_VALUE) {
                throw new IllegalArgumentException("ID người nhận tin nhắn không hợp lệ!");
            }
            receiver = userRepository.findById(dto.getReceiverId().intValue())
                    .orElseThrow(() -> new RuntimeException("Không tìm thấy User nhận tin nhắn!"));
        }

        Integer messageType = determineMessageType(sender);

        ChatMessage entity = ChatMessage.builder()
                .sender(sender)
                .receiver(receiver)
                .type(messageType)
                .content(dto.getContent())
                .isRead(false)
                .build();

        chatMessageRepository.save(entity);
    }

    private Integer determineMessageType(User user) {
        if (user.getRole() != null && user.getRole().toUpperCase().contains("ADMIN")) {
            return 1;
        }
        return 0;
    }

    @Transactional(readOnly = true)
    public List<ChatMessageDto> getChatHistory(Long userId) {
        if (userId == null || userId <= 0 || userId > Integer.MAX_VALUE) {
            return List.of();
        }
        List<ChatMessage> messages = chatMessageRepository.findChatHistoryByUserId(userId.intValue());
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

        return messages.stream().map(msg -> ChatMessageDto.builder()
                .senderId(msg.getSender().getId().longValue())
                .senderName(msg.getSender().getFullName())
                .receiverId(msg.getReceiver() != null ? msg.getReceiver().getId().longValue() : null)
                .content(msg.getContent())
                .timestamp(msg.getCreatedAt().format(formatter))
                .type(ChatMessageDto.MessageType.CHAT)
                .build()
        ).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<CustomerChatSummaryDto> getCustomersWithMessages() {
        List<User> customers = chatMessageRepository.findAllCustomersWithMessages();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy");

        List<CustomerChatSummaryDto> result = new ArrayList<>();

        for (User customer : customers) {
            List<ChatMessage> lastMessages = chatMessageRepository.findLastMessageByCustomerId(customer.getId());

            String lastMessage = "";
            String lastMessageTime = "";

            if (!lastMessages.isEmpty()) {
                ChatMessage lastMsg = lastMessages.get(0);
                lastMessage = lastMsg.getContent();
                lastMessageTime = lastMsg.getCreatedAt().format(formatter);
            }

            CustomerChatSummaryDto dto = CustomerChatSummaryDto.builder()
                    .customerId(customer.getId().longValue())
                    .customerName(customer.getFullName())
                    .lastMessage(lastMessage)
                    .lastMessageTime(lastMessageTime)
                    .unreadCount(0)
                    .build();

            result.add(dto);
        }

        result.sort((a, b) -> {
            List<ChatMessage> messagesA = chatMessageRepository.findLastMessageByCustomerId(a.getCustomerId().intValue());
            List<ChatMessage> messagesB = chatMessageRepository.findLastMessageByCustomerId(b.getCustomerId().intValue());

            if (messagesA.isEmpty() && messagesB.isEmpty()) return 0;
            if (messagesA.isEmpty()) return 1;
            if (messagesB.isEmpty()) return -1;

            return messagesB.get(0).getCreatedAt().compareTo(messagesA.get(0).getCreatedAt());
        });

        return result;
    }
}
