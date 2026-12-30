-- 用户首次通过题目记录。作者：jacobzp
CREATE TABLE problem_accept (
  user_id BIGINT NOT NULL COMMENT '用户 ID',
  problem_id BIGINT NOT NULL COMMENT '题目 ID',
  first_accepted_at DATETIME(3) NOT NULL COMMENT '首次通过时间',
  PRIMARY KEY (user_id, problem_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户通过题目记录表';
