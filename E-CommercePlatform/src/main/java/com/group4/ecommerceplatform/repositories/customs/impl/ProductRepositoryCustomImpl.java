package com.group4.ecommerceplatform.repositories.customs.impl;

import com.group4.ecommerceplatform.entities.Brand;
import com.group4.ecommerceplatform.entities.Category;
import com.group4.ecommerceplatform.entities.Product;
import com.group4.ecommerceplatform.repositories.customs.ProductRepositoryCustom;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Repository
public class ProductRepositoryCustomImpl implements ProductRepositoryCustom {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public Page<Product> filterActiveProducts(
            Integer categoryId,
            Integer brandId,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String keyword,
            String sort,
            Pageable pageable) {
        return filterActiveProducts(categoryId,brandId,minPrice,maxPrice,keyword,sort,pageable,null,null);
    }

    @Override
    public Page<Product> filterActiveProducts(Integer categoryId,Integer brandId,BigDecimal minPrice,BigDecimal maxPrice,
            String keyword,String sort,Pageable pageable,String specKey,String specValue) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        // 1. Main query
        CriteriaQuery<Product> query = cb.createQuery(Product.class);
        Root<Product> root = query.from(Product.class);
        Join<Product, Category> categoryJoin = root.join("category", JoinType.LEFT);
        Join<Product, Brand> brandJoin = root.join("brand", JoinType.LEFT);

        List<Predicate> predicates = buildPredicates(cb, root, categoryJoin, brandJoin,
                categoryId, brandId, minPrice, maxPrice, keyword);
        addSpecFilter(cb,query,root,predicates,specKey,specValue);
        query.where(predicates.toArray(new Predicate[0]));
        query.orderBy(buildOrders(cb, root, sort));

        // 2. Count query
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<Product> countRoot = countQuery.from(Product.class);
        Join<Product, Category> countCategoryJoin = countRoot.join("category", JoinType.LEFT);
        Join<Product, Brand> countBrandJoin = countRoot.join("brand", JoinType.LEFT);

        List<Predicate> countPredicates = buildPredicates(cb, countRoot, countCategoryJoin, countBrandJoin,
                categoryId, brandId, minPrice, maxPrice, keyword);
        addSpecFilter(cb,countQuery,countRoot,countPredicates,specKey,specValue);
        countQuery.select(cb.count(countRoot));
        countQuery.where(countPredicates.toArray(new Predicate[0]));
        long total = entityManager.createQuery(countQuery).getSingleResult();

        // Clamp before converting the offset to JPA's int, including huge requested pages.
        int lastPage = total == 0 ? 0 : (int) Math.min(Integer.MAX_VALUE, (total - 1) / pageable.getPageSize());
        Pageable effectivePage = PageRequest.of(Math.min(pageable.getPageNumber(), lastPage), pageable.getPageSize());
        TypedQuery<Product> typedQuery = entityManager.createQuery(query);
        typedQuery.setFirstResult(Math.toIntExact(effectivePage.getOffset()));
        typedQuery.setMaxResults(effectivePage.getPageSize());
        List<Product> content = typedQuery.getResultList();
        return new PageImpl<>(content, effectivePage, total);
    }

    private List<Predicate> buildPredicates(
            CriteriaBuilder cb,
            Root<Product> root,
            Join<Product, Category> categoryJoin,
            Join<Product, Brand> brandJoin,
            Integer categoryId,
            Integer brandId,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            String keyword) {

        List<Predicate> predicates = new ArrayList<>();
        predicates.add(cb.isTrue(root.get("isActive")));
        predicates.add(cb.isTrue(root.get("category").get("isActive")));
        predicates.add(cb.isTrue(root.get("brand").get("isActive")));

        if (categoryId != null) {
            predicates.add(cb.equal(categoryJoin.get("id"), categoryId));
        }

        if (brandId != null) {
            predicates.add(cb.equal(brandJoin.get("id"), brandId));
        }

        if (minPrice != null && minPrice.compareTo(BigDecimal.ZERO) >= 0) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("price"), minPrice));
        }

        if (maxPrice != null && maxPrice.compareTo(BigDecimal.ZERO) >= 0) {
            predicates.add(cb.lessThanOrEqualTo(root.get("price"), maxPrice));
        }

        if (keyword != null && !keyword.trim().isEmpty()) {
            // SQL Server also interprets '[' as a LIKE wildcard; escape the escape character first.
            String literal = keyword.trim().toLowerCase(Locale.ROOT)
                    .replace("!", "!!").replace("%", "!%")
                    .replace("_", "!_").replace("[", "![");
            String likePattern = "%" + literal + "%";
            Predicate nameLike = cb.like(cb.lower(root.get("name")), likePattern, '!');
            Predicate skuLike = cb.like(cb.lower(root.get("sku")), likePattern, '!');
            Predicate shortSpecsLike = cb.like(cb.lower(cb.coalesce(root.get("shortSpecs"), "")), likePattern, '!');
            Predicate brandLike = cb.like(cb.lower(cb.coalesce(brandJoin.get("name"), "")), likePattern, '!');
            Predicate catLike = cb.like(cb.lower(cb.coalesce(categoryJoin.get("name"), "")), likePattern, '!');
            predicates.add(cb.or(nameLike, skuLike, shortSpecsLike, brandLike, catLike));
        }

        return predicates;
    }

    private void addSpecFilter(CriteriaBuilder cb,CriteriaQuery<?> query,Root<Product> root,List<Predicate> predicates,String key,String value){
        if(key==null||key.isBlank()||value==null||value.isBlank())return;
        var sub=query.subquery(Integer.class);
        var spec=sub.from(com.group4.ecommerceplatform.entities.ProductSpecification.class);
        sub.select(cb.literal(1)).where(cb.equal(spec.get("product").get("id"),root.get("id")),
                cb.equal(cb.lower(spec.<String>get("specKey")),key.trim().toLowerCase(Locale.ROOT)),
                cb.equal(cb.lower(spec.<String>get("specValue")),value.trim().toLowerCase(Locale.ROOT)));
        predicates.add(cb.exists(sub));
    }

    private List<Order> buildOrders(CriteriaBuilder cb, Root<Product> root, String sort) {
        String normalized = sort == null ? "newest" : sort.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "price_asc" -> List.of(cb.asc(root.get("price")), cb.asc(root.get("id")));
            case "price_desc" -> List.of(cb.desc(root.get("price")), cb.asc(root.get("id")));
            case "name_asc" -> List.of(cb.asc(root.get("name")), cb.asc(root.get("id")));
            case "updated" -> List.of(cb.desc(root.get("updatedAt")),cb.desc(root.get("id")));
            case "featured" -> List.of(cb.desc(root.get("isFeatured")), cb.desc(root.get("id")));
            default -> List.of(cb.desc(root.get("createdAt")), cb.desc(root.get("id")));
        };
    }
}
