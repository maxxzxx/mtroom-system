-- 校园会议室预约管理系统数据库设计（MySQL 8.0+）
-- 字符集：utf8mb4，排序规则：utf8mb4_0900_ai_ci

CREATE DATABASE IF NOT EXISTS mtroom_system
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

USE mtroom_system;

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- =========================
-- 1. 用户与权限模块
-- =========================
DROP TABLE IF EXISTS user_role;
DROP TABLE IF EXISTS sys_role;
DROP TABLE IF EXISTS sys_user;

CREATE TABLE sys_user (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '用户ID',
  username VARCHAR(50) NOT NULL UNIQUE COMMENT '登录账号',
  password_hash VARCHAR(255) NOT NULL COMMENT '密码哈希',
  real_name VARCHAR(50) NOT NULL COMMENT '真实姓名',
  phone VARCHAR(20) NULL COMMENT '手机号',
  email VARCHAR(100) NULL COMMENT '邮箱',
  user_type ENUM('TEACHER','STUDENT','STAFF','ADMIN') NOT NULL DEFAULT 'STUDENT' COMMENT '用户类型',
  status ENUM('ACTIVE','DISABLED','BLACKLISTED') NOT NULL DEFAULT 'ACTIVE' COMMENT '账号状态',
  credit_score INT NOT NULL DEFAULT 5 COMMENT '信用分（初始5分）',
  banned_until DATETIME NULL COMMENT '封禁截止时间',
  ban_reason VARCHAR(500) NULL COMMENT '拉黑理由',
  last_login_at DATETIME NULL COMMENT '最后登录时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_sys_user_phone (phone),
  UNIQUE KEY uk_sys_user_email (email)
) ENGINE=InnoDB COMMENT='系统用户表';

CREATE TABLE sys_role (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '角色ID',
  role_code VARCHAR(50) NOT NULL UNIQUE COMMENT '角色编码',
  role_name VARCHAR(50) NOT NULL COMMENT '角色名称',
  description VARCHAR(255) NULL COMMENT '角色说明',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='系统角色表';

CREATE TABLE user_role (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  role_id BIGINT NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_user_role (user_id, role_id),
  KEY idx_user_role_user (user_id),
  KEY idx_user_role_role (role_id),
  CONSTRAINT fk_user_role_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  CONSTRAINT fk_user_role_role FOREIGN KEY (role_id) REFERENCES sys_role(id)
) ENGINE=InnoDB COMMENT='用户角色关联表';

-- =========================
-- 2. 会议室管理模块
-- =========================
DROP TABLE IF EXISTS room_equipment;
DROP TABLE IF EXISTS equipment_dict;
DROP TABLE IF EXISTS meeting_room;

CREATE TABLE meeting_room (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '会议室ID',
  room_code VARCHAR(50) NOT NULL UNIQUE COMMENT '会议室编号',
  room_name VARCHAR(100) NOT NULL COMMENT '会议室名称',
  building VARCHAR(100) NOT NULL COMMENT '楼栋',
  room_no VARCHAR(50) NOT NULL COMMENT '房间号',
  capacity INT NOT NULL COMMENT '容纳人数',
  image_url VARCHAR(255) NULL COMMENT '会议室图片URL',
  status ENUM('AVAILABLE','MAINTENANCE','DISABLED','PAUSED') NOT NULL DEFAULT 'AVAILABLE' COMMENT '状态：可用/维护/停用/暂停',
  remark VARCHAR(500) NULL COMMENT '备注',
  created_by BIGINT NULL,
  updated_by BIGINT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_meeting_room_capacity (capacity),
  KEY idx_meeting_room_status (status),
  KEY idx_meeting_room_building_roomno (building, room_no),
  CONSTRAINT fk_meeting_room_created_by FOREIGN KEY (created_by) REFERENCES sys_user(id),
  CONSTRAINT fk_meeting_room_updated_by FOREIGN KEY (updated_by) REFERENCES sys_user(id),
  CONSTRAINT ck_meeting_room_capacity CHECK (capacity > 0)
) ENGINE=InnoDB COMMENT='会议室基础信息表';

CREATE TABLE equipment_dict (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  equip_code VARCHAR(50) NOT NULL UNIQUE COMMENT '设备编码',
  equip_name VARCHAR(100) NOT NULL COMMENT '设备名称',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB COMMENT='设备字典表';

CREATE TABLE room_equipment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  room_id BIGINT NOT NULL,
  equipment_id BIGINT NOT NULL,
  quantity INT NOT NULL DEFAULT 1 COMMENT '数量',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_room_equipment (room_id, equipment_id),
  KEY idx_room_equipment_room (room_id),
  KEY idx_room_equipment_equipment (equipment_id),
  CONSTRAINT fk_room_equipment_room FOREIGN KEY (room_id) REFERENCES meeting_room(id),
  CONSTRAINT fk_room_equipment_equipment FOREIGN KEY (equipment_id) REFERENCES equipment_dict(id),
  CONSTRAINT ck_room_equipment_quantity CHECK (quantity > 0)
) ENGINE=InnoDB COMMENT='会议室设备关联表';

-- =========================
-- 3. 预约与审批模块
-- =========================
DROP TABLE IF EXISTS reservation_approval;
DROP TABLE IF EXISTS reservation;

CREATE TABLE reservation (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '预约ID',
  booking_no VARCHAR(40) NOT NULL UNIQUE COMMENT '预约单号',
  topic VARCHAR(200) NOT NULL COMMENT '会议主题',
  applicant_id BIGINT NOT NULL COMMENT '申请人ID',
  applicant_name VARCHAR(50) NOT NULL COMMENT '申请人快照',
  contact_phone VARCHAR(20) NOT NULL COMMENT '联系方式',
  room_id BIGINT NOT NULL COMMENT '会议室ID',
  booking_date DATE NOT NULL COMMENT '预约日期',
  start_time TIME NOT NULL COMMENT '开始时间',
  end_time TIME NOT NULL COMMENT '结束时间',
  attendee_count INT NOT NULL COMMENT '参会人数',
  description VARCHAR(1000) NULL COMMENT '会议说明',
  checkin_at DATETIME NULL COMMENT '签到时间',
  checkin_photo LONGTEXT NULL COMMENT '签到照片（Base64/URL）',
  checkin_status ENUM('NONE','ONTIME','LATE','ABSENT') NOT NULL DEFAULT 'NONE' COMMENT '签到状态',
  status ENUM('PENDING','APPROVED','REJECTED','CANCELLED','FINISHED') NOT NULL DEFAULT 'PENDING' COMMENT '预约状态',
  cancelled_at DATETIME NULL COMMENT '取消时间',
  cancelled_by BIGINT NULL COMMENT '取消人ID',
  cancel_reason VARCHAR(500) NULL COMMENT '取消原因',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_reservation_room_date_time (room_id, booking_date, start_time, end_time),
  KEY idx_reservation_applicant (applicant_id, created_at),
  KEY idx_reservation_status (status),
  KEY idx_reservation_booking_date (booking_date),
  CONSTRAINT fk_reservation_applicant FOREIGN KEY (applicant_id) REFERENCES sys_user(id),
  CONSTRAINT fk_reservation_room FOREIGN KEY (room_id) REFERENCES meeting_room(id),
  CONSTRAINT fk_reservation_cancelled_by FOREIGN KEY (cancelled_by) REFERENCES sys_user(id),
  CONSTRAINT ck_reservation_time CHECK (start_time < end_time),
  CONSTRAINT ck_reservation_attendee CHECK (attendee_count > 0)
) ENGINE=InnoDB COMMENT='会议室预约主表';

CREATE TABLE user_credit_record (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '记录ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  reservation_id BIGINT NULL COMMENT '关联预约ID',
  operator_id BIGINT NULL COMMENT '操作人ID（审批人员）',
  score_change INT NOT NULL COMMENT '分值变化（负数为扣分）',
  score_before INT NOT NULL COMMENT '变更前分数',
  score_after INT NOT NULL COMMENT '变更后分数',
  reason_type VARCHAR(50) NOT NULL COMMENT '原因类型',
  reason_detail VARCHAR(500) NULL COMMENT '原因说明',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_credit_user_time (user_id, created_at),
  CONSTRAINT fk_credit_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  CONSTRAINT fk_credit_reservation FOREIGN KEY (reservation_id) REFERENCES reservation(id),
  CONSTRAINT fk_credit_operator FOREIGN KEY (operator_id) REFERENCES sys_user(id)
) ENGINE=InnoDB COMMENT='用户信用分变更记录表';

CREATE TABLE reservation_approval (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '审批记录ID',
  reservation_id BIGINT NOT NULL COMMENT '预约ID',
  approver_id BIGINT NOT NULL COMMENT '审批人ID',
  decision ENUM('APPROVED','REJECTED') NOT NULL COMMENT '审批结果',
  comment VARCHAR(500) NULL COMMENT '审批意见',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_approval_reservation (reservation_id),
  KEY idx_approval_approver (approver_id),
  CONSTRAINT fk_approval_reservation FOREIGN KEY (reservation_id) REFERENCES reservation(id),
  CONSTRAINT fk_approval_approver FOREIGN KEY (approver_id) REFERENCES sys_user(id)
) ENGINE=InnoDB COMMENT='预约审批记录表';

-- =========================
-- 4. 通知模块
-- =========================
DROP TABLE IF EXISTS notification;

CREATE TABLE notification (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '通知ID',
  user_id BIGINT NOT NULL COMMENT '接收用户ID',
  reservation_id BIGINT NULL COMMENT '关联预约ID',
  notice_type ENUM('APPROVAL_RESULT','MEETING_REMINDER','SYSTEM') NOT NULL COMMENT '通知类型',
  title VARCHAR(200) NOT NULL COMMENT '通知标题',
  content VARCHAR(2000) NOT NULL COMMENT '通知内容',
  is_read TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否已读：0否1是',
  read_at DATETIME NULL COMMENT '读取时间',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_notification_user_read (user_id, is_read, created_at),
  KEY idx_notification_reservation (reservation_id),
  CONSTRAINT fk_notification_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  CONSTRAINT fk_notification_reservation FOREIGN KEY (reservation_id) REFERENCES reservation(id)
) ENGINE=InnoDB COMMENT='消息通知表';

-- =========================
-- 4.1 公告模块（独立于消息通知）
-- =========================
DROP TABLE IF EXISTS announcement;

CREATE TABLE announcement (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '公告ID',
  title VARCHAR(200) NOT NULL COMMENT '公告标题',
  summary VARCHAR(500) NOT NULL COMMENT '公告简述',
  content VARCHAR(2000) NOT NULL COMMENT '公告内容',
  is_top TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否置顶：0否1是',
  publisher_id BIGINT NOT NULL COMMENT '发布人ID',
  publisher_name VARCHAR(50) NOT NULL COMMENT '发布人姓名快照',
  is_deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否1是',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_announcement_deleted_time (is_deleted, created_at),
  KEY idx_announcement_publisher_time (publisher_id, created_at),
  CONSTRAINT fk_announcement_publisher FOREIGN KEY (publisher_id) REFERENCES sys_user(id)
) ENGINE=InnoDB COMMENT='系统公告表';

-- =========================
-- 4.2 在线交流模块
-- =========================
DROP TABLE IF EXISTS forum_post_favorite;
DROP TABLE IF EXISTS forum_post_like;
DROP TABLE IF EXISTS forum_comment;
DROP TABLE IF EXISTS forum_post;

CREATE TABLE forum_post (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '帖子ID',
  user_id BIGINT NOT NULL COMMENT '发帖人ID',
  author_name VARCHAR(50) NOT NULL COMMENT '发帖人姓名快照',
  title VARCHAR(200) NOT NULL COMMENT '帖子标题',
  content TEXT NOT NULL COMMENT '帖子内容',
  is_top TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否置顶：0否1是',
  view_count INT NOT NULL DEFAULT 0 COMMENT '浏览次数',
  is_deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否1是',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_forum_post_user_time (user_id, created_at),
  KEY idx_forum_post_deleted_time (is_deleted, created_at),
  CONSTRAINT fk_forum_post_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB COMMENT='在线交流帖子表';

CREATE TABLE forum_comment (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '评论ID',
  post_id BIGINT NOT NULL COMMENT '帖子ID',
  parent_comment_id BIGINT NULL COMMENT '父评论ID（用于回复）',
  user_id BIGINT NOT NULL COMMENT '评论人ID',
  reply_to_user_id BIGINT NULL COMMENT '被回复用户ID',
  reply_to_author_name VARCHAR(50) NULL COMMENT '被回复人姓名快照',
  author_name VARCHAR(50) NOT NULL COMMENT '评论人姓名快照',
  content VARCHAR(1000) NOT NULL COMMENT '评论内容',
  is_deleted TINYINT(1) NOT NULL DEFAULT 0 COMMENT '逻辑删除：0否1是',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  KEY idx_forum_comment_parent (parent_comment_id),
  KEY idx_forum_comment_post_time (post_id, created_at),
  KEY idx_forum_comment_user_time (user_id, created_at),
  CONSTRAINT fk_forum_comment_post FOREIGN KEY (post_id) REFERENCES forum_post(id),
  CONSTRAINT fk_forum_comment_parent FOREIGN KEY (parent_comment_id) REFERENCES forum_comment(id),
  CONSTRAINT fk_forum_comment_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB COMMENT='在线交流评论表';

CREATE TABLE forum_post_like (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '点赞ID',
  post_id BIGINT NOT NULL COMMENT '帖子ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_forum_post_like (post_id, user_id),
  KEY idx_forum_post_like_user (user_id),
  CONSTRAINT fk_forum_post_like_post FOREIGN KEY (post_id) REFERENCES forum_post(id),
  CONSTRAINT fk_forum_post_like_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB COMMENT='帖子点赞表';

CREATE TABLE forum_post_favorite (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '收藏ID',
  post_id BIGINT NOT NULL COMMENT '帖子ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_forum_post_favorite (post_id, user_id),
  KEY idx_forum_post_favorite_user (user_id),
  CONSTRAINT fk_forum_post_favorite_post FOREIGN KEY (post_id) REFERENCES forum_post(id),
  CONSTRAINT fk_forum_post_favorite_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB COMMENT='帖子收藏表';

-- =========================
-- 5. 系统日志模块
-- =========================
DROP TABLE IF EXISTS login_log;
DROP TABLE IF EXISTS operation_log;

CREATE TABLE login_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NULL,
  username VARCHAR(50) NOT NULL,
  login_result ENUM('SUCCESS','FAIL') NOT NULL,
  ip_address VARCHAR(64) NULL,
  user_agent VARCHAR(500) NULL,
  message VARCHAR(255) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_login_log_user_time (user_id, created_at),
  KEY idx_login_log_username_time (username, created_at),
  CONSTRAINT fk_login_log_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB COMMENT='登录日志表';

CREATE TABLE operation_log (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NULL,
  module VARCHAR(50) NOT NULL COMMENT '模块名：ROOM/RESERVATION/APPROVAL/USER/REPORT',
  action VARCHAR(50) NOT NULL COMMENT '动作：CREATE/UPDATE/DELETE/APPROVE/REJECT/CANCEL/EXPORT',
  target_type VARCHAR(50) NULL COMMENT '目标类型',
  target_id BIGINT NULL COMMENT '目标ID',
  detail VARCHAR(2000) NULL COMMENT '操作详情',
  ip_address VARCHAR(64) NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  KEY idx_operation_log_user_time (user_id, created_at),
  KEY idx_operation_log_module_action_time (module, action, created_at),
  CONSTRAINT fk_operation_log_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB COMMENT='系统操作日志表';

-- =========================
-- 6. 冲突检测与业务触发器
-- =========================
DROP TRIGGER IF EXISTS trg_reservation_before_insert;
DROP TRIGGER IF EXISTS trg_reservation_before_update;
DROP TRIGGER IF EXISTS trg_approval_after_insert;

DELIMITER $$

CREATE TRIGGER trg_reservation_before_insert
BEFORE INSERT ON reservation
FOR EACH ROW
BEGIN
  DECLARE room_status VARCHAR(20);
  DECLARE overlap_count INT DEFAULT 0;

  SELECT status INTO room_status
  FROM meeting_room
  WHERE id = NEW.room_id
  LIMIT 1;

  IF room_status IS NULL THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '会议室不存在';
  END IF;

  IF room_status <> 'AVAILABLE' THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '当前会议室不可预约';
  END IF;

  SELECT COUNT(1) INTO overlap_count
  FROM reservation r
  WHERE r.room_id = NEW.room_id
    AND r.booking_date = NEW.booking_date
    AND r.status IN ('PENDING', 'APPROVED')
    AND NOT (NEW.end_time <= r.start_time OR NEW.start_time >= r.end_time);

  IF overlap_count > 0 THEN
    SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '预约时间冲突，禁止提交';
  END IF;
END$$

CREATE TRIGGER trg_reservation_before_update
BEFORE UPDATE ON reservation
FOR EACH ROW
BEGIN
  DECLARE overlap_count INT DEFAULT 0;

  -- 仅在调整时间、日期或会议室时检测冲突
  IF (NEW.room_id <> OLD.room_id)
     OR (NEW.booking_date <> OLD.booking_date)
     OR (NEW.start_time <> OLD.start_time)
     OR (NEW.end_time <> OLD.end_time) THEN

    SELECT COUNT(1) INTO overlap_count
    FROM reservation r
    WHERE r.id <> OLD.id
      AND r.room_id = NEW.room_id
      AND r.booking_date = NEW.booking_date
      AND r.status IN ('PENDING', 'APPROVED')
      AND NOT (NEW.end_time <= r.start_time OR NEW.start_time >= r.end_time);

    IF overlap_count > 0 THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '修改后的预约时间冲突';
    END IF;
  END IF;

  -- 仅允许会议开始前取消（状态改为 CANCELLED）
  IF NEW.status = 'CANCELLED' AND OLD.status <> 'CANCELLED' THEN
    IF TIMESTAMP(OLD.booking_date, OLD.start_time) <= NOW() THEN
      SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT = '会议开始后不可取消';
    END IF;
  END IF;
END$$

CREATE TRIGGER trg_approval_after_insert
AFTER INSERT ON reservation_approval
FOR EACH ROW
BEGIN
  IF NEW.decision = 'APPROVED' THEN
    UPDATE reservation
    SET status = 'APPROVED', updated_at = CURRENT_TIMESTAMP
    WHERE id = NEW.reservation_id;
  ELSEIF NEW.decision = 'REJECTED' THEN
    UPDATE reservation
    SET status = 'REJECTED', updated_at = CURRENT_TIMESTAMP
    WHERE id = NEW.reservation_id;
  END IF;
END$$

DELIMITER ;

-- =========================
-- 7. 统计分析视图（用于图表与报表导出）
-- =========================
DROP VIEW IF EXISTS v_room_usage_stats;
DROP VIEW IF EXISTS v_booking_daily_stats;
DROP VIEW IF EXISTS v_booking_monthly_stats;
DROP VIEW IF EXISTS v_approval_rate;
DROP VIEW IF EXISTS v_room_booking_frequency;

CREATE VIEW v_room_usage_stats AS
SELECT
  r.room_id,
  mr.room_code,
  mr.room_name,
  COUNT(*) AS usage_count,
  ROUND(SUM(TIMESTAMPDIFF(MINUTE,
        TIMESTAMP(r.booking_date, r.start_time),
        TIMESTAMP(r.booking_date, r.end_time))) / 60, 2) AS usage_hours
FROM reservation r
JOIN meeting_room mr ON mr.id = r.room_id
WHERE r.status IN ('APPROVED', 'FINISHED')
GROUP BY r.room_id, mr.room_code, mr.room_name;

CREATE VIEW v_booking_daily_stats AS
SELECT
  booking_date,
  COUNT(*) AS booking_count
FROM reservation
GROUP BY booking_date;

CREATE VIEW v_booking_monthly_stats AS
SELECT
  DATE_FORMAT(booking_date, '%Y-%m') AS booking_month,
  COUNT(*) AS booking_count
FROM reservation
GROUP BY DATE_FORMAT(booking_date, '%Y-%m');

CREATE VIEW v_approval_rate AS
SELECT
  DATE_FORMAT(created_at, '%Y-%m') AS stat_month,
  SUM(CASE WHEN status = 'APPROVED' THEN 1 ELSE 0 END) AS approved_count,
  SUM(CASE WHEN status IN ('APPROVED', 'REJECTED') THEN 1 ELSE 0 END) AS reviewed_count,
  CASE
    WHEN SUM(CASE WHEN status IN ('APPROVED', 'REJECTED') THEN 1 ELSE 0 END) = 0 THEN 0
    ELSE ROUND(
      SUM(CASE WHEN status = 'APPROVED' THEN 1 ELSE 0 END)
      / SUM(CASE WHEN status IN ('APPROVED', 'REJECTED') THEN 1 ELSE 0 END)
      * 100, 2
    )
  END AS approval_rate_percent
FROM reservation
GROUP BY DATE_FORMAT(created_at, '%Y-%m');

CREATE VIEW v_room_booking_frequency AS
SELECT
  room_id,
  COUNT(*) AS booking_frequency
FROM reservation
GROUP BY room_id;

-- =========================
-- 8. 初始化基础数据
-- =========================
INSERT INTO sys_role(role_code, role_name, description) VALUES
('USER', '普通用户', '查询会议室、提交预约、查看个人预约'),
('APPROVER', '审批人员', '审核预约申请'),
('ADMIN', '系统管理员', '管理会议室、用户、预约记录')
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name), description = VALUES(description);

INSERT INTO equipment_dict(equip_code, equip_name) VALUES
('PROJECTOR', '投影仪'),
('SPEAKER', '音响'),
('WHITEBOARD', '白板'),
('MICROPHONE', '麦克风')
ON DUPLICATE KEY UPDATE equip_name = VALUES(equip_name);

SET FOREIGN_KEY_CHECKS = 1;
