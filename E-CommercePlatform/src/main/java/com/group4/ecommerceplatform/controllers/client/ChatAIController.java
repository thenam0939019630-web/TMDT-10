package com.group4.ecommerceplatform.controllers.client;

import com.group4.ecommerceplatform.services.client.ChatAIService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/chat")
public class ChatAIController {
    @Autowired
    private ChatAIService chatAIService;

    @PostMapping
    public ResponseEntity<String> chatWithAi(@RequestBody(required = false) Map<String, Object> requestBody) {
        Object raw = requestBody != null ? requestBody.get("message") : null;
        String message = raw instanceof String s ? s.trim() : "";
        if (message.isEmpty()) {
            return ResponseEntity.badRequest().body("Vui lòng nhập câu hỏi về linh kiện hoặc cấu hình PC.");
        }
        if (message.length() > 1000) {
            message = message.substring(0, 1000);
        }
        String reply = chatAIService.processMessage(message);
        return ResponseEntity.ok(reply);
    }
}
