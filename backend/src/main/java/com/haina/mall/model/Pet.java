package com.haina.mall.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 宠物档案
 */
@Data
@TableName("pet")
public class Pet implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    private Integer userId;

    private String name;

    /** 犬/猫/其他 */
    private String species;

    private String breed;

    /** 0未知 1公 2母 */
    private Integer gender;

    private LocalDate birthday;

    private BigDecimal weight;

    /** 0否 1是 */
    private Integer sterilized;

    private String avatar;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
