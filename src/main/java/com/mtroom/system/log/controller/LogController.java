package com.mtroom.system.log.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.common.ApiResponse;
import com.mtroom.system.log.entity.LoginLog;
import com.mtroom.system.log.entity.OperationLog;
import com.mtroom.system.log.mapper.LoginLogMapper;
import com.mtroom.system.log.mapper.OperationLogMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/logs")
@PreAuthorize("hasRole('ADMIN')")
public class LogController {

    private final LoginLogMapper loginLogMapper;
    private final OperationLogMapper operationLogMapper;

    public LogController(LoginLogMapper loginLogMapper, OperationLogMapper operationLogMapper) {
        this.loginLogMapper = loginLogMapper;
        this.operationLogMapper = operationLogMapper;
    }

    @GetMapping("/login")
    public ApiResponse<Page<LoginLog>> loginLogs(@RequestParam(defaultValue = "1") Integer pageNum,
                                                  @RequestParam(defaultValue = "10") Integer pageSize,
                                                  @RequestParam(required = false) String username,
                                                  @RequestParam(required = false) String result) {
        LambdaQueryWrapper<LoginLog> qw = new LambdaQueryWrapper<>();
        if (username != null && !username.isBlank()) {
            qw.like(LoginLog::getUsername, username);
        }
        if (result != null && !result.isBlank()) {
            qw.eq(LoginLog::getLoginResult, result);
        }
        qw.orderByDesc(LoginLog::getCreatedAt);
        return ApiResponse.success(loginLogMapper.selectPage(new Page<>(pageNum, pageSize), qw));
    }

    @GetMapping("/operations")
    public ApiResponse<Page<OperationLog>> operationLogs(@RequestParam(defaultValue = "1") Integer pageNum,
                                                          @RequestParam(defaultValue = "10") Integer pageSize,
                                                          @RequestParam(required = false) String module,
                                                          @RequestParam(required = false) String action,
                                                          @RequestParam(required = false) Long userId) {
        LambdaQueryWrapper<OperationLog> qw = new LambdaQueryWrapper<>();
        if (module != null && !module.isBlank()) {
            qw.eq(OperationLog::getModule, module);
        }
        if (action != null && !action.isBlank()) {
            qw.eq(OperationLog::getAction, action);
        }
        if (userId != null) {
            qw.eq(OperationLog::getUserId, userId);
        }
        qw.orderByDesc(OperationLog::getCreatedAt);
        return ApiResponse.success(operationLogMapper.selectPage(new Page<>(pageNum, pageSize), qw));
    }
}
