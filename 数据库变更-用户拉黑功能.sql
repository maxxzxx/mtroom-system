USE mtroom_system;

ALTER TABLE sys_user
  MODIFY COLUMN status ENUM('ACTIVE','DISABLED','BLACKLISTED') NOT NULL DEFAULT 'ACTIVE' COMMENT '账号状态',
  ADD COLUMN credit_score INT NOT NULL DEFAULT 5 COMMENT '信用分（初始5分）' AFTER status,
  ADD COLUMN banned_until DATETIME NULL COMMENT '封禁截止时间' AFTER status,
  ADD COLUMN ban_reason VARCHAR(500) NULL COMMENT '拉黑理由' AFTER banned_until;

ALTER TABLE reservation
  ADD COLUMN checkin_at DATETIME NULL COMMENT '签到时间' AFTER description,
  ADD COLUMN checkin_photo LONGTEXT NULL COMMENT '签到照片（Base64/URL）' AFTER checkin_at,
  ADD COLUMN checkin_status ENUM('NONE','ONTIME','LATE','ABSENT') NOT NULL DEFAULT 'NONE' COMMENT '签到状态' AFTER checkin_photo;

ALTER TABLE reservation
  MODIFY COLUMN checkin_photo LONGTEXT NULL COMMENT '签到照片（Base64/URL）';

ALTER TABLE reservation
  MODIFY COLUMN checkin_status ENUM('NONE','ONTIME','LATE','ABSENT') NOT NULL DEFAULT 'NONE' COMMENT '签到状态';

CREATE TABLE IF NOT EXISTS user_credit_record (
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
);
