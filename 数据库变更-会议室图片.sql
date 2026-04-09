-- 会议室图片字段变更
ALTER TABLE meeting_room
  ADD COLUMN image_url VARCHAR(255) NULL COMMENT '会议室图片URL' AFTER capacity;
