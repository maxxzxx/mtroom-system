-- 在线交流模块表结构
CREATE TABLE IF NOT EXISTS forum_post (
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

CREATE TABLE IF NOT EXISTS forum_comment (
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

CREATE TABLE IF NOT EXISTS forum_post_like (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '点赞ID',
  post_id BIGINT NOT NULL COMMENT '帖子ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_forum_post_like (post_id, user_id),
  KEY idx_forum_post_like_user (user_id),
  CONSTRAINT fk_forum_post_like_post FOREIGN KEY (post_id) REFERENCES forum_post(id),
  CONSTRAINT fk_forum_post_like_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB COMMENT='帖子点赞表';

CREATE TABLE IF NOT EXISTS forum_post_favorite (
  id BIGINT PRIMARY KEY AUTO_INCREMENT COMMENT '收藏ID',
  post_id BIGINT NOT NULL COMMENT '帖子ID',
  user_id BIGINT NOT NULL COMMENT '用户ID',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY uk_forum_post_favorite (post_id, user_id),
  KEY idx_forum_post_favorite_user (user_id),
  CONSTRAINT fk_forum_post_favorite_post FOREIGN KEY (post_id) REFERENCES forum_post(id),
  CONSTRAINT fk_forum_post_favorite_user FOREIGN KEY (user_id) REFERENCES sys_user(id)
) ENGINE=InnoDB COMMENT='帖子收藏表';

SET @db_name = DATABASE();

SET @sql = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE forum_comment ADD COLUMN parent_comment_id BIGINT NULL COMMENT ''父评论ID（用于回复）'' AFTER post_id',
    'SELECT ''skip parent_comment_id'''
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db_name
    AND TABLE_NAME = 'forum_comment'
    AND COLUMN_NAME = 'parent_comment_id'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE forum_post ADD COLUMN is_top TINYINT(1) NOT NULL DEFAULT 0 COMMENT ''是否置顶：0否1是'' AFTER content',
    'SELECT ''skip is_top'''
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db_name
    AND TABLE_NAME = 'forum_post'
    AND COLUMN_NAME = 'is_top'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE forum_post ADD COLUMN view_count INT NOT NULL DEFAULT 0 COMMENT ''浏览次数'' AFTER content',
    'SELECT ''skip view_count'''
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db_name
    AND TABLE_NAME = 'forum_post'
    AND COLUMN_NAME = 'view_count'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE forum_comment ADD COLUMN reply_to_user_id BIGINT NULL COMMENT ''被回复用户ID'' AFTER user_id',
    'SELECT ''skip reply_to_user_id'''
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db_name
    AND TABLE_NAME = 'forum_comment'
    AND COLUMN_NAME = 'reply_to_user_id'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
  SELECT IF(
    COUNT(*) = 0,
    'ALTER TABLE forum_comment ADD COLUMN reply_to_author_name VARCHAR(50) NULL COMMENT ''被回复人姓名快照'' AFTER reply_to_user_id',
    'SELECT ''skip reply_to_author_name'''
  )
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = @db_name
    AND TABLE_NAME = 'forum_comment'
    AND COLUMN_NAME = 'reply_to_author_name'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
