package com.mtroom.system.room.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.common.ApiResponse;
import com.mtroom.system.room.dto.RoomCreateRequest;
import com.mtroom.system.room.dto.RoomStatusRequest;
import com.mtroom.system.room.entity.MeetingRoom;
import com.mtroom.system.room.service.LocalFileStorageService;
import com.mtroom.system.room.service.RoomService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/rooms")
public class RoomController {

    private final RoomService roomService;
    private final LocalFileStorageService localFileStorageService;

    public RoomController(RoomService roomService, LocalFileStorageService localFileStorageService) {
        this.roomService = roomService;
        this.localFileStorageService = localFileStorageService;
    }

    @GetMapping
    public ApiResponse<Page<MeetingRoom>> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                               @RequestParam(defaultValue = "10") Integer pageSize,
                                               @RequestParam(required = false) String status,
                                               @RequestParam(required = false) String keyword) {
        return ApiResponse.success(roomService.page(pageNum, pageSize, status, keyword));
    }

    @GetMapping("/checkin-codes")
    @PreAuthorize("hasAuthority('checkin.board.view')")
    public ApiResponse<Map<String, Object>> checkinCodes() {
        return ApiResponse.success(roomService.getCheckinCodes());
    }

    @GetMapping("/{id:\\d+}")
    public ApiResponse<MeetingRoom> detail(@PathVariable Long id) {
        return ApiResponse.success(roomService.getById(id));
    }

    @PostMapping("/upload-image")
    @PreAuthorize("hasAuthority('room.manage')")
    public ApiResponse<Map<String, String>> uploadImage(@RequestParam("file") MultipartFile file) {
        String url = localFileStorageService.storeRoomImage(file);
        return ApiResponse.success(Map.of("url", url));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('room.manage')")
    public ApiResponse<Map<String, Long>> create(@Valid @RequestBody RoomCreateRequest req) {
        return ApiResponse.success(Map.of("id", roomService.create(req)));
    }

    @PutMapping("/{id:\\d+}")
    @PreAuthorize("hasAuthority('room.manage')")
    public ApiResponse<Void> update(@PathVariable Long id, @Valid @RequestBody RoomCreateRequest req) {
        roomService.update(id, req);
        return ApiResponse.success();
    }

    @PatchMapping("/{id:\\d+}/status")
    @PreAuthorize("hasAuthority('room.manage')")
    public ApiResponse<Void> updateStatus(@PathVariable Long id, @Valid @RequestBody RoomStatusRequest req) {
        roomService.updateStatus(id, req.getStatus());
        return ApiResponse.success();
    }

    @DeleteMapping("/{id:\\d+}")
    @PreAuthorize("hasAuthority('room.manage')")
    public ApiResponse<Void> delete(@PathVariable Long id) {
        roomService.delete(id);
        return ApiResponse.success();
    }
}
