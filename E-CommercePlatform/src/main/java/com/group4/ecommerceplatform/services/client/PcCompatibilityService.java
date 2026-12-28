package com.group4.ecommerceplatform.services.client;

import com.group4.ecommerceplatform.dto.CompatibilityResultDto;
import com.group4.ecommerceplatform.entities.Product;

import java.util.Map;

public interface PcCompatibilityService {

    /**
     * Kiểm tra tính tương thích giữa các linh kiện đã chọn theo từng slot (CPU, MAINBOARD, RAM, GPU, SSD, HDD, PSU, CASE, COOLER, ACCESSORY).
     *
     * @param selectedBySlot map slotType -> SelectedPart(product, quantity)
     * @return kết quả kiểm tra tương thích, tổng tiền và công suất ước tính
     */
    CompatibilityResultDto checkCompatibility(Map<String, SelectedComponent> selectedBySlot);

    record SelectedComponent(Product product, int quantity) {}
}
