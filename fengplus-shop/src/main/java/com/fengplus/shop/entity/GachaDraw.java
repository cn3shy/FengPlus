package com.fengplus.shop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("fp_gacha_draw")
public class GachaDraw {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long userId;

    private String requestId;

    private Long goodsId;

    private String goodsName;

    private String goodsImageUrl;

    private String goodsDescription;

    private Integer originalPrice;

    private Integer pointsCost;

    private Integer drawWeight;

    private Long totalWeight;

    private BigDecimal probabilityPercent;

    private Long orderId;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
