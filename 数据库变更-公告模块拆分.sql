-- 公告模块拆分：公告从 notification 表独立到 announcement 表

CREATE TABLE IF NOT EXISTS announcement (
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
  KEY idx_announcement_top_time (is_top, created_at),
  KEY idx_announcement_publisher_time (publisher_id, created_at),
  CONSTRAINT fk_announcement_publisher FOREIGN KEY (publisher_id) REFERENCES sys_user(id)
) ENGINE=InnoDB COMMENT='系统公告表';

-- 兼容旧结构：补 summary 和 is_top 字段
SET @db_name = DATABASE();

SET @sql = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE announcement ADD COLUMN summary VARCHAR(500) NOT NULL DEFAULT '''' COMMENT ''公告简述'' AFTER title',
    'SELECT ''skip summary'''
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db_name
    AND TABLE_NAME = 'announcement'
    AND COLUMN_NAME = 'summary'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE announcement ADD COLUMN is_top TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''是否置顶：0否1是'' AFTER content',
    'SELECT ''skip is_top'''
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db_name
    AND TABLE_NAME = 'announcement'
    AND COLUMN_NAME = 'is_top'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- 历史公告迁移：从 notification 去重导入 announcement
INSERT INTO announcement (title, summary, content, is_top, publisher_id, publisher_name, is_deleted, created_at, updated_at)
SELECT
  src.title,
  LEFT(src.content, 120),
  src.content,
  0,
  src.publisher_id,
  src.publisher_name,
  0,
  src.created_at,
  src.created_at
FROM (
  SELECT
    n.title,
    n.content,
    COALESCE(MIN(n.user_id), 1) AS publisher_id,
    COALESCE((SELECT u.real_name FROM sys_user u WHERE u.id = COALESCE(MIN(n.user_id), 1) LIMIT 1), '管理员') AS publisher_name,
    MIN(n.created_at) AS created_at
  FROM notification n
  WHERE n.title LIKE '【公告】%'
  GROUP BY n.title, n.content
) src
WHERE NOT EXISTS (
  SELECT 1 FROM announcement a
  WHERE a.title = src.title AND a.content = src.content
);

-- 回填 summary（safe update 兼容）
UPDATE announcement a
JOIN (
  SELECT id
  FROM announcement
  WHERE summary IS NULL OR summary = ''
) t ON a.id = t.id
SET a.summary = LEFT(a.content, 120);

-- 迁移后可选清理：删除 notification 中旧公告消息
-- DELETE FROM notification WHERE title LIKE '【公告】%';
