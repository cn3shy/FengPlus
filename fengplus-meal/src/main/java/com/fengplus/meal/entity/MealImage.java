package com.fengplus.meal.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

@Data
@TableName("fp_meal_image")
public class MealImage {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long mealId;

    private Long fileId;
}
