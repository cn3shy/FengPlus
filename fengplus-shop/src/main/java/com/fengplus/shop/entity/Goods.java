package com.fengplus.shop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("fp_goods")
public class Goods {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String name;

    private String description;

    private String imageUrl;

    private Integer price;

    private Integer stock;

    private Integer drawWeight;

    private String status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
