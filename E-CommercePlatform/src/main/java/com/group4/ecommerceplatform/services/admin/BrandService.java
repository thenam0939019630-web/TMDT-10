package com.group4.ecommerceplatform.services.admin;

import com.group4.ecommerceplatform.entities.Brand;

import java.util.List;

public interface BrandService {
    List<Brand> getAllBrands();
    Brand getBrandById(Integer id);
    Brand saveBrand(Brand brand);
    void toggleBrandStatus(Integer id);
    void deleteBrand(Integer id);
}
