package com.mtroom.system.user.service;

import java.util.List;
import java.util.Map;

public final class PermissionCatalog {

    private PermissionCatalog() {
    }

    public record PermissionDef(String code, String name, String category, int sortOrder) {
    }

    public static final List<PermissionDef> PERMISSIONS = List.of(
            new PermissionDef("home.view", "查看首页", "通用", 1),
            new PermissionDef("room.view", "查看会议室", "会议室", 2),
            new PermissionDef("room.manage", "管理会议室", "会议室", 3),
            new PermissionDef("reservation.create", "发起预约", "预约", 4),
            new PermissionDef("reservation.mine", "查看我的预约", "预约", 5),
            new PermissionDef("reservation.review", "查看全部预约", "预约", 6),
            new PermissionDef("approval.manage", "会议审批", "审批", 7),
            new PermissionDef("repair.create", "提交报修", "报修", 8),
            new PermissionDef("repair.mine", "查看我的报修", "报修", 9),
            new PermissionDef("repair.approve", "报修审批", "报修", 10),
            new PermissionDef("calendar.view", "查看日历", "通用", 11),
            new PermissionDef("forum.use", "使用论坛", "论坛", 12),
            new PermissionDef("forum.manage", "管理帖子", "论坛", 13),
            new PermissionDef("announcement.view", "查看公告", "公告", 14),
            new PermissionDef("announcement.manage", "管理公告", "公告", 15),
            new PermissionDef("notification.view", "查看消息", "通用", 16),
            new PermissionDef("stats.view", "查看统计", "统计", 17),
            new PermissionDef("profile.manage", "维护个人档案", "通用", 18),
            new PermissionDef("checkin.board.view", "查看签到看板", "通用", 19),
            new PermissionDef("user.manage", "用户管理", "系统管理", 20),
            new PermissionDef("role.manage", "角色权限管理", "系统管理", 21)
    );

    public static final Map<String, List<String>> DEFAULT_ROLE_PERMISSIONS = Map.of(
            "USER", List.of(
                    "home.view", "room.view", "reservation.create", "reservation.mine", "repair.create", "repair.mine",
                    "calendar.view", "forum.use", "announcement.view", "notification.view", "stats.view", "profile.manage"
            ),
            "APPROVER", List.of(
                    "home.view", "room.view", "reservation.create", "reservation.mine", "reservation.review",
                    "approval.manage", "repair.create", "repair.mine", "repair.approve", "calendar.view", "forum.use",
                    "announcement.view", "notification.view", "stats.view", "profile.manage", "checkin.board.view", "user.manage"
            ),
            "ADMIN", PERMISSIONS.stream().map(PermissionDef::code).toList()
    );
}
