package com.mtroom.system.user.dto;

import lombok.Data;

@Data
public class UserProfileUpdateRequest {
    private String realName;
    private String phone;
    private String email;
}
