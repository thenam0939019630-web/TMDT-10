package com.group4.ecommerceplatform.support;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
@RequiredArgsConstructor
@RequestMapping("/staff/products")
public class AdviceController {
    private final JdbcTemplate db;

    @GetMapping
    Object search(@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="0") int category) {
        return Map.of("categories",db.queryForList("SELECT id,name FROM categories WHERE is_active=TRUE ORDER BY name"),
            "products",db.queryForList("""
                SELECT p.id,p.name,p.price,p.stock_quantity,b.name brand,p.short_specs
                FROM products p JOIN brands b ON b.id=p.brand_id JOIN categories c ON c.id=p.category_id
                WHERE p.is_active=TRUE AND c.is_active=TRUE AND b.is_active=TRUE AND LOWER(p.name) LIKE ?
                AND (?=0 OR p.category_id=?) ORDER BY p.name
                ""","%"+q.strip().toLowerCase(Locale.ROOT)+"%",category,category));
    }

    @GetMapping("/{id}")
    Object specs(@PathVariable int id) {
        return db.queryForList("""
            SELECT s.spec_name,s.spec_value,s.spec_unit FROM product_specifications s
            JOIN products p ON p.id=s.product_id JOIN categories c ON c.id=p.category_id JOIN brands b ON b.id=p.brand_id
            WHERE p.id=? AND p.is_active=TRUE AND c.is_active=TRUE AND b.is_active=TRUE ORDER BY s.sort_order
            """,id);
    }
}
