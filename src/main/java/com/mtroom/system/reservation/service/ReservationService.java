package com.mtroom.system.reservation.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.common.CheckinCodeUtil;
import com.mtroom.system.common.BizException;
import com.mtroom.system.common.ErrorCode;
import com.mtroom.system.reservation.dto.ReservationCreateRequest;
import com.mtroom.system.reservation.entity.Reservation;
import com.mtroom.system.reservation.mapper.ReservationMapper;
import com.mtroom.system.room.entity.MeetingRoom;
import com.mtroom.system.room.mapper.MeetingRoomMapper;
import com.mtroom.system.user.entity.SysUser;
import com.mtroom.system.user.mapper.SysUserMapper;
import com.mtroom.system.user.service.UserCreditService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final ReservationMapper reservationMapper;
    private final SysUserMapper sysUserMapper;
    private final MeetingRoomMapper meetingRoomMapper;
    private final UserCreditService userCreditService;

    public ReservationService(ReservationMapper reservationMapper,
                              SysUserMapper sysUserMapper,
                              MeetingRoomMapper meetingRoomMapper,
                              UserCreditService userCreditService) {
        this.reservationMapper = reservationMapper;
        this.sysUserMapper = sysUserMapper;
        this.meetingRoomMapper = meetingRoomMapper;
        this.userCreditService = userCreditService;
    }

    public Long create(String username, ReservationCreateRequest req) {
        if (!req.getStartTime().isBefore(req.getEndTime())) {
            throw new BizException(ErrorCode.TIME_INVALID.getCode(), ErrorCode.TIME_INVALID.getMessage());
        }

        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }

        int currentCreditScore = user.getCreditScore() == null ? 5 : user.getCreditScore();
        if (currentCreditScore <= 0) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "当前信用分为0，暂不可预约。请等待系统每周恢复信用分后再预约，并前往个人档案查看说明");
        }

        if (currentCreditScore < 5 && user.getId() != null && userCreditService.processWeeklyRecoveryIfNeeded(user.getId())) {
            user = sysUserMapper.selectById(user.getId());
        }

        MeetingRoom room = meetingRoomMapper.selectById(req.getRoomId());
        if (room == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "会议室不存在");
        }
        if (!"AVAILABLE".equals(room.getStatus())) {
            throw new BizException(ErrorCode.ROOM_UNAVAILABLE.getCode(), ErrorCode.ROOM_UNAVAILABLE.getMessage());
        }

        Integer conflict = reservationMapper.countConflict(req.getRoomId(), req.getBookingDate().toString(),
                req.getStartTime().toString(), req.getEndTime().toString());
        if (conflict != null && conflict > 0) {
            throw new BizException(ErrorCode.CONFLICT_TIME.getCode(), ErrorCode.CONFLICT_TIME.getMessage());
        }

        Reservation reservation = new Reservation();
        reservation.setBookingNo("BK" + DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now())
                + UUID.randomUUID().toString().substring(0, 6));
        reservation.setTopic(req.getTopic());
        reservation.setApplicantId(user.getId());
        reservation.setApplicantName(user.getRealName());
        reservation.setContactPhone(req.getContactPhone());
        reservation.setRoomId(req.getRoomId());
        reservation.setBookingDate(req.getBookingDate());
        reservation.setStartTime(req.getStartTime());
        reservation.setEndTime(req.getEndTime());
        reservation.setAttendeeCount(req.getAttendeeCount());
        reservation.setDescription(req.getDescription());
        reservation.setStatus("PENDING");
        reservationMapper.insert(reservation);
        return reservation.getId();
    }

    public Page<Reservation> mine(String username, Integer pageNum, Integer pageSize, String status) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }
        LambdaQueryWrapper<Reservation> qw = new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getApplicantId, user.getId());
        if (status != null && !status.isBlank()) {
            qw.eq(Reservation::getStatus, status);
        }
        qw.orderByDesc(Reservation::getCreatedAt);
        processNoShowPenalties();
        return reservationMapper.selectPage(new Page<>(pageNum, pageSize), qw);
    }

    public Page<Reservation> page(Integer pageNum, Integer pageSize, String status, Long roomId, Long applicantId, String bookingDate) {
        LambdaQueryWrapper<Reservation> qw = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            qw.eq(Reservation::getStatus, status);
        }
        if (roomId != null) {
            qw.eq(Reservation::getRoomId, roomId);
        }
        if (applicantId != null) {
            qw.eq(Reservation::getApplicantId, applicantId);
        }
        if (bookingDate != null && !bookingDate.isBlank()) {
            qw.eq(Reservation::getBookingDate, LocalDate.parse(bookingDate));
        }
        qw.orderByDesc(Reservation::getCreatedAt);
        processNoShowPenalties();
        return reservationMapper.selectPage(new Page<>(pageNum, pageSize), qw);
    }

    public Reservation detail(Long id) {
        Reservation reservation = reservationMapper.selectById(id);
        if (reservation == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "预约不存在");
        }
        return reservation;
    }

    public void cancel(String username, Long id, String reason) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        Reservation reservation = detail(id);

        if (!reservation.getApplicantId().equals(user.getId())) {
            throw new BizException(ErrorCode.FORBIDDEN.getCode(), ErrorCode.FORBIDDEN.getMessage());
        }

        LocalDateTime startAt = LocalDateTime.of(reservation.getBookingDate(), reservation.getStartTime());
        if (!startAt.isAfter(LocalDateTime.now())) {
            throw new BizException(ErrorCode.CANNOT_CANCEL.getCode(), ErrorCode.CANNOT_CANCEL.getMessage());
        }

        reservation.setStatus("CANCELLED");
        reservation.setCancelledBy(user.getId());
        reservation.setCancelledAt(LocalDateTime.now());
        reservation.setCancelReason(reason);
        reservationMapper.updateById(reservation);
    }

    @Transactional
    public void checkin(String username, Long reservationId, String checkinCode) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        Reservation reservation = detail(reservationId);

        if (user == null || !reservation.getApplicantId().equals(user.getId())) {
            throw new BizException(ErrorCode.FORBIDDEN.getCode(), ErrorCode.FORBIDDEN.getMessage());
        }
        if (!"APPROVED".equals(reservation.getStatus())) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "仅审批通过的预约可签到");
        }
        if (reservation.getCheckinAt() != null) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "已完成签到，请勿重复操作");
        }
        if (checkinCode == null || checkinCode.isBlank()) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "签到码不能为空");
        }

        LocalDateTime now = LocalDateTime.now();
        if (!CheckinCodeUtil.verify(checkinCode, now)) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "签到码无效或已过期，请重新扫码");
        }

        LocalDateTime startAt = LocalDateTime.of(reservation.getBookingDate(), reservation.getStartTime());
        LocalDateTime endAt = LocalDateTime.of(reservation.getBookingDate(), reservation.getEndTime());
        LocalDateTime earliest = startAt.minusMinutes(10);
        LocalDateTime normalLatest = endAt.plusMinutes(10);
        LocalDateTime lateLatest = endAt.plusMinutes(60);

        if (now.isBefore(earliest)) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "签到时间未到，仅可在会议开始前10分钟内签到");
        }
        if (now.isAfter(lateLatest)) {
            markNoShow(reservation, user.getId());
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "已超过签到截止（会议结束后60分钟），已按未签到处理");
        }

        reservation.setCheckinAt(now);
    reservation.setCheckinPhoto(null);

        if (now.isAfter(normalLatest)) {
            reservation.setCheckinStatus("LATE");
            userCreditService.deduct(
                    user.getId(),
                    1,
                    "LATE_CHECKIN",
                    "会议结束后10~60分钟签到，扣1分",
                    reservation.getId(),
                    user.getId()
            );
        } else {
            reservation.setCheckinStatus("ONTIME");
        }

        reservationMapper.updateById(reservation);
    }

    private void processNoShowPenalties() {
        LocalDateTime now = LocalDateTime.now();
        List<Reservation> approvedReservations = reservationMapper.selectList(new LambdaQueryWrapper<Reservation>()
                .eq(Reservation::getStatus, "APPROVED")
                .eq(Reservation::getCheckinStatus, "NONE"));

        for (Reservation reservation : approvedReservations) {
            LocalDateTime endAt = LocalDateTime.of(reservation.getBookingDate(), reservation.getEndTime());
            if (now.isAfter(endAt.plusMinutes(60))) {
                markNoShow(reservation, null);
            }
        }
    }

    private void markNoShow(Reservation reservation, Long operatorId) {
        if (!"NONE".equals(reservation.getCheckinStatus())) {
            return;
        }
        reservation.setCheckinStatus("ABSENT");
        reservationMapper.updateById(reservation);

        userCreditService.deduct(
                reservation.getApplicantId(),
                3,
                "NO_SHOW",
                "会议结束后60分钟仍未签到，按爽约扣3分",
                reservation.getId(),
                operatorId
        );
    }

    public List<Map<String, String>> getOccupiedTimes(Long roomId, String bookingDate) {
        LambdaQueryWrapper<Reservation> qw = new LambdaQueryWrapper<>();
        qw.eq(Reservation::getRoomId, roomId)
                .eq(Reservation::getBookingDate, LocalDate.parse(bookingDate))
                .in(Reservation::getStatus, "PENDING", "APPROVED")
                .orderBy(true, true, Reservation::getStartTime);
        
        List<Reservation> reservations = reservationMapper.selectList(qw);
        
        return reservations.stream().map(r -> {
            Map<String, String> timeSlot = new HashMap<>();
            timeSlot.put("startTime", r.getStartTime().format(TIME_FORMATTER));
            timeSlot.put("endTime", r.getEndTime().format(TIME_FORMATTER));
            timeSlot.put("topic", r.getTopic());
            return timeSlot;
        }).collect(Collectors.toList());
    }

    public List<Map<String, Object>> getCalendarData(String startDate, String endDate) {
        LambdaQueryWrapper<Reservation> qw = new LambdaQueryWrapper<>();
        qw.between(Reservation::getBookingDate, LocalDate.parse(startDate), LocalDate.parse(endDate))
                .in(Reservation::getStatus, "PENDING", "APPROVED")
                .orderBy(true, true, Reservation::getBookingDate, Reservation::getStartTime);
        
        List<Reservation> reservations = reservationMapper.selectList(qw);
        List<MeetingRoom> rooms = meetingRoomMapper.selectList(new LambdaQueryWrapper<MeetingRoom>()
                .orderByAsc(MeetingRoom::getBuilding)
                .orderByAsc(MeetingRoom::getRoomNo)
                .orderByAsc(MeetingRoom::getId));
        
        // 按会议室分组
        Map<Long, List<Reservation>> groupedByRoom = reservations.stream()
                .collect(Collectors.groupingBy(Reservation::getRoomId));
        
        // 构建返回数据
        List<Map<String, Object>> withEvents = new ArrayList<>();
        List<Map<String, Object>> withoutEvents = new ArrayList<>();

        rooms.forEach(room -> {
            Map<String, Object> roomData = new HashMap<>();
            roomData.put("roomId", room.getId());
            roomData.put("roomName", room.getRoomName());
            roomData.put("roomCode", room.getRoomCode());
            roomData.put("building", room.getBuilding());
            roomData.put("roomNo", room.getRoomNo());

            List<Reservation> roomReservations = groupedByRoom.getOrDefault(room.getId(), Collections.emptyList());
            List<Map<String, Object>> events = roomReservations.stream().map(r -> {
                Map<String, Object> event = new HashMap<>();
                event.put("id", r.getId());
                event.put("bookingNo", r.getBookingNo());
                event.put("topic", r.getTopic());
                event.put("applicantName", r.getApplicantName());
                event.put("bookingDate", r.getBookingDate().toString());
                event.put("startTime", r.getStartTime().format(TIME_FORMATTER));
                event.put("endTime", r.getEndTime().format(TIME_FORMATTER));
                event.put("status", r.getStatus());
                event.put("attendeeCount", r.getAttendeeCount());
                return event;
            }).collect(Collectors.toList());

            roomData.put("events", events);
            if (events.isEmpty()) {
                withoutEvents.add(roomData);
            } else {
                withEvents.add(roomData);
            }
        });

        List<Map<String, Object>> result = new ArrayList<>();
        result.addAll(withEvents);
        result.addAll(withoutEvents);
        return result;
    }
}
