package com.fengplus.task.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("fp_points_account")
public class PointsAccount {

    @TableId(type = IdType.INPUT)
    private Long userId;

    private Integer balance;

    private LocalDateTime updatedAt;
}
