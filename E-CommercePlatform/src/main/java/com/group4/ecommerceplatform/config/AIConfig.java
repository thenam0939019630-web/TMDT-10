package com.group4.ecommerceplatform.config;

import com.google.genai.Client;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.google.genai.GoogleGenAiChatModel;
import org.springframework.ai.google.genai.GoogleGenAiChatOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Cấu hình AI Chatbot có điều kiện.
 * Ứng dụng vẫn khởi chạy bình thường nếu chưa cấu hình biến môi trường GEMINI_API_KEY.
 */
@Configuration
@Slf4j
public class AIConfig {

    @Bean
    @ConditionalOnExpression("!'${spring.ai.google.genai.api-key:}'.trim().isEmpty()")
    public ChatClient chatClient(
            @Value("${spring.ai.google.genai.api-key}") String apiKey,
            @Value("${spring.ai.google.genai.chat.options.model:gemini-2.5-flash}") String model) {
        log.info("Initializing Google GenAI ChatClient with model: {}", model);
        Client genAiClient = Client.builder()
                .apiKey(apiKey.trim())
                .build();

        GoogleGenAiChatModel chatModel = GoogleGenAiChatModel.builder()
                .genAiClient(genAiClient)
                .defaultOptions(GoogleGenAiChatOptions.builder()
                        .model(model)
                        .build())
                .build();

        return ChatClient.builder(chatModel).build();
    }
}
