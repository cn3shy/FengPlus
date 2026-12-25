package com.fengplus.meal.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("fp_meal")
public class Meal {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private LocalDate mealDate;

    private String mealType;

    private LocalDateTime mealTime;

    private Integer totalCalorie;

    private BigDecimal totalCost;

    private String remark;

    @TableField("is_backfill")
    private Boolean isBackfill;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
