package com.mtroom.system.roomrepair.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.common.BizException;
import com.mtroom.system.common.ErrorCode;
import com.mtroom.system.notification.entity.Notification;
import com.mtroom.system.notification.mapper.NotificationMapper;
import com.mtroom.system.room.entity.MeetingRoom;
import com.mtroom.system.room.mapper.MeetingRoomMapper;
import com.mtroom.system.roomrepair.dto.RoomRepairCreateRequest;
import com.mtroom.system.roomrepair.dto.RoomRepairHandleRequest;
import com.mtroom.system.roomrepair.entity.MeetingRoomRepair;
import com.mtroom.system.roomrepair.mapper.MeetingRoomRepairMapper;
import com.mtroom.system.user.entity.SysUser;
import com.mtroom.system.user.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class RoomRepairService {

    private final MeetingRoomRepairMapper meetingRoomRepairMapper;
    private final MeetingRoomMapper meetingRoomMapper;
    private final SysUserMapper sysUserMapper;
    private final NotificationMapper notificationMapper;

    public RoomRepairService(MeetingRoomRepairMapper meetingRoomRepairMapper,
                             MeetingRoomMapper meetingRoomMapper,
                             SysUserMapper sysUserMapper,
                             NotificationMapper notificationMapper) {
        this.meetingRoomRepairMapper = meetingRoomRepairMapper;
        this.meetingRoomMapper = meetingRoomMapper;
        this.sysUserMapper = sysUserMapper;
        this.notificationMapper = notificationMapper;
    }

    @Transactional
    public Long create(String username, RoomRepairCreateRequest req) {
        SysUser reporter = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (reporter == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }

        MeetingRoom room = meetingRoomMapper.selectById(req.getRoomId());
        if (room == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "会议室不存在");
        }

        MeetingRoomRepair repair = new MeetingRoomRepair();
        repair.setRoomId(room.getId());
        repair.setRoomName(room.getRoomName());
        repair.setReporterId(reporter.getId());
        repair.setReporterName(reporter.getRealName());
        repair.setContactPhone(reporter.getPhone());
        repair.setIssueType(req.getIssueType());
        repair.setDescription(req.getDescription());
        repair.setStatus("PENDING");
        meetingRoomRepairMapper.insert(repair);

        notifyApproversAndAdmins(room, reporter, req.getIssueType());
        return repair.getId();
    }

    public Page<MeetingRoomRepair> page(Integer pageNum, Integer pageSize, String status, Long roomId, String keyword) {
        LambdaQueryWrapper<MeetingRoomRepair> qw = new LambdaQueryWrapper<>();
        if (status != null && !status.isBlank()) {
            qw.eq(MeetingRoomRepair::getStatus, status);
        }
        if (roomId != null) {
            qw.eq(MeetingRoomRepair::getRoomId, roomId);
        }
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(MeetingRoomRepair::getRoomName, keyword)
                    .or().like(MeetingRoomRepair::getReporterName, keyword)
                    .or().like(MeetingRoomRepair::getIssueType, keyword));
        }
        qw.orderByDesc(MeetingRoomRepair::getCreatedAt);
        return meetingRoomRepairMapper.selectPage(new Page<>(pageNum, pageSize), qw);
    }

    public Page<MeetingRoomRepair> mine(String username, Integer pageNum, Integer pageSize, String status) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }

        LambdaQueryWrapper<MeetingRoomRepair> qw = new LambdaQueryWrapper<MeetingRoomRepair>()
                .eq(MeetingRoomRepair::getReporterId, user.getId());
        if (status != null && !status.isBlank()) {
            qw.eq(MeetingRoomRepair::getStatus, status);
        }
        qw.orderByDesc(MeetingRoomRepair::getCreatedAt);
        return meetingRoomRepairMapper.selectPage(new Page<>(pageNum, pageSize), qw);
    }

    public MeetingRoomRepair detail(Long id) {
        MeetingRoomRepair repair = meetingRoomRepairMapper.selectById(id);
        if (repair == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "报修记录不存在");
        }
        return repair;
    }

    @Transactional
    public void handle(String username, Long id, RoomRepairHandleRequest req) {
        MeetingRoomRepair repair = detail(id);
        SysUser handler = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (handler == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "处理人不存在");
        }
        if (!"PENDING".equals(req.getStatus())
                && !"PROCESSING".equals(req.getStatus())
                && !"RESOLVED".equals(req.getStatus())
                && !"REJECTED".equals(req.getStatus())) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "报修状态不合法");
        }

        repair.setStatus(req.getStatus());
        repair.setHandledBy(handler.getId());
        repair.setHandledByName(handler.getRealName());
        repair.setHandleRemark(req.getHandleRemark());
        repair.setHandledAt(LocalDateTime.now());
        meetingRoomRepairMapper.updateById(repair);

        MeetingRoom room = meetingRoomMapper.selectById(repair.getRoomId());
        if (room != null) {
            if ("PROCESSING".equals(req.getStatus())) {
                room.setStatus("MAINTENANCE");
                meetingRoomMapper.updateById(room);
            } else if ("RESOLVED".equals(req.getStatus()) && "MAINTENANCE".equals(room.getStatus())) {
                room.setStatus("AVAILABLE");
                meetingRoomMapper.updateById(room);
            }
        }

        Notification notification = new Notification();
        notification.setUserId(repair.getReporterId());
        notification.setNoticeType("SYSTEM");
        notification.setTitle("会议室报修处理通知");
        notification.setContent("您提交的会议室【" + repair.getRoomName() + "】报修单状态已更新为【"
                + mapStatusText(req.getStatus()) + "】。"
                + (req.getHandleRemark() == null || req.getHandleRemark().isBlank() ? "" : "处理说明：" + req.getHandleRemark()));
        notification.setIsRead(0);
        notificationMapper.insert(notification);
    }

    private void notifyApproversAndAdmins(MeetingRoom room, SysUser reporter, String issueType) {
        List<SysUser> users = sysUserMapper.selectList(new LambdaQueryWrapper<>());
        Set<Long> notifiedUserIds = new HashSet<>();
        for (SysUser user : users) {
            if (user.getId() == null) {
                continue;
            }
            List<String> roles = sysUserMapper.findRoleCodesByUserId(user.getId());
            if (roles.contains("APPROVER") || roles.contains("ADMIN")) {
                if (!notifiedUserIds.add(user.getId())) {
                    continue;
                }
                Notification notification = new Notification();
                notification.setUserId(user.getId());
                notification.setNoticeType("SYSTEM");
                notification.setTitle("新的会议室报修待处理");
                notification.setContent("用户【" + reporter.getRealName() + "】提交了会议室【" + room.getRoomName()
                        + "】的报修申请，问题类型：" + issueType + "，请及时处理。");
                notification.setIsRead(0);
                notificationMapper.insert(notification);
            }
        }
    }

    private String mapStatusText(String status) {
        return switch (status) {
            case "PENDING" -> "待处理";
            case "PROCESSING" -> "处理中";
            case "RESOLVED" -> "已完成";
            case "REJECTED" -> "已驳回";
            default -> status;
        };
    }
}