package com.mtroom.system.user.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.common.ApiResponse;
import com.mtroom.system.common.BizException;
import com.mtroom.system.common.ErrorCode;
import com.mtroom.system.user.dto.UserBlacklistRequest;
import com.mtroom.system.user.dto.UserCreditDeductRequest;
import com.mtroom.system.user.dto.UserManageUpdateRequest;
import com.mtroom.system.user.dto.UserPasswordUpdateRequest;
import com.mtroom.system.user.dto.UserProfileUpdateRequest;
import com.mtroom.system.user.entity.SysRole;
import com.mtroom.system.user.dto.RoleCreateRequest;
import com.mtroom.system.user.entity.RolePermission;
import com.mtroom.system.user.entity.SysUser;
import com.mtroom.system.user.entity.UserRole;
import com.mtroom.system.user.mapper.SysRoleMapper;
import com.mtroom.system.user.mapper.SysUserMapper;
import com.mtroom.system.user.mapper.UserRoleMapper;
import com.mtroom.system.user.mapper.RolePermissionMapper;
import com.mtroom.system.user.service.UserCreditService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
public class UserController {

    private static final DateTimeFormatter DATETIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final UserRoleMapper userRoleMapper;
    private final RolePermissionMapper rolePermissionMapper;
    private final UserCreditService userCreditService;
    private final PasswordEncoder passwordEncoder;

    public UserController(SysUserMapper sysUserMapper,
                          SysRoleMapper sysRoleMapper,
                          UserRoleMapper userRoleMapper,
                          RolePermissionMapper rolePermissionMapper,
                          UserCreditService userCreditService,
                          PasswordEncoder passwordEncoder) {
        this.sysUserMapper = sysUserMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.userRoleMapper = userRoleMapper;
        this.rolePermissionMapper = rolePermissionMapper;
        this.userCreditService = userCreditService;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('user.manage')")
    public ApiResponse<Page<SysUser>> users(@RequestParam(defaultValue = "1") Integer pageNum,
                                            @RequestParam(defaultValue = "10") Integer pageSize,
                                            @RequestParam(required = false) String username,
                                            @RequestParam(required = false) String status) {
        Page<SysUser> page = sysUserMapper.selectPage(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<SysUser>()
                .like(username != null && !username.isBlank(), SysUser::getUsername, username)
                .eq(status != null && !status.isBlank(), SysUser::getStatus, status)
                .orderByDesc(SysUser::getCreatedAt));
        boolean refreshed = false;
        for (SysUser record : page.getRecords()) {
            if (record.getId() != null && userCreditService.processWeeklyRecoveryIfNeeded(record.getId())) {
                refreshed = true;
            }
        }
        if (refreshed) {
            page = sysUserMapper.selectPage(new Page<>(pageNum, pageSize), new LambdaQueryWrapper<SysUser>()
                    .like(username != null && !username.isBlank(), SysUser::getUsername, username)
                    .eq(status != null && !status.isBlank(), SysUser::getStatus, status)
                    .orderByDesc(SysUser::getCreatedAt));
        }
        for (SysUser record : page.getRecords()) {
            record.setRoles(sysUserMapper.findRoleCodesByUserId(record.getId()));
        }
        return ApiResponse.success(page);
    }

    @PatchMapping("/users/{id}")
    @PreAuthorize("hasAuthority('user.manage')")
    public ApiResponse<Void> updateUser(@PathVariable Long id,
                                        @RequestBody UserManageUpdateRequest req,
                                        Authentication authentication) {
        SysUser target = sysUserMapper.selectById(id);
        if (target == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }

        boolean isAdmin = authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        List<String> targetRoles = sysUserMapper.findRoleCodesByUserId(id);
        boolean targetIsAdmin = targetRoles.stream().anyMatch("ADMIN"::equals);

        if (!isAdmin && targetIsAdmin) {
            throw new BizException(ErrorCode.FORBIDDEN.getCode(), "审批人员不能编辑管理员账号");
        }

        if (req.getRealName() != null) {
            target.setRealName(req.getRealName());
        }
        if (req.getPhone() != null) {
            target.setPhone(req.getPhone());
        }
        if (req.getEmail() != null) {
            target.setEmail(req.getEmail());
        }

        if (req.getNewPassword() != null && !req.getNewPassword().isBlank()) {
            if (req.getNewPassword().length() < 6) {
                throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "新密码长度不能小于6位");
            }
            target.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        }

        if (req.getUserType() != null && !req.getUserType().isBlank()) {
            target.setUserType(req.getUserType());
        }

        if (req.getRoleCode() != null && !req.getRoleCode().isBlank()) {
            if (!isAdmin) {
                throw new BizException(ErrorCode.FORBIDDEN.getCode(), "仅管理员可修改用户角色");
            }
            SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                    .eq(SysRole::getRoleCode, req.getRoleCode()));
            if (role == null) {
                throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "角色不存在");
            }
            userRoleMapper.delete(new LambdaQueryWrapper<UserRole>()
                    .eq(UserRole::getUserId, id));
            UserRole userRole = new UserRole();
            userRole.setUserId(id);
            userRole.setRoleId(role.getId());
            userRoleMapper.insert(userRole);
        }

        sysUserMapper.updateById(target);
        return ApiResponse.success();
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('role.manage')")
    public ApiResponse<List<SysRole>> roles() {
        return ApiResponse.success(sysRoleMapper.selectList(new LambdaQueryWrapper<>()));
    }

    @PostMapping("/roles")
    @PreAuthorize("hasAuthority('role.manage')")
    public ApiResponse<Map<String, Long>> createRole(@Valid @RequestBody RoleCreateRequest req) {
        String roleCode = req.getRoleCode().trim().toUpperCase(Locale.ROOT);
        if (!roleCode.matches("^[A-Z][A-Z0-9_]{1,49}$")) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "角色编码仅支持大写字母、数字、下划线，且长度2-50");
        }
        if ("ADMIN".equals(roleCode)) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "系统内置管理员角色不可新建");
        }

        SysRole exists = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, roleCode));
        if (exists != null) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "角色编码已存在");
        }

        SysRole role = new SysRole();
        role.setRoleCode(roleCode);
        role.setRoleName(req.getRoleName().trim());
        role.setDescription(req.getDescription() == null ? null : req.getDescription().trim());
        sysRoleMapper.insert(role);
        return ApiResponse.success(Map.of("id", role.getId()));
    }

    @DeleteMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('role.manage')")
    @Transactional
    public ApiResponse<Void> deleteRole(@PathVariable Long id,
                                        @RequestParam(defaultValue = "false") Boolean transferToUser) {
        SysRole role = sysRoleMapper.selectById(id);
        if (role == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "角色不存在");
        }
        if ("ADMIN".equals(role.getRoleCode())) {
            throw new BizException(ErrorCode.FORBIDDEN.getCode(), "管理员角色不可删除");
        }

        Long userCount = userRoleMapper.selectCount(new LambdaQueryWrapper<UserRole>()
                .eq(UserRole::getRoleId, id));
        if (userCount != null && userCount > 0) {
            if (!Boolean.TRUE.equals(transferToUser)) {
                throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "该角色下仍有用户，无法删除；可选择迁移到USER后删除");
            }
            if ("USER".equals(role.getRoleCode())) {
                throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "USER角色不可执行迁移删除");
            }
            SysRole userRole = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                    .eq(SysRole::getRoleCode, "USER"));
            if (userRole == null) {
                throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "未找到USER角色，无法迁移用户");
            }
            userRoleMapper.migrateUsersToRole(id, userRole.getId());
            userRoleMapper.deleteByRoleId(id);
        }

        rolePermissionMapper.delete(new LambdaQueryWrapper<RolePermission>()
                .eq(RolePermission::getRoleId, id));
        sysRoleMapper.deleteById(id);
        return ApiResponse.success();
    }

    @GetMapping("/users/me")
    public ApiResponse<Map<String, Object>> myProfile(Authentication authentication) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, authentication.getName()));
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }
        if (user.getId() != null && userCreditService.processWeeklyRecoveryIfNeeded(user.getId())) {
            user = sysUserMapper.selectById(user.getId());
        }
        Map<String, Object> profile = new HashMap<>();
        profile.put("id", user.getId());
        profile.put("username", user.getUsername());
        profile.put("realName", user.getRealName());
        profile.put("phone", user.getPhone());
        profile.put("email", user.getEmail());
        profile.put("userType", user.getUserType());
        profile.put("status", user.getStatus());
        profile.put("creditScore", user.getCreditScore());
        profile.put("bannedUntil", user.getBannedUntil());
        profile.put("creditRuleTip", "信用分低于5分时，系统每周会自动恢复1分，直至恢复到5分。信用分为0时不可预约。");
        return ApiResponse.success(profile);
    }

    @PutMapping("/users/me")
    public ApiResponse<Void> updateMyProfile(Authentication authentication,
                                             @RequestBody UserProfileUpdateRequest req) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, authentication.getName()));
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }
        user.setRealName(req.getRealName() == null ? user.getRealName() : req.getRealName());
        user.setPhone(req.getPhone());
        user.setEmail(req.getEmail());
        sysUserMapper.updateById(user);
        return ApiResponse.success();
    }

    @PutMapping("/users/me/password")
    public ApiResponse<Void> updateMyPassword(Authentication authentication,
                                              @Valid @RequestBody UserPasswordUpdateRequest req) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, authentication.getName()));
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }
        if (!passwordEncoder.matches(req.getOldPassword(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "原密码错误");
        }
        if (req.getNewPassword().length() < 6) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "新密码长度不能小于6位");
        }
        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        sysUserMapper.updateById(user);
        return ApiResponse.success();
    }

    @PatchMapping("/users/{id}/blacklist")
    @PreAuthorize("hasAuthority('user.manage')")
    public ApiResponse<Void> updateBlacklist(@PathVariable Long id,
                                             @Valid @RequestBody UserBlacklistRequest req,
                                             Authentication authentication) {
        SysUser target = sysUserMapper.selectById(id);
        if (target == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }

        SysUser operator = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, authentication.getName()));
        if (operator != null && operator.getId().equals(id)) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "不能对当前登录账号执行拉黑/解封");
        }

        LambdaUpdateWrapper<SysUser> uw = new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, id);

        if (Boolean.TRUE.equals(req.getBlacklisted())) {
            if (req.getBannedUntil() == null || req.getBannedUntil().isBlank()) {
                throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "请设置封禁截止时间");
            }
            LocalDateTime bannedUntil;
            try {
                bannedUntil = LocalDateTime.parse(req.getBannedUntil(), DATETIME_FORMATTER);
            } catch (DateTimeParseException e) {
                throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "封禁截止时间格式错误，应为yyyy-MM-dd HH:mm:ss");
            }
            if (!bannedUntil.isAfter(LocalDateTime.now())) {
                throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "封禁截止时间必须晚于当前时间");
            }
            uw.set(SysUser::getStatus, "BLACKLISTED")
                    .set(SysUser::getBannedUntil, bannedUntil)
                    .set(SysUser::getBanReason, req.getReason());
        } else {
            uw.set(SysUser::getStatus, "ACTIVE")
                    .set(SysUser::getBannedUntil, null)
                    .set(SysUser::getBanReason, null);
        }

        sysUserMapper.update(null, uw);
        return ApiResponse.success();
    }

    @PostMapping("/users/{id}/credit-deduct")
    @PreAuthorize("hasAuthority('user.manage')")
    public ApiResponse<Void> deductCredit(@PathVariable Long id,
                                          @Valid @RequestBody UserCreditDeductRequest req,
                                          Authentication authentication) {
        SysUser target = sysUserMapper.selectById(id);
        if (target == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }
        SysUser operator = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, authentication.getName()));

        userCreditService.deduct(
                id,
                req.getPoints(),
                req.getReasonType(),
                req.getReasonDetail(),
                null,
                operator == null ? null : operator.getId()
        );
        return ApiResponse.success();
    }

    @PostMapping("/users/{id}/credit-add")
    @PreAuthorize("hasAuthority('user.manage')")
    public ApiResponse<Void> addCredit(@PathVariable Long id,
                                       @Valid @RequestBody UserCreditDeductRequest req,
                                       Authentication authentication) {
        SysUser target = sysUserMapper.selectById(id);
        if (target == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }
        SysUser operator = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, authentication.getName()));

        userCreditService.add(
                id,
                req.getPoints(),
                req.getReasonType(),
                req.getReasonDetail(),
                null,
                operator == null ? null : operator.getId()
        );
        return ApiResponse.success();
    }
}
