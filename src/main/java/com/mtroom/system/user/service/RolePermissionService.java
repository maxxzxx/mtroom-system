package com.mtroom.system.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mtroom.system.common.BizException;
import com.mtroom.system.common.ErrorCode;
import com.mtroom.system.user.dto.RolePermissionDetailResponse;
import com.mtroom.system.user.dto.RolePermissionMetaResponse;
import com.mtroom.system.user.entity.RolePermission;
import com.mtroom.system.user.entity.SysPermission;
import com.mtroom.system.user.entity.SysRole;
import com.mtroom.system.user.mapper.RolePermissionMapper;
import com.mtroom.system.user.mapper.SysPermissionMapper;
import com.mtroom.system.user.mapper.SysRoleMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class RolePermissionService {

    private final SysRoleMapper sysRoleMapper;
    private final SysPermissionMapper sysPermissionMapper;
    private final RolePermissionMapper rolePermissionMapper;

    public RolePermissionService(SysRoleMapper sysRoleMapper,
                                 SysPermissionMapper sysPermissionMapper,
                                 RolePermissionMapper rolePermissionMapper) {
        this.sysRoleMapper = sysRoleMapper;
        this.sysPermissionMapper = sysPermissionMapper;
        this.rolePermissionMapper = rolePermissionMapper;
    }

    @Transactional
    public RolePermissionMetaResponse meta() {
        ensurePermissionDataInitialized();
        List<SysRole> roles = sysRoleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                .orderByAsc(SysRole::getId));
        List<SysPermission> permissions = sysPermissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                .orderByAsc(SysPermission::getCategory, SysPermission::getSortOrder, SysPermission::getId));

        return RolePermissionMetaResponse.builder()
                .roles(roles.stream().map(role -> RolePermissionMetaResponse.RoleItem.builder()
                        .id(role.getId())
                        .roleCode(role.getRoleCode())
                        .roleName(role.getRoleName())
                        .build()).toList())
                .permissions(permissions.stream().map(perm -> RolePermissionMetaResponse.PermissionItem.builder()
                        .permissionCode(perm.getPermissionCode())
                        .permissionName(perm.getPermissionName())
                        .category(perm.getCategory())
                        .sortOrder(perm.getSortOrder())
                        .build()).toList())
                .build();
    }

    @Transactional
    public RolePermissionDetailResponse detail(Long roleId) {
        ensurePermissionDataInitialized();
        SysRole role = sysRoleMapper.selectById(roleId);
        if (role == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "角色不存在");
        }
        List<String> codes = sysRoleMapper.findPermissionCodesByRoleId(roleId);
        return RolePermissionDetailResponse.builder()
                .roleId(role.getId())
                .roleCode(role.getRoleCode())
                .roleName(role.getRoleName())
                .permissionCodes(codes)
                .build();
    }

    @Transactional
    public void update(Long roleId, List<String> permissionCodes) {
        ensurePermissionDataInitialized();
        SysRole role = sysRoleMapper.selectById(roleId);
        if (role == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "角色不存在");
        }
        if ("ADMIN".equals(role.getRoleCode())) {
            throw new BizException(ErrorCode.FORBIDDEN.getCode(), "管理员权限不可更改");
        }

        List<SysPermission> permissions = sysPermissionMapper.selectList(new LambdaQueryWrapper<SysPermission>());
        Map<String, Long> permissionIdMap = permissions.stream()
                .collect(Collectors.toMap(SysPermission::getPermissionCode, SysPermission::getId));

        List<String> safeCodes = permissionCodes == null ? List.of() : permissionCodes.stream().distinct().toList();
        for (String code : safeCodes) {
            if (!permissionIdMap.containsKey(code)) {
                throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "无效权限: " + code);
            }
        }

        rolePermissionMapper.delete(new LambdaQueryWrapper<RolePermission>()
                .eq(RolePermission::getRoleId, roleId));

        for (String code : safeCodes) {
            RolePermission relation = new RolePermission();
            relation.setRoleId(roleId);
            relation.setPermissionId(permissionIdMap.get(code));
            rolePermissionMapper.insert(relation);
        }
    }

    @Transactional
    public void ensurePermissionDataInitialized() {
        List<SysPermission> existing = sysPermissionMapper.selectList(new LambdaQueryWrapper<SysPermission>());
        Map<String, SysPermission> existingMap = existing.stream()
                .collect(Collectors.toMap(SysPermission::getPermissionCode, p -> p, (left, right) -> left, HashMap::new));

        for (PermissionCatalog.PermissionDef def : PermissionCatalog.PERMISSIONS) {
            if (!existingMap.containsKey(def.code())) {
                SysPermission permission = new SysPermission();
                permission.setPermissionCode(def.code());
                permission.setPermissionName(def.name());
                permission.setCategory(def.category());
                permission.setSortOrder(def.sortOrder());
                sysPermissionMapper.insert(permission);
                existingMap.put(def.code(), permission);
            }
        }

        List<SysRole> roles = sysRoleMapper.selectList(new LambdaQueryWrapper<>());
        for (SysRole role : roles) {
            List<RolePermission> rolePermissions = rolePermissionMapper.selectList(new LambdaQueryWrapper<RolePermission>()
                    .eq(RolePermission::getRoleId, role.getId()));
            if (!rolePermissions.isEmpty()) {
                continue;
            }
            List<String> defaults = new ArrayList<>(PermissionCatalog.DEFAULT_ROLE_PERMISSIONS.getOrDefault(role.getRoleCode(), List.of()));
            for (String code : defaults) {
                SysPermission permission = existingMap.get(code);
                if (permission == null) {
                    continue;
                }
                RolePermission relation = new RolePermission();
                relation.setRoleId(role.getId());
                relation.setPermissionId(permission.getId());
                rolePermissionMapper.insert(relation);
            }
        }
    }

    @Transactional(readOnly = true)
    public List<String> resolvePermissionsByRoleCodes(List<String> roleCodes) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            return List.of();
        }
        List<SysRole> roles = sysRoleMapper.selectList(new LambdaQueryWrapper<SysRole>()
                .in(SysRole::getRoleCode, roleCodes));
        if (roles.isEmpty()) {
            return List.of();
        }
        Set<Long> roleIds = roles.stream().map(SysRole::getId).collect(Collectors.toSet());
        List<RolePermission> links = rolePermissionMapper.selectList(new LambdaQueryWrapper<RolePermission>()
                .in(RolePermission::getRoleId, roleIds));
        if (links.isEmpty()) {
            return List.of();
        }
        Set<Long> permissionIds = links.stream().map(RolePermission::getPermissionId).collect(Collectors.toSet());
        if (permissionIds.isEmpty()) {
            return List.of();
        }
        List<SysPermission> permissions = sysPermissionMapper.selectList(new LambdaQueryWrapper<SysPermission>()
                .in(SysPermission::getId, permissionIds));
        return permissions.stream().map(SysPermission::getPermissionCode).distinct().sorted().toList();
    }
}
