package com.group4.ecommerceplatform.services.client.impl;

import com.group4.ecommerceplatform.dto.AiIntentResponse;
import com.group4.ecommerceplatform.entities.Product;
import com.group4.ecommerceplatform.repositories.ProductRepository;
import com.group4.ecommerceplatform.services.client.ChatAIService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@Slf4j
public class ChatAIServiceImpl implements ChatAIService {

    private static final Pattern MILLION_BUDGET_PATTERN = Pattern.compile("(\\d+(?:[.,]\\d+)?)\\s*(?:triệu|trieu|tr\\b)");

    private static final Map<String, String> CATEGORY_KEYWORDS = Map.ofEntries(
            Map.entry("cpu", "CPU"),
            Map.entry("vi xử lý", "CPU"),
            Map.entry("chip", "CPU"),
            Map.entry("ryzen", "CPU"),
            Map.entry("intel core", "CPU"),
            Map.entry("gpu", "GPU"),
            Map.entry("vga", "GPU"),
            Map.entry("card", "GPU"),
            Map.entry("rtx", "GPU"),
            Map.entry("radeon", "GPU"),
            Map.entry("mainboard", "MAINBOARD"),
            Map.entry("bo mạch", "MAINBOARD"),
            Map.entry("main ", "MAINBOARD"),
            Map.entry("ram", "RAM"),
            Map.entry("ddr4", "RAM"),
            Map.entry("ddr5", "RAM"),
            Map.entry("ssd", "SSD"),
            Map.entry("nvme", "SSD"),
            Map.entry("hdd", "HDD"),
            Map.entry("psu", "PSU"),
            Map.entry("nguồn", "PSU"),
            Map.entry("case", "CASE"),
            Map.entry("vỏ máy", "CASE"),
            Map.entry("cooler", "COOLER"),
            Map.entry("tản nhiệt", "COOLER"),
            Map.entry("aio", "COOLER")
    );

    private final ChatClient chatClient;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    public ChatAIServiceImpl(ObjectProvider<ChatClient> chatClientProvider) {
        this.chatClient = chatClientProvider.getIfAvailable();
    }

    private String generatePrompt(String userMessage) {
        return "Bạn là chuyên gia tư vấn linh kiện máy tính và build PC của 'PCGear Store'.\n" +
                "Thông tin cửa hàng (chỉ nhắc khi khách hỏi): 165 Võ Văn Ngân, TP. Thủ Đức, TP.HCM, mở cửa Thứ 2 - Thứ 7 từ 8h đến 17h.\n" +
                "Website có công cụ Xây dựng cấu hình PC tự động kiểm tra tương thích (Socket, RAM DDR4/DDR5, Form Factor Case, chiều dài GPU, công suất PSU) tại /pc-builder.\n" +
                "Nhiệm vụ: Phân tích câu hỏi và trả về JSON theo đúng schema.\n" +
                "Các trường cần trích xuất:\n" +
                "- categoryName: Loại linh kiện (CPU, GPU, MAINBOARD, RAM, SSD, HDD, PSU, CASE, COOLER, ACCESSORY).\n" +
                "- brandName: Thương hiệu (Intel, AMD, ASUS, MSI, Gigabyte, Sapphire, Kingston, Corsair, G.Skill, Samsung, Western Digital, Seagate, Cooler Master, Seasonic, NZXT, DeepCool, Thermalright).\n" +
                "- minPrice/maxPrice: Khoảng giá (VNĐ). Ví dụ 'dưới 10 triệu' => maxPrice=10000000.\n" +
                "- keyword: Từ khóa thông số hoặc model (VD: RTX 4060, RTX 4070, AM5, LGA1700, DDR5, 750W).\n" +
                "- intent: 'PURCHASE' nếu tìm linh kiện, 'INFO' nếu hỏi tư vấn build PC, tương thích, bảo hành hoặc địa chỉ.\n" +
                "- reply: Câu trả lời thân thiện bằng tiếng Việt nếu intent là 'INFO' (nhắc khách có thể kiểm tra tương thích tại /pc-builder khi phù hợp).\n" +
                "QUY TẮC:\n" +
                "1. Nếu không có minPrice/maxPrice, trả về null (không để trong dấu ngoặc kép).\n" +
                "2. Các trường String không có thông tin hãy để null.\n" +
                "- Tin nhắn của khách: " + userMessage;
    }

    @Override
    public String processMessage(String userMessage) {
        if (userMessage == null || userMessage.isBlank()) {
            return "Xin chào! Bạn cần tư vấn linh kiện PC (CPU, GPU, Mainboard, RAM, SSD, PSU...) hay kiểm tra tương thích cấu hình? Hãy nhập câu hỏi hoặc dùng công cụ [Build PC](/pc-builder) nhé!";
        }

        if (chatClient == null) {
            return buildOfflineFallbackReply(userMessage);
        }

        try {
            AiIntentResponse ai = chatClient.prompt()
                    .user(this.generatePrompt(userMessage))
                    .call()
                    .entity(AiIntentResponse.class);

            if (ai == null) {
                return "Xin lỗi, tôi chưa hiểu rõ yêu cầu của bạn. Bạn có thể mô tả cụ thể loại linh kiện và ngân sách không?";
            }

            if ("PURCHASE".equalsIgnoreCase(ai.intent())) {
                BigDecimal min = ai.minPrice() != null ? BigDecimal.valueOf(ai.minPrice()) : null;
                BigDecimal max = ai.maxPrice() != null ? BigDecimal.valueOf(ai.maxPrice()) : null;

                List<Product> products = productRepository.findSmartSearch(
                        ai.categoryName(), ai.brandName(), min, max, ai.keyword()
                );

                if (products.isEmpty()) {
                    return "Rất tiếc, PCGear Store chưa tìm thấy linh kiện khớp chính xác với yêu cầu của bạn. Bạn thử nới rộng ngân sách hoặc xem tất cả linh kiện tại [Linh kiện PC](/products) nhé!";
                }

                return formatResponse(products);
            }

            return ai.reply() != null ? ai.reply() : "Xin chào! PCGear Store có thể hỗ trợ gì cho bạn hôm nay?";
        } catch (Exception e) {
            log.error("Error processing AI chat message", e);
            return "Hệ thống AI đang bận hoặc API key không hợp lệ. Vui lòng thử lại sau, dùng công cụ [Build PC](/pc-builder) hoặc liên hệ Admin hỗ trợ!";
        }
    }

    private String buildOfflineFallbackReply(String userMessage) {
        String baseNotice = "Trợ lý AI hiện chưa được kích hoạt (chưa cấu hình biến môi trường GEMINI_API_KEY).";
        String lower = userMessage.toLowerCase(Locale.ROOT);

        if (lower.contains("build") || lower.contains("cấu hình") || lower.contains("tương thích") || lower.contains("lắp máy")) {
            return baseNotice + "\n\nBạn có thể sử dụng trực tiếp công cụ **Build PC & Kiểm tra tương thích** để chọn CPU, Mainboard, RAM, GPU, PSU, Case và tự động kiểm tra Socket, chuẩn RAM DDR4/DDR5, kích thước VGA và công suất nguồn:\n🔗 [Mở công cụ Build PC tại đây](/pc-builder)";
        }

        String detectedCategory = detectCategory(lower);
        BigDecimal maxPrice = extractMaxBudget(lower);

        if (detectedCategory != null || maxPrice != null) {
            try {
                List<Product> products = productRepository.findSmartSearch(detectedCategory, null, null, maxPrice, null);
                if (!products.isEmpty()) {
                    return baseNotice + "\n\nTuy nhiên, mình gợi ý nhanh một số linh kiện đang có sẵn tại PCGear Store:\n\n"
                            + formatResponse(products)
                            + "💡 Bạn cũng có thể phối cấu hình & kiểm tra tương thích tại [Build PC](/pc-builder).";
                }
            } catch (Exception ex) {
                log.debug("Offline catalog suggestion skipped: {}", ex.getMessage());
            }
        }

        return baseNotice + " Bạn có thể tìm kiếm linh kiện trực tiếp tại [Linh kiện PC](/products), dùng công cụ [Build PC](/pc-builder) hoặc nhắn tin cho nhân viên hỗ trợ nhé!";
    }

    private String detectCategory(String lowerMessage) {
        for (Map.Entry<String, String> entry : CATEGORY_KEYWORDS.entrySet()) {
            if (lowerMessage.contains(entry.getKey())) {
                return entry.getValue();
            }
        }
        return null;
    }

    private BigDecimal extractMaxBudget(String lowerMessage) {
        Matcher matcher = MILLION_BUDGET_PATTERN.matcher(lowerMessage);
        if (matcher.find()) {
            try {
                double millions = Double.parseDouble(matcher.group(1).replace(',', '.'));
                if (millions > 0 && millions <= 500) {
                    return BigDecimal.valueOf(Math.round(millions * 1_000_000L));
                }
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private String formatResponse(List<Product> products) {
        StringBuilder sb = new StringBuilder("Dưới đây là các linh kiện phù hợp nhất tại PCGear Store:\n\n");
        products.stream().limit(3).forEach(p -> {
            sb.append("🔧 **").append(p.getName()).append("**\n");
            sb.append("💰 Giá: ").append(String.format("%,.0f", p.getPrice())).append("đ\n");
            if (p.getShortSpecs() != null && !p.getShortSpecs().isBlank()) {
                sb.append("⚙️ ").append(p.getShortSpecs()).append("\n");
            }
            sb.append("🛡️ Bảo hành: ").append(p.getWarrantyMonths()).append(" tháng\n");
            sb.append("🔗 [Xem chi tiết sản phẩm tại đây](/products/").append(p.getId()).append(")\n\n");
        });
        return sb.toString();
    }
}
