package com.haina.mall.model;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 站内提醒
 */
@Data
@TableName("reminder")
public class Reminder implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Integer id;

    private Integer userId;

    private Integer petId;

    private String type;

    private String title;

    private String content;

    private LocalDate remindDate;

    /** 0未读 1已读 */
    private Integer status;

    private String channel;

    private LocalDateTime createdAt;
}
