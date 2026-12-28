package com.group4.ecommerceplatform.controllers.client;

import com.group4.ecommerceplatform.dto.ChatMessageDto;
import com.group4.ecommerceplatform.security.CurrentUserHelper;
import com.group4.ecommerceplatform.services.socket.ChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/chat")
public class ChatHistoryController {

    @Autowired
    private ChatService chatService;

    @Autowired
    private CurrentUserHelper currentUserHelper;

    @GetMapping("/history/{userId}")
    public ResponseEntity<?> getChatHistory(@PathVariable Long userId) {
        Integer currentUserId = currentUserHelper.getCurrentUserId();
        if (currentUserId == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "error", "Vui lòng đăng nhập"));
        }

        boolean isAdmin = currentUserHelper.isAdmin();
        if (!isAdmin && !Long.valueOf(currentUserId.longValue()).equals(userId)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "error", "Bạn không có quyền xem lịch sử trò chuyện này"));
        }

        List<ChatMessageDto> history = chatService.getChatHistory(userId);
        return ResponseEntity.ok(history);
    }
}
