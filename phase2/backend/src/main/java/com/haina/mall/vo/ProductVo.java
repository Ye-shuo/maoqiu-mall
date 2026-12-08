package com.haina.mall.vo;

import com.haina.mall.model.ProductFeature;
import com.haina.mall.model.ProductImage;
import com.haina.mall.model.ProductSpec;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ProductVo {
    private Integer id;
    private Integer categoryId;
    private String petType;
    private String lifeStage;
    private Integer brandId;
    private String name;
    private String subtitle;
    private String mainImage;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private Integer stock;
    private Integer sales;
    private BigDecimal rating;
    private Integer reviewCount;
    private String description;
    private String tag;
    private Byte status;
    private Integer sortOrder;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ProductImage> images;
    private List<ProductSpec> specs;
    private List<ProductFeature> features;
}
