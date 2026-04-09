package com.mtroom.system.reservation.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.common.ApiResponse;
import com.mtroom.system.reservation.dto.CancelReservationRequest;
import com.mtroom.system.reservation.dto.CheckinRequest;
import com.mtroom.system.reservation.dto.ReservationCreateRequest;
import com.mtroom.system.reservation.entity.Reservation;
import com.mtroom.system.reservation.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reservations")
public class ReservationController {

    private final ReservationService reservationService;

    public ReservationController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @PostMapping
    @PreAuthorize("hasAuthority('reservation.create')")
    public ApiResponse<Map<String, Long>> create(Authentication authentication,
                                                 @Valid @RequestBody ReservationCreateRequest req) {
        return ApiResponse.success(Map.of("id", reservationService.create(authentication.getName(), req)));
    }

    @GetMapping("/mine")
    public ApiResponse<Page<Reservation>> mine(Authentication authentication,
                                               @RequestParam(defaultValue = "1") Integer pageNum,
                                               @RequestParam(defaultValue = "10") Integer pageSize,
                                               @RequestParam(required = false) String status) {
        return ApiResponse.success(reservationService.mine(authentication.getName(), pageNum, pageSize, status));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('reservation.review')")
    public ApiResponse<Page<Reservation>> page(@RequestParam(defaultValue = "1") Integer pageNum,
                                               @RequestParam(defaultValue = "10") Integer pageSize,
                                               @RequestParam(required = false) String status,
                                               @RequestParam(required = false) Long roomId,
                                               @RequestParam(required = false) Long applicantId,
                                               @RequestParam(required = false) String bookingDate) {
        return ApiResponse.success(reservationService.page(pageNum, pageSize, status, roomId, applicantId, bookingDate));
    }

    @GetMapping("/occupied-times")
    public ApiResponse<List<Map<String, String>>> occupiedTimes(@RequestParam Long roomId,
                                                                  @RequestParam String bookingDate) {
        return ApiResponse.success(reservationService.getOccupiedTimes(roomId, bookingDate));
    }

    @GetMapping("/{id}")
    public ApiResponse<Reservation> detail(@PathVariable Long id) {
        return ApiResponse.success(reservationService.detail(id));
    }

    @PatchMapping("/{id}/cancel")
    public ApiResponse<Void> cancel(Authentication authentication,
                                    @PathVariable Long id,
                                    @RequestBody(required = false) CancelReservationRequest req) {
        reservationService.cancel(authentication.getName(), id, req == null ? null : req.getReason());
        return ApiResponse.success();
    }

    @PostMapping("/{id}/checkin")
    public ApiResponse<Void> checkin(Authentication authentication,
                                     @PathVariable Long id,
                                     @Valid @RequestBody CheckinRequest req) {
        reservationService.checkin(authentication.getName(), id, req.getCheckinCode());
        return ApiResponse.success();
    }

    @GetMapping("/calendar")
    public ApiResponse<List<Map<String, Object>>> calendar(@RequestParam String startDate,
                                                            @RequestParam String endDate) {
        return ApiResponse.success(reservationService.getCalendarData(startDate, endDate));
    }
}
