package com.fengplus.meal.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("fp_ai_usage")
public class AiUsage {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String model;

    private Integer promptTokens;

    private Integer completionTokens;

    private Integer totalTokens;

    private Integer success;

    private String errorMessage;

    private LocalDateTime createdAt;
}
