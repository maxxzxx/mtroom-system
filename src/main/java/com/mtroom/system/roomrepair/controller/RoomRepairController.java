package com.mtroom.system.roomrepair.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.common.ApiResponse;
import com.mtroom.system.roomrepair.dto.RoomRepairCreateRequest;
import com.mtroom.system.roomrepair.dto.RoomRepairHandleRequest;
import com.mtroom.system.roomrepair.entity.MeetingRoomRepair;
import com.mtroom.system.roomrepair.service.RoomRepairService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/room-repairs")
public class RoomRepairController {

    private final RoomRepairService roomRepairService;

    public RoomRepairController(RoomRepairService roomRepairService) {
        this.roomRepairService = roomRepairService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('repair.create')")
    public ApiResponse<Map<String, Long>> create(Authentication authentication,
                                                 @Valid @RequestBody RoomRepairCreateRequest req) {
        return ApiResponse.success(Map.of("id", roomRepairService.create(authentication.getName(), req)));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('repair.approve')")
    public ApiResponse<Page<MeetingRoomRepair>> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                                     @RequestParam(defaultValue = "10") Integer pageSize,
                                                     @RequestParam(required = false) String status,
                                                     @RequestParam(required = false) Long roomId,
                                                     @RequestParam(required = false) String keyword) {
        return ApiResponse.success(roomRepairService.page(pageNum, pageSize, status, roomId, keyword));
    }

    @GetMapping("/mine")
    @PreAuthorize("hasAuthority('repair.mine')")
    public ApiResponse<Page<MeetingRoomRepair>> mine(Authentication authentication,
                                                     @RequestParam(defaultValue = "1") Integer pageNum,
                                                     @RequestParam(defaultValue = "10") Integer pageSize,
                                                     @RequestParam(required = false) String status) {
        return ApiResponse.success(roomRepairService.mine(authentication.getName(), pageNum, pageSize, status));
    }

    @GetMapping("/{id:\\d+}")
    @PreAuthorize("hasAuthority('repair.approve')")
    public ApiResponse<MeetingRoomRepair> detail(@PathVariable Long id) {
        return ApiResponse.success(roomRepairService.detail(id));
    }

    @PatchMapping("/{id:\\d+}/handle")
    @PreAuthorize("hasAuthority('repair.approve')")
    public ApiResponse<Void> handle(Authentication authentication,
                                    @PathVariable Long id,
                                    @Valid @RequestBody RoomRepairHandleRequest req) {
        roomRepairService.handle(authentication.getName(), id, req);
        return ApiResponse.success();
    }
}