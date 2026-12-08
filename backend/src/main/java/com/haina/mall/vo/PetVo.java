package com.haina.mall.vo;

import com.haina.mall.model.Pet;
import com.haina.mall.model.PetVaccine;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.time.LocalDate;
import java.util.List;

/**
 * 宠物档案 + 计算字段 + 疫苗记录
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class PetVo extends Pet {

    /** 月龄，由生日推算 */
    private Integer ageMonth;

    /** 幼年 / 成年 / 老年 / 未知 */
    private String lifeStage;

    private List<PetVaccine> vaccines;

    private Integer vaccineCount;

    /** 最近一次待办到期日 */
    private LocalDate nextDate;

    private String nextType;
}
