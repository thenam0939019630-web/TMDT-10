package com.group4.ecommerceplatform.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "brands")
public class Brand {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Integer id;

    @NotBlank(message = "Tên thương hiệu không được để trống")
    @Size(min = 2, max = 150, message = "Tên thương hiệu phải có từ 2 đến 150 ký tự")
    @Column(name = "name", columnDefinition = "NVARCHAR(150)", nullable = false, unique = true)
    private String name;

    @NotBlank(message = "Slug thương hiệu không được để trống")
    @Size(max = 150)
    @Column(name = "slug", length = 150, nullable = false, unique = true)
    private String slug;

    @Column(name = "logo_url", columnDefinition = "NVARCHAR(500)")
    private String logoUrl;

    @Column(name = "description", columnDefinition = "NVARCHAR(500)")
    private String description;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive = true;

    @OneToMany(mappedBy = "brand", fetch = FetchType.LAZY)
    @JsonIgnore
    private List<Product> products = new ArrayList<>();

    public Brand(String name, String slug) {
        this.name = name;
        this.slug = slug;
    }
}
