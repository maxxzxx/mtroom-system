package com.mtroom.system.user.dto;

import lombok.Data;

import java.util.List;

@Data
public class RolePermissionUpdateRequest {
    private List<String> permissionCodes;
}
