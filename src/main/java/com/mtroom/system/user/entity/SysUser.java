package com.mtroom.system.user.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("sys_user")
public class SysUser {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;
    private String passwordHash;
    private String realName;
    private String phone;
    private String email;
    private String userType;
    private String status;
    private Integer creditScore;
    private LocalDateTime bannedUntil;
    private String banReason;
    private LocalDateTime lastLoginAt;
    @TableField(exist = false)
    private List<String> roles;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
