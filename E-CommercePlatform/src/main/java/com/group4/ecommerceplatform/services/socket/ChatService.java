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

    @Autowired
    private com.group4.ecommerceplatform.support.SupportInbox inbox;

    @Transactional
    public void saveMessage(ChatMessageDto dto) {
        if (dto == null || dto.getSenderId() == null || dto.getSenderId() <= 0 || dto.getSenderId() > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("ID người gửi tin nhắn không hợp lệ!");
        }
        inbox.receive(dto.getSenderId().intValue(),dto.getContent());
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
                    .unreadCount((int) lastMessages.stream().filter(m -> m.getType()==0 && !m.getIsRead()).count())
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
