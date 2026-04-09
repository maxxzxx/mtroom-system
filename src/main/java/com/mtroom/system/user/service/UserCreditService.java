package com.mtroom.system.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.mtroom.system.common.BizException;
import com.mtroom.system.common.CreditReasonTextUtil;
import com.mtroom.system.common.ErrorCode;
import com.mtroom.system.notification.entity.Notification;
import com.mtroom.system.notification.mapper.NotificationMapper;
import com.mtroom.system.user.entity.SysUser;
import com.mtroom.system.user.entity.UserCreditRecord;
import com.mtroom.system.user.mapper.SysUserMapper;
import com.mtroom.system.user.mapper.UserCreditRecordMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class UserCreditService {

    private static final String WEEKLY_RECOVERY = "WEEKLY_RECOVERY";

    private final SysUserMapper sysUserMapper;
    private final UserCreditRecordMapper userCreditRecordMapper;
    private final NotificationMapper notificationMapper;

    public UserCreditService(SysUserMapper sysUserMapper,
                             UserCreditRecordMapper userCreditRecordMapper,
                             NotificationMapper notificationMapper) {
        this.sysUserMapper = sysUserMapper;
        this.userCreditRecordMapper = userCreditRecordMapper;
        this.notificationMapper = notificationMapper;
    }

    @Transactional
    public void deduct(Long userId,
                       Integer points,
                       String reasonType,
                       String reasonDetail,
                       Long reservationId,
                       Long operatorId) {
        if (points == null || points <= 0) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "扣分必须大于0");
        }

        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }

        int before = user.getCreditScore() == null ? 5 : user.getCreditScore();
        int after = Math.max(0, before - points);
        user.setCreditScore(after);
        sysUserMapper.updateById(user);

        UserCreditRecord record = new UserCreditRecord();
        record.setUserId(userId);
        record.setReservationId(reservationId);
        record.setOperatorId(operatorId);
        record.setScoreChange(-points);
        record.setScoreBefore(before);
        record.setScoreAfter(after);
        record.setReasonType(reasonType);
        record.setReasonDetail(reasonDetail);
        userCreditRecordMapper.insert(record);

        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setReservationId(reservationId);
        notification.setNoticeType("SYSTEM");
        notification.setTitle("信用分变动通知");
        notification.setContent(String.format("您因【%s】被扣%d分，当前信用分：%d。%s",
            CreditReasonTextUtil.toDisplayText(reasonType),
            points,
            after,
            reasonDetail == null || reasonDetail.isBlank() ? "" : ("说明：" + reasonDetail)));
        notification.setIsRead(0);
        notificationMapper.insert(notification);
    }

    @Transactional
    public void add(Long userId,
                    Integer points,
                    String reasonType,
                    String reasonDetail,
                    Long reservationId,
                    Long operatorId) {
        if (points == null || points <= 0) {
            throw new BizException(ErrorCode.PARAM_INVALID.getCode(), "加分必须大于0");
        }

        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }

        int before = user.getCreditScore() == null ? 5 : user.getCreditScore();
        int after = before + points;
        user.setCreditScore(after);
        sysUserMapper.updateById(user);

        UserCreditRecord record = new UserCreditRecord();
        record.setUserId(userId);
        record.setReservationId(reservationId);
        record.setOperatorId(operatorId);
        record.setScoreChange(points);
        record.setScoreBefore(before);
        record.setScoreAfter(after);
        record.setReasonType(reasonType);
        record.setReasonDetail(reasonDetail);
        userCreditRecordMapper.insert(record);

        Notification notification = new Notification();
        notification.setUserId(userId);
        notification.setReservationId(reservationId);
        notification.setNoticeType("SYSTEM");
        notification.setTitle("信用分变动通知");
        notification.setContent(String.format("您因【%s】获得%d分，当前信用分：%d。%s",
            CreditReasonTextUtil.toDisplayText(reasonType),
            points,
            after,
            reasonDetail == null || reasonDetail.isBlank() ? "" : ("说明：" + reasonDetail)));
        notification.setIsRead(0);
        notificationMapper.insert(notification);
    }

    @Transactional
    public boolean processWeeklyRecoveryIfNeeded(Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }

        int score = user.getCreditScore() == null ? 5 : user.getCreditScore();
        if (score >= 5) {
            return false;
        }

        LocalDateTime weekStart = LocalDate.now()
                .with(DayOfWeek.MONDAY)
                .atStartOfDay();

        Long recoveredCount = userCreditRecordMapper.selectCount(new LambdaQueryWrapper<UserCreditRecord>()
                .eq(UserCreditRecord::getUserId, userId)
                .eq(UserCreditRecord::getReasonType, WEEKLY_RECOVERY)
                .ge(UserCreditRecord::getCreatedAt, weekStart));

        if (recoveredCount != null && recoveredCount > 0) {
            return false;
        }

        add(userId, 1, WEEKLY_RECOVERY, "系统检测到您的信用分低于5分，已为您自动恢复1分", null, null);
        return true;
    }
}
