package com.mtroom.system.user.dto;

import lombok.Data;

@Data
public class UserManageUpdateRequest {
    private String realName;
    private String phone;
    private String email;
    private String newPassword;
    private String userType;
    private String roleCode;
}
