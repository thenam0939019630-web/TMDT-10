package com.group4.ecommerceplatform.services.admin.impl;
import java.math.BigDecimal;
import java.util.*;

/** Type/category constraints for known technical keys; custom descriptive keys remain extensible. */
public final class SpecificationRules {
    private SpecificationRules(){}
    private static final Map<String,Set<String>> KEYS=Map.of(
        "CPU",Set.of("socket","cores_threads","boost_clock","tdp_watt","ram_type"),
        "GPU",Set.of("vram","vram_type","tdp_watt","recommended_psu_watt","gpu_length_mm"),
        "MAINBOARD",Set.of("socket","chipset","ram_type","form_factor","m2_slots"),
        "RAM",Set.of("ram_type","capacity_gb","ram_bus","cas_latency"),
        "SSD",Set.of("capacity_gb","interface","read_speed","write_speed"),
        "HDD",Set.of("capacity_gb","interface","rpm","cache_mb"),
        "PSU",Set.of("psu_wattage","efficiency_rating","modular_type"),
        "CASE",Set.of("supported_form_factors","max_gpu_length_mm","max_cooler_height_mm"),
        "COOLER",Set.of("cooler_type","supported_sockets","cooler_height_mm","radiator_size_mm","tdp_support_watt"),
        "ACCESSORY",Set.of("thermal_conductivity","weight_g","fan_size_mm","fan_speed_rpm","noise_level_dba"));
    private static final Set<String> NUMBERS=Set.of("boost_clock","tdp_watt","vram","recommended_psu_watt","gpu_length_mm","m2_slots","capacity_gb","ram_bus","read_speed","write_speed","rpm","cache_mb","psu_wattage","max_gpu_length_mm","max_cooler_height_mm","cooler_height_mm","radiator_size_mm","tdp_support_watt","thermal_conductivity","weight_g","fan_size_mm","fan_speed_rpm","noise_level_dba");
    public static void validate(String category,String key,String value){
        if(category==null||key==null||value==null)throw new IllegalArgumentException("Thông số không hợp lệ");
        String c=category.toUpperCase(Locale.ROOT);
        if(KEYS.containsKey(c)&&KEYS.values().stream().anyMatch(s->s.contains(key))&&!KEYS.get(c).contains(key))
            throw new IllegalArgumentException("Thông số "+key+" không thuộc danh mục "+c);
        if(NUMBERS.contains(key)){
            try{if(!value.matches("[0-9]+(\\.[0-9]+)?"))throw new NumberFormatException();
                BigDecimal n=new BigDecimal(value);if(n.signum()<0||(!"m2_slots".equals(key)&&n.signum()==0)||n.compareTo(new BigDecimal("10000000"))>0)throw new NumberFormatException();
                if(!Set.of("boost_clock","thermal_conductivity","noise_level_dba","weight_g").contains(key)&&n.stripTrailingZeros().scale()>0)throw new NumberFormatException();
            }catch(NumberFormatException e){throw new IllegalArgumentException("Thông số "+key+" cần giá trị số hợp lệ");}
        }
        String upper=value.toUpperCase(Locale.ROOT);
        if(key.equals("ram_type")&&!upper.matches("DDR[2-6](\\s*,\\s*DDR[2-6])*"))throw new IllegalArgumentException("Chuẩn RAM phải dạng DDR4 hoặc DDR5");
        if(key.equals("cores_threads")&&!value.matches("[1-9][0-9]*\\s*/\\s*[1-9][0-9]*"))throw new IllegalArgumentException("Số nhân / luồng không hợp lệ");
        if((key.equals("socket")||key.equals("supported_sockets"))&&!upper.matches("[A-Z0-9+_-]+(\\s*,\\s*[A-Z0-9+_-]+)*"))throw new IllegalArgumentException("Socket không hợp lệ");
    }
}
