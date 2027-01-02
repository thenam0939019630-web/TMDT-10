package com.group4.ecommerceplatform.services.client.impl;

import com.group4.ecommerceplatform.dto.CompatibilityResultDto;
import com.group4.ecommerceplatform.dto.PcBuildSaveRequestDto;
import com.group4.ecommerceplatform.dto.PcBuildSelectionItemDto;
import com.group4.ecommerceplatform.entities.PcBuild;
import com.group4.ecommerceplatform.entities.PcBuildItem;
import com.group4.ecommerceplatform.entities.Product;
import com.group4.ecommerceplatform.entities.User;
import com.group4.ecommerceplatform.exceptions.NotFoundException;
import com.group4.ecommerceplatform.repositories.PcBuildRepository;
import com.group4.ecommerceplatform.repositories.ProductRepository;
import com.group4.ecommerceplatform.repositories.UserRepository;
import com.group4.ecommerceplatform.services.client.CartService;
import com.group4.ecommerceplatform.services.client.PcBuilderService;
import com.group4.ecommerceplatform.services.client.PcCompatibilityService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class PcBuilderServiceImpl implements PcBuilderService {

    private static final List<SlotDefinition> SLOT_DEFINITIONS = List.of(
            new SlotDefinition("CPU", "Vi xử lý (CPU)", "memory", true, false),
            new SlotDefinition("MAINBOARD", "Bo mạch chủ (Mainboard)", "developer_board", true, false),
            new SlotDefinition("RAM", "Bộ nhớ trong (RAM)", "sd_storage", true, true),
            new SlotDefinition("GPU", "Card đồ họa (GPU/VGA)", "videogame_asset", false, false),
            new SlotDefinition("SSD", "Ổ cứng SSD", "hard_drive", false, true),
            new SlotDefinition("HDD", "Ổ cứng HDD", "storage", false, true),
            new SlotDefinition("PSU", "Nguồn máy tính (PSU)", "bolt", true, false),
            new SlotDefinition("CASE", "Vỏ máy tính (Case)", "dns", true, false),
            new SlotDefinition("COOLER", "Tản nhiệt (Cooler)", "mode_fan", false, false),
            new SlotDefinition("ACCESSORY", "Phụ kiện PC", "extension", false, true)
    );

    private static final Map<String, SlotDefinition> SLOT_BY_CODE;

    static {
        Map<String, SlotDefinition> map = new LinkedHashMap<>();
        for (SlotDefinition def : SLOT_DEFINITIONS) {
            map.put(def.code(), def);
        }
        SLOT_BY_CODE = Collections.unmodifiableMap(map);
    }

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private PcBuildRepository pcBuildRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PcCompatibilityService pcCompatibilityService;

    @Autowired
    @Qualifier("clientCartService")
    private CartService cartService;

    @Override
    public List<SlotDefinition> getSlotDefinitions() {
        return SLOT_DEFINITIONS;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, List<Product>> getCatalogBySlots() {
        Map<String, List<Product>> catalog = new LinkedHashMap<>();
        for (SlotDefinition def : SLOT_DEFINITIONS) {
            catalog.put(def.code(), new ArrayList<>());
        }
        List<Product> activeProducts = productRepository.findByIsActiveTrueOrderByPriceAsc();
        for (Product product : activeProducts) {
            if (product.getCategory() == null || product.getCategory().getCode() == null) {
                continue;
            }
            String code = product.getCategory().getCode().trim().toUpperCase(Locale.ROOT);
            List<Product> bucket = catalog.get(code);
            if (bucket != null) {
                bucket.add(product);
            }
        }
        return catalog;
    }

    @Override
    @Transactional(readOnly = true)
    public CompatibilityResultDto evaluateSelection(List<PcBuildSelectionItemDto> selections) {
        Map<String, PcCompatibilityService.SelectedComponent> resolved = resolveAndValidateSelections(selections, false);
        return pcCompatibilityService.checkCompatibility(resolved);
    }

    @Override
    @Transactional
    public PcBuild saveBuild(Integer userId, PcBuildSaveRequestDto request) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("Vui lòng đăng nhập để lưu cấu hình PC");
        }
        if (request == null) {
            throw new IllegalArgumentException("Dữ liệu cấu hình không hợp lệ");
        }

        String name = request.getName() == null ? "" : request.getName().trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng nhập tên cấu hình PC");
        }
        if (name.length() > 255) {
            throw new IllegalArgumentException("Tên cấu hình không được vượt quá 255 ký tự");
        }

        String purpose = request.getPurpose() == null ? null : request.getPurpose().trim();
        if (purpose != null && purpose.isEmpty()) {
            purpose = null;
        }
        if (purpose != null && purpose.length() > 100) {
            throw new IllegalArgumentException("Mục đích sử dụng không được vượt quá 100 ký tự");
        }

        Map<String, PcCompatibilityService.SelectedComponent> resolved =
                resolveAndValidateSelections(request.getItems(), true);
        CompatibilityResultDto result = pcCompatibilityService.checkCompatibility(resolved);

        PcBuild build;
        if (request.getBuildId() != null) {
            build = pcBuildRepository.findByIdAndUserId(request.getBuildId(), userId)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy cấu hình PC để cập nhật"));
            build.getItems().clear();
            pcBuildRepository.saveAndFlush(build);
        } else {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new NotFoundException("Không tìm thấy người dùng"));
            build = new PcBuild();
            build.setUser(user);
        }

        build.setName(name);
        build.setPurpose(purpose);
        build.setTotalPrice(result.getTotalPrice());
        build.setEstimatedWattage(result.getEstimatedWattage());

        for (Map.Entry<String, PcCompatibilityService.SelectedComponent> entry : resolved.entrySet()) {
            PcBuildItem item = new PcBuildItem();
            item.setPcBuild(build);
            item.setSlotType(entry.getKey());
            item.setProduct(entry.getValue().product());
            item.setQuantity(entry.getValue().quantity());
            build.getItems().add(item);
        }

        return pcBuildRepository.save(build);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PcBuild> getUserBuilds(Integer userId) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("ID người dùng không hợp lệ");
        }
        List<PcBuild> builds = pcBuildRepository.findByUserIdOrderByUpdatedAtDesc(userId);
        // Initialize lazy items within transaction for Thymeleaf rendering
        for (PcBuild build : builds) {
            build.getItems().size();
        }
        return builds;
    }

    @Override
    @Transactional(readOnly = true)
    public PcBuild getUserBuildDetail(Integer buildId, Integer userId) {
        if (buildId == null || buildId <= 0 || userId == null || userId <= 0) {
            throw new NotFoundException("Không tìm thấy cấu hình PC");
        }
        PcBuild build = pcBuildRepository.findByIdAndUserId(buildId, userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy cấu hình PC"));
        build.getItems().size();
        return build;
    }

    @Override
    @Transactional
    public void deleteUserBuild(Integer buildId, Integer userId) {
        if (buildId == null || buildId <= 0 || userId == null || userId <= 0) {
            throw new NotFoundException("Không tìm thấy cấu hình PC");
        }
        PcBuild build = pcBuildRepository.findByIdAndUserId(buildId, userId)
                .orElseThrow(() -> new NotFoundException("Không tìm thấy cấu hình PC"));
        pcBuildRepository.delete(build);
    }

    @Override
    @Transactional
    public int addSelectionToCart(Integer userId, List<PcBuildSelectionItemDto> selections) {
        if (userId == null || userId <= 0) {
            throw new IllegalArgumentException("Vui lòng đăng nhập để thêm cấu hình vào giỏ hàng");
        }
        Map<String, PcCompatibilityService.SelectedComponent> resolved =
                resolveAndValidateSelections(selections, true);

        int addedCount = 0;
        for (PcCompatibilityService.SelectedComponent sc : resolved.values()) {
            cartService.addProductToCart(userId, sc.product().getId(), sc.quantity());
            addedCount++;
        }
        return addedCount;
    }

    @Override
    @Transactional
    public int addSavedBuildToCart(Integer userId, Integer buildId) {
        PcBuild build = getUserBuildDetail(buildId, userId);
        if (build.getItems() == null || build.getItems().isEmpty()) {
            throw new IllegalArgumentException("Cấu hình PC không có linh kiện nào");
        }
        List<PcBuildSelectionItemDto> selections = build.getItems().stream()
                .map(i -> new PcBuildSelectionItemDto(i.getSlotType(), i.getProduct().getId(), i.getQuantity()))
                .toList();
        return addSelectionToCart(userId, selections);
    }

    private Map<String, PcCompatibilityService.SelectedComponent> resolveAndValidateSelections(
            List<PcBuildSelectionItemDto> selections, boolean requireAtLeastOne) {
        Map<String, PcCompatibilityService.SelectedComponent> resolved = new LinkedHashMap<>();
        if (selections == null || selections.isEmpty()) {
            if (requireAtLeastOne) {
                throw new IllegalArgumentException("Vui lòng chọn ít nhất 1 linh kiện");
            }
            return resolved;
        }

        for (PcBuildSelectionItemDto item : selections) {
            if (item == null || item.getProductId() == null || item.getProductId() <= 0) {
                throw new IllegalArgumentException("Linh kiện hoặc ID sản phẩm không hợp lệ");
            }
            if (item.getSlotType() == null || item.getSlotType().isBlank()) {
                throw new IllegalArgumentException("Loại linh kiện (slot) không hợp lệ");
            }
            String slotCode = item.getSlotType().trim().toUpperCase(Locale.ROOT);
            SlotDefinition slotDef = SLOT_BY_CODE.get(slotCode);
            if (slotDef == null) {
                throw new IllegalArgumentException("Slot linh kiện không được hỗ trợ: " + slotCode);
            }
            if (resolved.containsKey(slotCode)) {
                throw new IllegalArgumentException("Mỗi vị trí linh kiện chỉ chọn tối đa 1 sản phẩm: " + slotCode);
            }

            int qty = item.getQuantity() != null ? item.getQuantity() : 1;
            if (qty <= 0 || qty > 10) {
                throw new IllegalArgumentException("Số lượng linh kiện cho " + slotDef.label() + " phải từ 1 đến 10");
            }
            if (!slotDef.allowMultipleQty() && qty > 1) {
                throw new IllegalArgumentException("Vị trí " + slotDef.label() + " chỉ hỗ trợ số lượng 1");
            }

            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Không tìm thấy linh kiện với ID: " + item.getProductId()));
            if (!Boolean.TRUE.equals(product.getIsActive()) || (product.getCategory() != null && !Boolean.TRUE.equals(product.getCategory().getIsActive())) || (product.getBrand() != null && !Boolean.TRUE.equals(product.getBrand().getIsActive()))) {
                throw new IllegalArgumentException("Linh kiện '" + product.getName() + "' hiện không còn bán");
            }
            String actualCatCode = product.getCategory() != null && product.getCategory().getCode() != null
                    ? product.getCategory().getCode().trim().toUpperCase(Locale.ROOT)
                    : "";
            if (!slotCode.equals(actualCatCode)) {
                throw new IllegalArgumentException("Linh kiện '" + product.getName() + "' không thuộc nhóm " + slotDef.label());
            }

            resolved.put(slotCode, new PcCompatibilityService.SelectedComponent(product, qty));
        }

        if (requireAtLeastOne && resolved.isEmpty()) {
            throw new IllegalArgumentException("Vui lòng chọn ít nhất 1 linh kiện");
        }
        return resolved;
    }
}
