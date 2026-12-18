package com.fengplus.shop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("fp_mail_delivery")
public class MailDelivery {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String idempotencyKey;

    private Long orderId;

    private String kind;

    private String recipient;

    private String subject;

    private String contentText;

    private String status;

    private Integer attemptCount;

    private String lastError;

    private LocalDateTime sentAt;

    private Long createdBy;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
