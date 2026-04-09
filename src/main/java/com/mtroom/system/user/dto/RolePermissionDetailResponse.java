package com.mtroom.system.user.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RolePermissionDetailResponse {
    private Long roleId;
    private String roleCode;
    private String roleName;
    private List<String> permissionCodes;
}
