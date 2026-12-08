package com.haina.mall.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 疫苗 / 驱虫 / 体检记录
 */
@Data
@TableName("pet_vaccine")
public class PetVaccine implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    private Integer petId;

    /** 疫苗/驱虫/体检 */
    private String type;

    private String name;

    private LocalDate doneDate;

    /** 下次到期日期：提醒任务据此扫描 */
    private LocalDate nextDate;

    private String hospital;

    private String remark;

    private LocalDateTime createdAt;
}
