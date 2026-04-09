-- 角色权限管理：新增权限表与角色权限关系表

CREATE TABLE IF NOT EXISTS sys_permission (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '权限ID',
  permission_code VARCHAR(100) NOT NULL COMMENT '权限编码',
  permission_name VARCHAR(100) NOT NULL COMMENT '权限名称',
  category VARCHAR(50) NOT NULL COMMENT '权限分类',
  sort_order INT NOT NULL DEFAULT 0 COMMENT '排序',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_permission_code (permission_code),
  KEY idx_permission_category_sort (category, sort_order)
) ENGINE=InnoDB COMMENT='权限定义表';

CREATE TABLE IF NOT EXISTS role_permission (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '角色权限关系ID',
  role_id BIGINT NOT NULL COMMENT '角色ID',
  permission_id BIGINT NOT NULL COMMENT '权限ID',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_role_permission (role_id, permission_id),
  KEY idx_rp_permission (permission_id),
  CONSTRAINT fk_rp_role FOREIGN KEY (role_id) REFERENCES sys_role(id),
  CONSTRAINT fk_rp_permission FOREIGN KEY (permission_id) REFERENCES sys_permission(id)
) ENGINE=InnoDB COMMENT='角色权限关系表';

-- 初始化权限目录（幂等）
INSERT INTO sys_permission (permission_code, permission_name, category, sort_order)
VALUES
('home.view', '查看首页', '通用', 1),
('room.view', '查看会议室', '会议室', 2),
('room.manage', '管理会议室', '会议室', 3),
('reservation.create', '发起预约', '预约', 4),
('reservation.mine', '查看我的预约', '预约', 5),
('reservation.review', '查看全部预约', '预约', 6),
('approval.manage', '会议审批', '审批', 7),
('repair.create', '提交报修', '报修', 8),
('repair.mine', '查看我的报修', '报修', 9),
('repair.approve', '报修审批', '报修', 10),
('calendar.view', '查看日历', '通用', 11),
('forum.use', '使用论坛', '论坛', 12),
('forum.manage', '管理帖子', '论坛', 13),
('announcement.view', '查看公告', '公告', 14),
('announcement.manage', '管理公告', '公告', 15),
('notification.view', '查看消息', '通用', 16),
('stats.view', '查看统计', '统计', 17),
('profile.manage', '维护个人档案', '通用', 18),
('checkin.board.view', '查看签到看板', '通用', 19),
('user.manage', '用户管理', '系统管理', 20),
('role.manage', '角色权限管理', '系统管理', 21)
ON DUPLICATE KEY UPDATE
permission_name = VALUES(permission_name),
category = VALUES(category),
sort_order = VALUES(sort_order);

-- 为尚未配置权限的角色写入默认权限（USER）
INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
JOIN sys_permission p ON p.permission_code IN (
  'home.view', 'room.view', 'reservation.create', 'reservation.mine', 'repair.create', 'repair.mine',
  'calendar.view', 'forum.use', 'announcement.view', 'notification.view', 'stats.view', 'profile.manage'
)
WHERE r.role_code = 'USER'
  AND NOT EXISTS (SELECT 1 FROM role_permission x WHERE x.role_id = r.id)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- 为尚未配置权限的角色写入默认权限（APPROVER）
INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
JOIN sys_permission p ON p.permission_code IN (
  'home.view', 'room.view', 'reservation.create', 'reservation.mine', 'reservation.review', 'approval.manage',
  'repair.create', 'repair.mine', 'repair.approve', 'calendar.view', 'forum.use', 'announcement.view',
  'notification.view', 'stats.view', 'profile.manage', 'checkin.board.view', 'user.manage'
)
WHERE r.role_code = 'APPROVER'
  AND NOT EXISTS (SELECT 1 FROM role_permission x WHERE x.role_id = r.id)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);

-- 为尚未配置权限的角色写入默认权限（ADMIN = 全量权限）
INSERT INTO role_permission (role_id, permission_id)
SELECT r.id, p.id
FROM sys_role r
JOIN sys_permission p ON 1 = 1
WHERE r.role_code = 'ADMIN'
  AND NOT EXISTS (SELECT 1 FROM role_permission x WHERE x.role_id = r.id)
ON DUPLICATE KEY UPDATE role_id = VALUES(role_id);
