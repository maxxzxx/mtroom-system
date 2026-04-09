package com.mtroom.system.notification.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.common.ApiResponse;
import com.mtroom.system.notification.entity.Notification;
import com.mtroom.system.notification.service.NotificationService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
@PreAuthorize("hasAuthority('notification.view')")
public class NotificationController {

    private final NotificationService notificationService;

    public NotificationController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    public ApiResponse<Page<Notification>> page(Authentication authentication,
                                                @RequestParam(defaultValue = "1") Integer pageNum,
                                                @RequestParam(defaultValue = "10") Integer pageSize,
                                                @RequestParam(required = false) Integer isRead,
                                                @RequestParam(required = false) String noticeType,
                                                @RequestParam(required = false) Boolean isAnnouncement) {
        return ApiResponse.success(notificationService.page(authentication.getName(), pageNum, pageSize, isRead, noticeType, isAnnouncement));
    }

    @PatchMapping("/{id}/read")
    public ApiResponse<Void> read(Authentication authentication, @PathVariable Long id) {
        notificationService.read(authentication.getName(), id);
        return ApiResponse.success();
    }

    @PatchMapping("/read-all")
    public ApiResponse<Void> readAll(Authentication authentication) {
        notificationService.readAll(authentication.getName());
        return ApiResponse.success();
    }

}
