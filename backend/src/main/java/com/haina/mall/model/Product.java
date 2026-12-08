package com.haina.mall.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;

/**
 * <p>
 * 商品SPU表
 * </p>
 *
 * 【毛球日记改造】新增 petType / lifeStage 两个字段，对应 pet-schema.sql 的 ALTER 语句
 *
 * @author Yee
 * @since 2026-07-14
 */
@ToString
@Getter
@Setter
public class Product implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    /**
     * 分类ID
     */
    private Integer categoryId;

    /**
     * 适用宠物：犬 / 猫 / 通用
     */
    private String petType;

    /**
     * 适用阶段：幼年 / 成年 / 老年 / 全阶段
     */
    private String lifeStage;

    /**
     * 品牌ID，0表示无品牌
     */
    private Integer brandId;

    /**
     * 商品名称
     */
    private String name;

    /**
     * 副标题
     */
    private String subtitle;

    /**
     * 主图URL
     */
    private String mainImage;

    /**
     * 售价
     */
    private BigDecimal price;

    /**
     * 原价
     */
    private BigDecimal originalPrice;

    /**
     * 库存
     */
    private Integer stock;

    /**
     * 销量
     */
    private Integer sales;

    /**
     * 评分
     */
    private BigDecimal rating;

    /**
     * 评价数
     */
    private Integer reviewCount;

    /**
     * 商品详情描述
     */
    private String description;

    /**
     * 标签(爆款/新品/热卖/限时)
     */
    private String tag;

    /**
     * 状态: 0-下架 1-上架
     */
    private Byte status;

    /**
     * 排序
     */
    private Integer sortOrder;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
