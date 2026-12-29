-- P1 用户表。作者：jacobzp
-- 主键由应用侧 ASSIGN_ID 赋值，不使用自增。管理员由启动引导创建，不在本脚本插入。

CREATE TABLE `user` (
  id BIGINT NOT NULL,
  username VARCHAR(32) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  nickname VARCHAR(32) NOT NULL,
  bio VARCHAR(256) NOT NULL DEFAULT '',
  role VARCHAR(16) NOT NULL,
  status VARCHAR(16) NOT NULL,
  solved_count INT NOT NULL DEFAULT 0,
  submit_count INT NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  UNIQUE KEY uk_username (username),
  KEY idx_role_status (role, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
