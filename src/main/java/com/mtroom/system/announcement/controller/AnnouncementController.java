package com.mtroom.system.announcement.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.announcement.dto.AnnouncementPublishRequest;
import com.mtroom.system.announcement.dto.AnnouncementUpdateRequest;
import com.mtroom.system.announcement.entity.Announcement;
import com.mtroom.system.announcement.service.AnnouncementService;
import com.mtroom.system.common.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/announcements")
public class AnnouncementController {

    private final AnnouncementService announcementService;

    public AnnouncementController(AnnouncementService announcementService) {
        this.announcementService = announcementService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('announcement.view')")
    public ApiResponse<Page<Announcement>> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                                @RequestParam(defaultValue = "10") Integer pageSize,
                                                @RequestParam(required = false) String keyword) {
        return ApiResponse.success(announcementService.page(pageNum, pageSize, keyword));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('announcement.view')")
    public ApiResponse<Announcement> detail(@PathVariable Long id) {
        return ApiResponse.success(announcementService.detail(id));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('announcement.manage')")
    public ApiResponse<Map<String, Long>> publish(Authentication authentication,
                                                  @Valid @RequestBody AnnouncementPublishRequest req) {
        return ApiResponse.success(Map.of("id", announcementService.publish(authentication.getName(), req)));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasAuthority('announcement.manage')")
    public ApiResponse<Page<Announcement>> adminPage(@RequestParam(defaultValue = "1") Integer pageNum,
                                                     @RequestParam(defaultValue = "10") Integer pageSize,
                                                     @RequestParam(required = false) String keyword) {
        return ApiResponse.success(announcementService.page(pageNum, pageSize, keyword));
    }

    @DeleteMapping("/admin/{id}")
    @PreAuthorize("hasAuthority('announcement.manage')")
    public ApiResponse<Void> adminDelete(@PathVariable Long id) {
        announcementService.adminDelete(id);
        return ApiResponse.success();
    }

    @PutMapping("/admin/{id}")
    @PreAuthorize("hasAuthority('announcement.manage')")
    public ApiResponse<Void> adminUpdate(@PathVariable Long id,
                                         @Valid @RequestBody AnnouncementUpdateRequest req) {
        announcementService.adminUpdate(id, req);
        return ApiResponse.success();
    }

    @PatchMapping("/admin/{id}/top")
    @PreAuthorize("hasAuthority('announcement.manage')")
    public ApiResponse<Void> adminSetTop(@PathVariable Long id,
                                         @RequestParam Boolean top) {
        announcementService.adminSetTop(id, top);
        return ApiResponse.success();
    }

    @PostMapping("/admin/{id}/remind-all")
    @PreAuthorize("hasAuthority('announcement.manage')")
    public ApiResponse<Map<String, Integer>> adminRemindAll(@PathVariable Long id) {
        return ApiResponse.success(Map.of("sentCount", announcementService.adminRemindAll(id)));
    }
}
