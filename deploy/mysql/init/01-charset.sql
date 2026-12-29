-- Optional MySQL init: ensure utf8mb4 for the oj_judge schema.
-- Database name is created by MYSQL_DATABASE=oj_judge.
ALTER DATABASE oj_judge CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
