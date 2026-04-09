package com.mtroom.system.user.controller;

import com.mtroom.system.common.ApiResponse;
import com.mtroom.system.user.dto.RolePermissionDetailResponse;
import com.mtroom.system.user.dto.RolePermissionMetaResponse;
import com.mtroom.system.user.dto.RolePermissionUpdateRequest;
import com.mtroom.system.user.service.RolePermissionService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/role-permissions")
@PreAuthorize("hasAuthority('role.manage')")
public class RolePermissionController {

    private final RolePermissionService rolePermissionService;

    public RolePermissionController(RolePermissionService rolePermissionService) {
        this.rolePermissionService = rolePermissionService;
    }

    @GetMapping("/meta")
    public ApiResponse<RolePermissionMetaResponse> meta() {
        return ApiResponse.success(rolePermissionService.meta());
    }

    @GetMapping("/{roleId}")
    public ApiResponse<RolePermissionDetailResponse> detail(@PathVariable Long roleId) {
        return ApiResponse.success(rolePermissionService.detail(roleId));
    }

    @PutMapping("/{roleId}")
    public ApiResponse<Void> update(@PathVariable Long roleId,
                                    @RequestBody RolePermissionUpdateRequest req) {
        rolePermissionService.update(roleId, req == null ? null : req.getPermissionCodes());
        return ApiResponse.success();
    }
}
