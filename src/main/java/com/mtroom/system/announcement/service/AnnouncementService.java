package com.mtroom.system.announcement.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.mtroom.system.announcement.dto.AnnouncementPublishRequest;
import com.mtroom.system.announcement.dto.AnnouncementUpdateRequest;
import com.mtroom.system.announcement.entity.Announcement;
import com.mtroom.system.announcement.mapper.AnnouncementMapper;
import com.mtroom.system.common.BizException;
import com.mtroom.system.common.ErrorCode;
import com.mtroom.system.notification.entity.Notification;
import com.mtroom.system.notification.mapper.NotificationMapper;
import com.mtroom.system.user.entity.SysUser;
import com.mtroom.system.user.mapper.SysUserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AnnouncementService {

    private final AnnouncementMapper announcementMapper;
    private final SysUserMapper sysUserMapper;
    private final NotificationMapper notificationMapper;

    public AnnouncementService(AnnouncementMapper announcementMapper,
                               SysUserMapper sysUserMapper,
                               NotificationMapper notificationMapper) {
        this.announcementMapper = announcementMapper;
        this.sysUserMapper = sysUserMapper;
        this.notificationMapper = notificationMapper;
    }

    public Page<Announcement> page(Integer pageNum, Integer pageSize, String keyword) {
        LambdaQueryWrapper<Announcement> qw = new LambdaQueryWrapper<Announcement>()
                .eq(Announcement::getIsDeleted, 0)
            .orderByDesc(Announcement::getIsTop)
                .orderByDesc(Announcement::getCreatedAt);
        if (keyword != null && !keyword.isBlank()) {
            qw.and(w -> w.like(Announcement::getTitle, keyword)
                    .or().like(Announcement::getSummary, keyword)
                    .or().like(Announcement::getContent, keyword));
        }
        return announcementMapper.selectPage(new Page<>(pageNum, pageSize), qw);
    }

    public Announcement detail(Long id) {
        Announcement announcement = announcementMapper.selectById(id);
        if (announcement == null || Integer.valueOf(1).equals(announcement.getIsDeleted())) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "公告不存在");
        }
        return announcement;
    }

    @Transactional
    public Long publish(String username, AnnouncementPublishRequest req) {
        SysUser publisher = sysUserMapper.selectOne(new LambdaQueryWrapper<SysUser>()
                .eq(SysUser::getUsername, username));
        if (publisher == null) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "用户不存在");
        }

        Announcement announcement = new Announcement();
        announcement.setTitle(req.getTitle().trim());
        announcement.setSummary(req.getSummary().trim());
        announcement.setContent(req.getContent().trim());
        announcement.setIsTop(0);
        announcement.setPublisherId(publisher.getId());
        announcement.setPublisherName(publisher.getRealName());
        announcement.setIsDeleted(0);
        announcementMapper.insert(announcement);
        return announcement.getId();
    }

    @Transactional
    public void adminUpdate(Long id, AnnouncementUpdateRequest req) {
        Announcement announcement = detail(id);
        announcement.setTitle(req.getTitle().trim());
        announcement.setSummary(req.getSummary().trim());
        announcement.setContent(req.getContent().trim());
        announcementMapper.updateById(announcement);
    }

    @Transactional
    public void adminSetTop(Long id, Boolean top) {
        Announcement announcement = detail(id);
        announcement.setIsTop(Boolean.TRUE.equals(top) ? 1 : 0);
        announcementMapper.updateById(announcement);
    }

    @Transactional
    public int adminRemindAll(Long id) {
        Announcement announcement = detail(id);
        List<SysUser> users = sysUserMapper.selectList(new LambdaQueryWrapper<SysUser>()
                .ne(SysUser::getStatus, "DISABLED"));
        for (SysUser user : users) {
            Notification notification = new Notification();
            notification.setUserId(user.getId());
            notification.setNoticeType("SYSTEM");
            notification.setTitle("公告提醒");
            notification.setContent("请查看最新公告：《" + announcement.getTitle() + "》");
            notification.setIsRead(0);
            notificationMapper.insert(notification);
        }
        return users.size();
    }

    @Transactional
    public void adminDelete(Long id) {
        Announcement announcement = announcementMapper.selectById(id);
        if (announcement == null || Integer.valueOf(1).equals(announcement.getIsDeleted())) {
            throw new BizException(ErrorCode.NOT_FOUND.getCode(), "公告不存在");
        }
        announcement.setIsDeleted(1);
        announcementMapper.updateById(announcement);
    }
}
