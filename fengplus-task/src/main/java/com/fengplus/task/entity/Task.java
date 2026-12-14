package com.fengplus.task.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("fp_task")
public class Task {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String triggerType;

    private String mealType;

    private String mealRule;

    private Integer targetValue;

    private Integer reward;

    private String repeatType;

    private String status;

    private Integer sortNo;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
