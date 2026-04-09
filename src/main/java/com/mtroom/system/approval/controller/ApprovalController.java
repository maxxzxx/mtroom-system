package com.mtroom.system.approval.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.approval.dto.ApprovalRequest;
import com.mtroom.system.approval.dto.CreditDeductRequest;
import com.mtroom.system.approval.service.ApprovalService;
import com.mtroom.system.common.ApiResponse;
import com.mtroom.system.reservation.entity.Reservation;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/approvals")
@PreAuthorize("hasAuthority('approval.manage')")
public class ApprovalController {

    private final ApprovalService approvalService;

    public ApprovalController(ApprovalService approvalService) {
        this.approvalService = approvalService;
    }

    @GetMapping("/pending")
    public ApiResponse<Page<Reservation>> pending(@RequestParam(defaultValue = "1") Integer pageNum,
                                                  @RequestParam(defaultValue = "10") Integer pageSize,
                                                  @RequestParam(required = false) Long roomId,
                                                  @RequestParam(required = false) String bookingDate) {
        return ApiResponse.success(approvalService.pending(pageNum, pageSize, roomId, bookingDate));
    }

    @PostMapping
    public ApiResponse<Void> approve(Authentication authentication,
                                     @Valid @RequestBody ApprovalRequest req) {
        approvalService.approve(authentication.getName(), req);
        return ApiResponse.success();
    }

    @PostMapping("/credit-deduct")
    public ApiResponse<Void> deductCredit(Authentication authentication,
                                          @Valid @RequestBody CreditDeductRequest req) {
        approvalService.deductCredit(authentication.getName(), req);
        return ApiResponse.success();
    }
}
