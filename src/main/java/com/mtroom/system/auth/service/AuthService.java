package com.mtroom.system.auth.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mtroom.system.auth.dto.LoginRequest;
import com.mtroom.system.auth.dto.LoginResponse;
import com.mtroom.system.auth.dto.RegisterRequest;
import com.mtroom.system.common.BizException;
import com.mtroom.system.common.ErrorCode;
import com.mtroom.system.config.JwtTokenProvider;
import com.mtroom.system.user.entity.SysRole;
import com.mtroom.system.user.entity.SysUser;
import com.mtroom.system.user.entity.UserRole;
import com.mtroom.system.user.mapper.SysRoleMapper;
import com.mtroom.system.user.mapper.SysUserMapper;
import com.mtroom.system.user.mapper.UserRoleMapper;
import com.mtroom.system.user.service.RolePermissionService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class AuthService {

    private final SysUserMapper sysUserMapper;
    private final SysRoleMapper sysRoleMapper;
    private final UserRoleMapper userRoleMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RolePermissionService rolePermissionService;
    private final long expireSeconds;

    public AuthService(SysUserMapper sysUserMapper,
                       SysRoleMapper sysRoleMapper,
                       UserRoleMapper userRoleMapper,
                       PasswordEncoder passwordEncoder,
                       JwtTokenProvider jwtTokenProvider,
                       RolePermissionService rolePermissionService,
                       @Value("${jwt.expire-seconds}") long expireSeconds) {
        this.sysUserMapper = sysUserMapper;
        this.sysRoleMapper = sysRoleMapper;
        this.userRoleMapper = userRoleMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.rolePermissionService = rolePermissionService;
        this.expireSeconds = expireSeconds;
    }

    @Transactional
    public Long register(RegisterRequest req) {
        SysUser exists = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, req.getUsername()));
        if (exists != null) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "用户名已存在");
        }

        SysUser user = new SysUser();
        user.setUsername(req.getUsername());
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        user.setRealName(req.getRealName());
        user.setPhone(req.getPhone());
        user.setEmail(req.getEmail());
        user.setUserType(req.getUserType() == null ? "STUDENT" : req.getUserType());
        user.setStatus("ACTIVE");
        user.setCreditScore(5);
        sysUserMapper.insert(user);

        SysRole role = sysRoleMapper.selectOne(new LambdaQueryWrapper<SysRole>()
                .eq(SysRole::getRoleCode, "USER"));
        if (role != null) {
            UserRole userRole = new UserRole();
            userRole.setUserId(user.getId());
            userRole.setRoleId(role.getId());
            userRoleMapper.insert(userRole);
        }
        return user.getId();
    }

    @Transactional
    public LoginResponse login(LoginRequest req) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, req.getUsername()));
        if (user == null) {
            throw new BizException(ErrorCode.UNAUTHORIZED.getCode(), "账号不存在或已禁用");
        }

        if ("BLACKLISTED".equals(user.getStatus())) {
            if (user.getBannedUntil() == null || user.getBannedUntil().isAfter(LocalDateTime.now())) {
                String bannedUntilStr = user.getBannedUntil() != null 
                    ? user.getBannedUntil().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) 
                    : "永久";
                String reason = user.getBanReason() != null ? user.getBanReason() : "未说明";
                String message = String.format("{\"bannedUntil\":\"%s\",\"reason\":\"%s\"}", 
                    bannedUntilStr, reason);
                throw new BizException(ErrorCode.ACCOUNT_BLACKLISTED.getCode(), message);
            }
            user.setStatus("ACTIVE");
            user.setBannedUntil(null);
            user.setBanReason(null);
            sysUserMapper.updateById(user);
        }

        if (!"ACTIVE".equals(user.getStatus())) {
            throw new BizException(ErrorCode.UNAUTHORIZED.getCode(), "账号不存在或已禁用");
        }

        if (!passwordEncoder.matches(req.getPassword(), user.getPasswordHash())) {
            throw new BizException(ErrorCode.UNAUTHORIZED.getCode(), "用户名或密码错误");
        }

        rolePermissionService.ensurePermissionDataInitialized();
        List<String> roles = sysUserMapper.findRoleCodesByUserId(user.getId());
        List<String> permissions = sysUserMapper.findPermissionCodesByUserId(user.getId());
        String token = jwtTokenProvider.createToken(user.getId(), user.getUsername(), roles, permissions);

        user.setLastLoginAt(LocalDateTime.now());
        sysUserMapper.updateById(user);

        return LoginResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .expiresIn(expireSeconds)
                .userInfo(LoginResponse.UserInfo.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .realName(user.getRealName())
                        .roles(roles)
                        .permissions(permissions)
                        .build())
                .build();
    }

    public LoginResponse.UserInfo me(String username) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }
        rolePermissionService.ensurePermissionDataInitialized();
        return LoginResponse.UserInfo.builder()
                .id(user.getId())
                .username(user.getUsername())
                .realName(user.getRealName())
                .roles(sysUserMapper.findRoleCodesByUserId(user.getId()))
            .permissions(sysUserMapper.findPermissionCodesByUserId(user.getId()))
                .build();
    }
}
