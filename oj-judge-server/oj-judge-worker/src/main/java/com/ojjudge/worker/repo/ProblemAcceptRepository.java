package com.ojjudge.worker.repo;

import java.time.LocalDateTime;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * 用户首次通过记录。重复插入由 {@code INSERT IGNORE} 忽略。
 *
 * @author jacobzp
 */
@Repository
public class ProblemAcceptRepository {

    private final JdbcTemplate jdbcTemplate;

    public ProblemAcceptRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 写入首次通过记录。已存在时忽略。
     *
     * @param userId 用户 ID
     * @param problemId 题目 ID
     * @param firstAcceptedAt 首次通过时间，由应用写入
     * @return 实际插入行数，已存在时为 0
     */
    public int insertIgnore(long userId, long problemId, LocalDateTime firstAcceptedAt) {
        return jdbcTemplate.update(
                """
                INSERT IGNORE INTO problem_accept (user_id, problem_id, first_accepted_at)
                VALUES (?, ?, ?)
                """,
                userId,
                problemId,
                firstAcceptedAt);
    }
}
