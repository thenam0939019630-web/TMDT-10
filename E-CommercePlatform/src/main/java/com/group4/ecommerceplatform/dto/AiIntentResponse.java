package com.group4.ecommerceplatform.dto;

public record AiIntentResponse(
        String intent,          // "PURCHASE" hoặc "INFO"
        String categoryName,    // Ví dụ: "CPU", "GPU", "Mainboard", "RAM", "SSD", "PSU", "Case", "Cooler"
        String brandName,       // Ví dụ: "Intel", "AMD", "ASUS", "MSI", "Corsair", "Samsung"
        Double minPrice,        // Giá thấp nhất (VNĐ)
        Double maxPrice,        // Giá cao nhất (VNĐ)
        String keyword,         // Từ khóa thông số hoặc tên linh kiện (VD: "RTX 4070", "AM5", "DDR5", "750W")
        String reply            // Câu trả lời nếu là INFO
) {}
