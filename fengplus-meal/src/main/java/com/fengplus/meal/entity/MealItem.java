package com.fengplus.meal.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;

@Data
@TableName("fp_meal_item")
public class MealItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long mealId;

    private String name;

    private String portion;

    private Integer calorie;

    private BigDecimal price;
}
