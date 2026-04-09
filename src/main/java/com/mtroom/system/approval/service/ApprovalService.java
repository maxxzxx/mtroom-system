package com.mtroom.system.approval.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.approval.dto.ApprovalRequest;
import com.mtroom.system.approval.dto.CreditDeductRequest;
import com.mtroom.system.approval.entity.ReservationApproval;
import com.mtroom.system.approval.mapper.ReservationApprovalMapper;
import com.mtroom.system.common.BizException;
import com.mtroom.system.common.ErrorCode;
import com.mtroom.system.notification.entity.Notification;
import com.mtroom.system.notification.mapper.NotificationMapper;
import com.mtroom.system.reservation.entity.Reservation;
import com.mtroom.system.reservation.mapper.ReservationMapper;
import com.mtroom.system.user.entity.SysUser;
import com.mtroom.system.user.mapper.SysUserMapper;
import com.mtroom.system.user.service.UserCreditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class ApprovalService {

    private final ReservationApprovalMapper reservationApprovalMapper;
    private final ReservationMapper reservationMapper;
    private final SysUserMapper sysUserMapper;
    private final NotificationMapper notificationMapper;
    private final UserCreditService userCreditService;

    public ApprovalService(ReservationApprovalMapper reservationApprovalMapper,
                           ReservationMapper reservationMapper,
                           SysUserMapper sysUserMapper,
                           NotificationMapper notificationMapper,
                           UserCreditService userCreditService) {
        this.reservationApprovalMapper = reservationApprovalMapper;
        this.reservationMapper = reservationMapper;
        this.sysUserMapper = sysUserMapper;
        this.notificationMapper = notificationMapper;
        this.userCreditService = userCreditService;
    }

    public Page<Reservation> pending(Integer pageNum, Integer pageSize, Long roomId, String bookingDate) {
        LambdaQueryWrapper<Reservation> qw = new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getStatus, "PENDING");
        if (roomId != null) {
            qw.eq(Reservation::getRoomId, roomId);
        }
        if (bookingDate != null && !bookingDate.isBlank()) {
            qw.eq(Reservation::getBookingDate, LocalDate.parse(bookingDate));
        }
        qw.orderByAsc(Reservation::getBookingDate)
                .orderByAsc(Reservation::getStartTime);
        return reservationMapper.selectPage(new Page<>(pageNum, pageSize), qw);
    }

    @Transactional
    public void approve(String username, ApprovalRequest req) {
        SysUser approver = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        Reservation reservation = reservationMapper.selectById(req.getReservationId());
        if (reservation == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "预约不存在");
        }
        if (!"PENDING".equals(reservation.getStatus())) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "当前状态不可审批");
        }

        ReservationApproval approval = new ReservationApproval();
        approval.setReservationId(req.getReservationId());
        approval.setApproverId(approver.getId());
        approval.setDecision(req.getDecision());
        approval.setComment(req.getComment());
        reservationApprovalMapper.insert(approval);

        Notification n = new Notification();
        n.setUserId(reservation.getApplicantId());
        n.setReservationId(reservation.getId());
        n.setNoticeType("APPROVAL_RESULT");
        if ("APPROVED".equals(req.getDecision())) {
            n.setTitle("预约审批通过");
            n.setContent("您的预约【" + reservation.getTopic() + "】已通过审批");
        } else {
            n.setTitle("预约审批拒绝");
            n.setContent("您的预约【" + reservation.getTopic() + "】被拒绝，原因：" + (req.getComment() == null ? "无" : req.getComment()));
        }
        n.setIsRead(0);
        notificationMapper.insert(n);
    }

    @Transactional
    public void deductCredit(String username, CreditDeductRequest req) {
        SysUser approver = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        Reservation reservation = reservationMapper.selectById(req.getReservationId());
        if (reservation == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "预约不存在");
        }

        userCreditService.deduct(
                reservation.getApplicantId(),
                req.getPoints(),
                req.getReasonType(),
                req.getReasonDetail(),
                reservation.getId(),
                approver == null ? null : approver.getId()
        );
    }
}
