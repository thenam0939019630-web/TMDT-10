package com.group4.ecommerceplatform.services.client;

import com.group4.ecommerceplatform.dto.CompatibilityResultDto;
import com.group4.ecommerceplatform.dto.PcBuildSaveRequestDto;
import com.group4.ecommerceplatform.dto.PcBuildSelectionItemDto;
import com.group4.ecommerceplatform.entities.PcBuild;
import com.group4.ecommerceplatform.entities.Product;

import java.util.List;
import java.util.Map;

public interface PcBuilderService {

    List<SlotDefinition> getSlotDefinitions();

    Map<String, List<Product>> getCatalogBySlots();

    CompatibilityResultDto evaluateSelection(List<PcBuildSelectionItemDto> selections);

    PcBuild saveBuild(Integer userId, PcBuildSaveRequestDto request);

    List<PcBuild> getUserBuilds(Integer userId);

    PcBuild getUserBuildDetail(Integer buildId, Integer userId);

    void deleteUserBuild(Integer buildId, Integer userId);

    int addSelectionToCart(Integer userId, List<PcBuildSelectionItemDto> selections);

    int addSavedBuildToCart(Integer userId, Integer buildId);

    record SlotDefinition(String code, String label, String icon, boolean required, boolean allowMultipleQty) {}
}
