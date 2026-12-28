package com.group4.ecommerceplatform.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(
        name = "product_specifications",
        uniqueConstraints = {
                @UniqueConstraint(name = "uq_product_specs_product_key", columnNames = {"product_id", "spec_key"})
        }
)
public class ProductSpecification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    @JsonIgnore
    private Product product;

    @Column(name = "spec_key", length = 100, nullable = false)
    private String specKey;

    @Column(name = "spec_name", columnDefinition = "NVARCHAR(150)", nullable = false)
    private String specName;

    @Column(name = "spec_value", columnDefinition = "NVARCHAR(255)", nullable = false)
    private String specValue;

    @Column(name = "spec_unit", columnDefinition = "NVARCHAR(50)")
    private String specUnit;

    @Column(name = "spec_group", columnDefinition = "NVARCHAR(100)")
    private String specGroup;

    @Column(name = "is_filterable", nullable = false)
    private Boolean isFilterable = false;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    @Transient
    public String getDisplayValue() {
        if (specUnit == null || specUnit.isBlank()) {
            return specValue;
        }
        return specValue + " " + specUnit;
    }
}
