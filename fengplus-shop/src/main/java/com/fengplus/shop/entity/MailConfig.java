package com.fengplus.shop.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("fp_mail_config")
public class MailConfig {

    @TableId(type = IdType.INPUT)
    private Long id;

    private Integer enabled;

    private String host;

    private Integer port;

    private String securityMode;

    private String username;

    private String passwordEncrypted;

    private String fromAddress;

    private String fromName;

    private String recipientAddress;

    private Long updatedBy;

    private LocalDateTime updatedAt;
}
