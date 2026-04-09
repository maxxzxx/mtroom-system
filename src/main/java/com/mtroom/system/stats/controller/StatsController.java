package com.mtroom.system.stats.controller;

import com.mtroom.system.common.ApiResponse;
import com.mtroom.system.stats.service.StatsService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/stats")
@PreAuthorize("hasAuthority('stats.view')")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/rooms/usage")
    public ApiResponse<List<Map<String, Object>>> roomUsage() {
        return ApiResponse.success(statsService.roomUsage());
    }

    @GetMapping("/reservations/daily")
    public ApiResponse<List<Map<String, Object>>> bookingDaily() {
        return ApiResponse.success(statsService.bookingDaily());
    }

    @GetMapping("/reservations/monthly")
    public ApiResponse<List<Map<String, Object>>> bookingMonthly() {
        return ApiResponse.success(statsService.bookingMonthly());
    }

    @GetMapping("/approvals/rate")
    public ApiResponse<List<Map<String, Object>>> approvalRate() {
        return ApiResponse.success(statsService.approvalRate());
    }

    @GetMapping("/rooms/frequency")
    public ApiResponse<List<Map<String, Object>>> roomFrequency() {
        return ApiResponse.success(statsService.roomFrequency());
    }
}
