package com.group4.ecommerceplatform.services.client.impl;

import com.group4.ecommerceplatform.dto.CompatibilityIssueDto;
import com.group4.ecommerceplatform.dto.CompatibilityResultDto;
import com.group4.ecommerceplatform.dto.PcBuildItemSummaryDto;
import com.group4.ecommerceplatform.entities.Product;
import com.group4.ecommerceplatform.entities.ProductSpecification;
import com.group4.ecommerceplatform.repositories.ProductSpecificationRepository;
import com.group4.ecommerceplatform.services.client.PcCompatibilityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;

@Service
public class PcCompatibilityServiceImpl implements PcCompatibilityService {

    private static final int BASE_SYSTEM_OVERHEAD_WATT = 100;

    @Autowired
    private ProductSpecificationRepository productSpecificationRepository;

    @Override
    @Transactional(readOnly = true)
    public CompatibilityResultDto checkCompatibility(Map<String, SelectedComponent> selectedBySlot) {
        CompatibilityResultDto result = new CompatibilityResultDto();
        if (selectedBySlot == null || selectedBySlot.isEmpty()) {
            return result;
        }

        List<Integer> productIds = selectedBySlot.values().stream()
                .map(sc -> sc.product().getId())
                .filter(Objects::nonNull)
                .distinct()
                .toList();

        Map<Integer, Map<String, String>> specsByProductId = loadSpecsMap(productIds);

        BigDecimal totalPrice = BigDecimal.ZERO;
        List<PcBuildItemSummaryDto> summaries = new ArrayList<>();

        for (Map.Entry<String, SelectedComponent> entry : selectedBySlot.entrySet()) {
            String slot = entry.getKey();
            Product p = entry.getValue().product();
            int qty = entry.getValue().quantity();
            BigDecimal unitPrice = p.getPrice() != null ? p.getPrice() : BigDecimal.ZERO;
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(qty));
            totalPrice = totalPrice.add(lineTotal);

            summaries.add(new PcBuildItemSummaryDto(
                    slot,
                    p.getId(),
                    p.getName(),
                    p.getCategory() != null ? p.getCategory().getCode() : slot,
                    p.getBrand() != null ? p.getBrand().getName() : null,
                    p.getThumbnailUrl(),
                    unitPrice,
                    qty,
                    lineTotal,
                    p.getStockQuantity(),
                    p.getShortSpecs()
            ));

            if (!Boolean.TRUE.equals(p.getIsActive())) {
                addWarning(result, "PRODUCT_INACTIVE",
                        "Sản phẩm '" + p.getName() + "' hiện không còn kinh doanh.",
                        List.of(slot));
            } else if (p.getStockQuantity() == null || p.getStockQuantity() < qty) {
                int stock = p.getStockQuantity() != null ? p.getStockQuantity() : 0;
                addWarning(result, "INSUFFICIENT_STOCK",
                        "Sản phẩm '" + p.getName() + "' chỉ còn " + stock + " sản phẩm trong kho (đang chọn " + qty + ").",
                        List.of(slot));
            }
        }

        result.setItems(summaries);
        result.setTotalPrice(totalPrice);

        SelectedComponent cpu = selectedBySlot.get("CPU");
        SelectedComponent mainboard = selectedBySlot.get("MAINBOARD");
        SelectedComponent ram = selectedBySlot.get("RAM");
        SelectedComponent gpu = selectedBySlot.get("GPU");
        SelectedComponent psu = selectedBySlot.get("PSU");
        SelectedComponent pcCase = selectedBySlot.get("CASE");
        SelectedComponent cooler = selectedBySlot.get("COOLER");

        Map<String, String> cpuSpecs = specsFor(cpu, specsByProductId);
        Map<String, String> mbSpecs = specsFor(mainboard, specsByProductId);
        Map<String, String> ramSpecs = specsFor(ram, specsByProductId);
        Map<String, String> gpuSpecs = specsFor(gpu, specsByProductId);
        Map<String, String> psuSpecs = specsFor(psu, specsByProductId);
        Map<String, String> caseSpecs = specsFor(pcCase, specsByProductId);
        Map<String, String> coolerSpecs = specsFor(cooler, specsByProductId);

        // 1. CPU <-> Mainboard: Socket
        String cpuSocket = cpuSpecs.get("socket");
        String mbSocket = mbSpecs.get("socket");
        if (hasText(cpuSocket) && hasText(mbSocket) && !cpuSocket.equalsIgnoreCase(mbSocket)) {
            addError(result, "SOCKET_MISMATCH",
                    "Socket CPU (" + cpuSocket + ") không khớp với Socket Mainboard (" + mbSocket + ").",
                    List.of("CPU", "MAINBOARD"));
        }

        // 2. RAM <-> Mainboard: RAM type (DDR4/DDR5)
        String ramType = ramSpecs.get("ram_type");
        String mbRamType = mbSpecs.get("ram_type");
        if (hasText(ramType) && hasText(mbRamType) && !matchesAnyToken(ramType, mbRamType)) {
            addError(result, "RAM_MAINBOARD_MISMATCH",
                    "RAM chuẩn " + ramType + " không tương thích với Mainboard chỉ hỗ trợ " + mbRamType + ".",
                    List.of("RAM", "MAINBOARD"));
        }

        // 3. RAM <-> CPU: RAM type support
        String cpuRamType = cpuSpecs.get("ram_type");
        if (hasText(ramType) && hasText(cpuRamType) && !matchesAnyToken(ramType, cpuRamType)) {
            addError(result, "RAM_CPU_MISMATCH",
                    "RAM chuẩn " + ramType + " không được CPU hỗ trợ (CPU hỗ trợ: " + cpuRamType + ").",
                    List.of("RAM", "CPU"));
        }

        // 4. Mainboard <-> Case: Form Factor
        String mbFormFactor = mbSpecs.get("form_factor");
        String caseSupportedFactors = caseSpecs.get("supported_form_factors");
        if (hasText(mbFormFactor) && hasText(caseSupportedFactors)
                && !matchesFormFactor(mbFormFactor, caseSupportedFactors)) {
            addError(result, "FORM_FACTOR_MISMATCH",
                    "Mainboard chuẩn " + mbFormFactor + " không lắp vừa Vỏ Case (Case hỗ trợ: " + caseSupportedFactors + ").",
                    List.of("MAINBOARD", "CASE"));
        }

        // 5. GPU <-> Case: GPU Length (mm)
        Integer gpuLength = parsePositiveInt(gpuSpecs.get("gpu_length_mm"));
        Integer maxGpuLength = parsePositiveInt(caseSpecs.get("max_gpu_length_mm"));
        if (gpuLength != null && maxGpuLength != null && gpuLength > maxGpuLength) {
            addError(result, "GPU_LENGTH_EXCEEDED",
                    "Chiều dài Card đồ họa (" + gpuLength + "mm) vượt quá giới hạn Vỏ Case (" + maxGpuLength + "mm).",
                    List.of("GPU", "CASE"));
        }

        // 6. Cooler <-> CPU: Supported Sockets
        String coolerSockets = coolerSpecs.get("supported_sockets");
        if (hasText(cpuSocket) && hasText(coolerSockets) && !matchesAnyToken(cpuSocket, coolerSockets)) {
            addError(result, "COOLER_SOCKET_MISMATCH",
                    "Tản nhiệt không hỗ trợ Socket " + cpuSocket + " của CPU (hỗ trợ: " + coolerSockets + ").",
                    List.of("COOLER", "CPU"));
        }

        // 7. Cooler <-> Case: Cooler Height (mm)
        Integer coolerHeight = parsePositiveInt(coolerSpecs.get("cooler_height_mm"));
        Integer maxCoolerHeight = parsePositiveInt(caseSpecs.get("max_cooler_height_mm"));
        if (coolerHeight != null && maxCoolerHeight != null && coolerHeight > maxCoolerHeight) {
            addError(result, "COOLER_HEIGHT_EXCEEDED",
                    "Chiều cao Tản nhiệt (" + coolerHeight + "mm) vượt quá giới hạn Vỏ Case (" + maxCoolerHeight + "mm).",
                    List.of("COOLER", "CASE"));
        }

        // 8. Cooler TDP vs CPU TDP
        Integer cpuTdp = parsePositiveInt(cpuSpecs.get("tdp_watt"));
        Integer coolerTdpSupport = parsePositiveInt(coolerSpecs.get("tdp_support_watt"));
        if (cpuTdp != null && coolerTdpSupport != null && coolerTdpSupport < cpuTdp) {
            addWarning(result, "COOLER_TDP_LOW",
                    "Tản nhiệt hỗ trợ tối đa " + coolerTdpSupport + "W, thấp hơn TDP của CPU (" + cpuTdp + "W).",
                    List.of("COOLER", "CPU"));
        }

        // 9. Estimated Wattage & PSU Check
        int cpuWatt = cpuTdp != null ? cpuTdp : 0;
        Integer gpuTdp = parsePositiveInt(gpuSpecs.get("tdp_watt"));
        int gpuWatt = gpuTdp != null ? gpuTdp : 0;
        int estimatedWattage = cpuWatt + gpuWatt + BASE_SYSTEM_OVERHEAD_WATT;

        Integer gpuRecommendedPsu = parsePositiveInt(gpuSpecs.get("recommended_psu_watt"));
        int calcRecommendedPsu = roundUpTo50((int) Math.ceil(estimatedWattage * 1.25));
        int recommendedPsu = Math.max(calcRecommendedPsu, gpuRecommendedPsu != null ? gpuRecommendedPsu : 0);

        result.setEstimatedWattage(estimatedWattage);
        result.setRecommendedPsuWattage(recommendedPsu);

        Integer psuWattage = parsePositiveInt(psuSpecs.get("psu_wattage"));
        if (psuWattage != null) {
            if (psuWattage < estimatedWattage) {
                addError(result, "PSU_INSUFFICIENT",
                        "Công suất nguồn (" + psuWattage + "W) thấp hơn công suất tiêu thụ ước tính (" + estimatedWattage + "W).",
                        List.of("PSU"));
            } else if (psuWattage < recommendedPsu) {
                addWarning(result, "PSU_BELOW_RECOMMENDED",
                        "Công suất nguồn (" + psuWattage + "W) thấp hơn mức khuyến nghị (" + recommendedPsu + "W) để hệ thống vận hành ổn định.",
                        List.of("PSU"));
            }
        }

        result.setCompatible(result.getErrors().isEmpty());
        return result;
    }

    private Map<Integer, Map<String, String>> loadSpecsMap(List<Integer> productIds) {
        Map<Integer, Map<String, String>> map = new HashMap<>();
        if (productIds.isEmpty()) {
            return map;
        }
        List<ProductSpecification> specs = productSpecificationRepository.findByProductIdIn(productIds);
        for (ProductSpecification spec : specs) {
            if (spec.getProduct() == null || spec.getProduct().getId() == null
                    || spec.getSpecKey() == null || spec.getSpecValue() == null) {
                continue;
            }
            map.computeIfAbsent(spec.getProduct().getId(), k -> new HashMap<>())
                    .put(spec.getSpecKey().trim().toLowerCase(Locale.ROOT), spec.getSpecValue().trim());
        }
        return map;
    }

    private Map<String, String> specsFor(SelectedComponent component, Map<Integer, Map<String, String>> specsByProductId) {
        if (component == null || component.product() == null || component.product().getId() == null) {
            return Map.of();
        }
        return specsByProductId.getOrDefault(component.product().getId(), Map.of());
    }

    private boolean matchesAnyToken(String target, String supportedList) {
        String normalizedTarget = normalizeToken(target);
        for (String token : splitTokens(supportedList)) {
            if (normalizedTarget.equals(normalizeToken(token))) {
                return true;
            }
        }
        return false;
    }

    private boolean matchesFormFactor(String mbFormFactor, String supportedList) {
        String normalizedMb = normalizeFormFactor(mbFormFactor);
        for (String token : splitTokens(supportedList)) {
            if (normalizedMb.equals(normalizeFormFactor(token))) {
                return true;
            }
        }
        return false;
    }

    private String normalizeFormFactor(String raw) {
        String t = normalizeToken(raw);
        if (t.equals("matx") || t.equals("m-atx") || t.equals("microatx") || t.equals("micro-atx")) {
            return "micro-atx";
        }
        if (t.equals("itx") || t.equals("miniitx") || t.equals("mini-itx")) {
            return "mini-itx";
        }
        if (t.equals("eatx") || t.equals("e-atx") || t.equals("extended-atx")) {
            return "e-atx";
        }
        return t;
    }

    private List<String> splitTokens(String raw) {
        if (raw == null) {
            return List.of();
        }
        return Arrays.stream(raw.split("[,/;]"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
    }

    private String normalizeToken(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
    }

    private Integer parsePositiveInt(String raw) {
        if (!hasText(raw)) {
            return null;
        }
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.isEmpty()) {
            return null;
        }
        try {
            int val = Integer.parseInt(digits);
            return val > 0 ? val : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private int roundUpTo50(int value) {
        if (value <= 0) {
            return 0;
        }
        return ((value + 49) / 50) * 50;
    }

    private boolean hasText(String s) {
        return s != null && !s.isBlank();
    }

    private void addError(CompatibilityResultDto result, String code, String message, List<String> slots) {
        result.getErrors().add(new CompatibilityIssueDto("ERROR", code, message, slots));
    }

    private void addWarning(CompatibilityResultDto result, String code, String message, List<String> slots) {
        result.getWarnings().add(new CompatibilityIssueDto("WARNING", code, message, slots));
    }
}
