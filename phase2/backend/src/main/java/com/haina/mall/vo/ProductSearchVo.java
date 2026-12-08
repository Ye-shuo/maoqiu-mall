package com.haina.mall.vo;

import lombok.Data;

@Data
public class ProductSearchVo {

    private String keyword;
    private Integer categoryId;
    private Integer brandId;
    private Integer status;

    /** 适用宠物：犬 / 猫 / 通用 */
    private String petType;

    /** 适用阶段：幼年 / 成年 / 老年 / 全阶段 */
    private String lifeStage;

    private int page;
    private int pageSize;

}
