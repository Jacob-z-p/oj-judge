-- P1 题目与用例表。作者：jacobzp
-- problem.samples 为对用户可见样例的冗余 JSON；权威数据在 problem_case。
-- problem_case 不做逻辑删除，覆盖保存时按题目物理删除后重插。

CREATE TABLE problem (
  id BIGINT NOT NULL,
  title VARCHAR(128) NOT NULL,
  slug VARCHAR(128) NULL,
  difficulty VARCHAR(16) NOT NULL,
  tags JSON NOT NULL,
  statement_md MEDIUMTEXT NOT NULL,
  input_desc TEXT NOT NULL,
  output_desc TEXT NOT NULL,
  samples JSON NOT NULL,
  answer_md MEDIUMTEXT NULL,
  time_limit_ms INT NOT NULL,
  memory_limit_kb INT NOT NULL,
  languages JSON NOT NULL,
  status VARCHAR(16) NOT NULL,
  submit_count INT NOT NULL DEFAULT 0,
  accept_count INT NOT NULL DEFAULT 0,
  created_by BIGINT NOT NULL,
  created_at DATETIME(3) NOT NULL,
  updated_at DATETIME(3) NOT NULL,
  deleted TINYINT NOT NULL DEFAULT 0,
  PRIMARY KEY (id),
  KEY idx_status_updated (status, updated_at),
  KEY idx_difficulty (difficulty)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE problem_case (
  id BIGINT NOT NULL,
  problem_id BIGINT NOT NULL,
  seq INT NOT NULL,
  input_data MEDIUMTEXT NOT NULL,
  output_data MEDIUMTEXT NOT NULL,
  sample TINYINT NOT NULL DEFAULT 0,
  score INT NOT NULL DEFAULT 0,
  created_at DATETIME(3) NOT NULL,
  PRIMARY KEY (id),
  UNIQUE KEY uk_problem_seq (problem_id, seq),
  KEY idx_problem_sample (problem_id, sample)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
