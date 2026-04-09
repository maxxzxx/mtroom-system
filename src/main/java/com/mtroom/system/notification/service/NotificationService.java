package com.mtroom.system.notification.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.common.BizException;
import com.mtroom.system.common.CreditReasonTextUtil;
import com.mtroom.system.common.ErrorCode;
import com.mtroom.system.notification.entity.Notification;
import com.mtroom.system.notification.mapper.NotificationMapper;
import com.mtroom.system.user.entity.SysUser;
import com.mtroom.system.user.mapper.SysUserMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class NotificationService {

    private final NotificationMapper notificationMapper;
    private final SysUserMapper sysUserMapper;

    public NotificationService(NotificationMapper notificationMapper, SysUserMapper sysUserMapper) {
        this.notificationMapper = notificationMapper;
        this.sysUserMapper = sysUserMapper;
    }

    public Page<Notification> page(String username, Integer pageNum, Integer pageSize, Integer isRead, String noticeType, Boolean isAnnouncement) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        LambdaQueryWrapper<Notification> qw = new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, user.getId())
                .orderByDesc(Notification::getCreatedAt);
        if (isRead != null) {
            qw.eq(Notification::getIsRead, isRead);
        }
        if (noticeType != null && !noticeType.isBlank()) {
            qw.eq(Notification::getNoticeType, noticeType);
        }
        if (Boolean.TRUE.equals(isAnnouncement)) {
            qw.likeRight(Notification::getTitle, "【公告】");
        } else if (Boolean.FALSE.equals(isAnnouncement)) {
            qw.notLikeRight(Notification::getTitle, "【公告】");
        }
        Page<Notification> page = notificationMapper.selectPage(new Page<>(pageNum, pageSize), qw);
        page.getRecords().forEach(item -> {
            if ("信用分变动通知".equals(item.getTitle())) {
                item.setContent(CreditReasonTextUtil.normalizeNotificationContent(item.getContent()));
            }
        });
        return page;
    }

    public void read(String username, Long id) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        Notification n = notificationMapper.selectById(id);
        if (n == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "通知不存在");
        }
        if (!n.getUserId().equals(user.getId())) {
            throw new BizException(ErrorCode.FORBIDDEN.getCode(), ErrorCode.FORBIDDEN.getMessage());
        }
        n.setIsRead(1);
        n.setReadAt(LocalDateTime.now());
        notificationMapper.updateById(n);
    }

    public void readAll(String username) {
        SysUser user = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        Notification update = new Notification();
        update.setIsRead(1);
        update.setReadAt(LocalDateTime.now());
        notificationMapper.update(update, new LambdaQueryWrapper<Notification>()
                .eq(Notification::getUserId, user.getId())
                .eq(Notification::getIsRead, 0));
    }
}
