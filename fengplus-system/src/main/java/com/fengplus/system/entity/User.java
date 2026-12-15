package com.fengplus.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("fp_user")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String shyidSub;

    private String username;

    private String nickname;

    private String avatarUrl;

    private String email;

    private String shyidRoles;

    private Integer isAdmin;

    private String status;

    private Integer streakDays;

    private LocalDate lastRecordDate;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
