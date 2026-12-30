package com.ojjudge.worker.repo;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * 用户统计原子累加。提交数更新同时锁住该用户行，供后续首次通过判断使用。
 *
 * @author jacobzp
 */
@Repository
public class UserRepository {

    private final JdbcTemplate jdbcTemplate;

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 将用户提交数加一。
     *
     * @param userId 用户 ID
     */
    public void incrementSubmitCount(long userId) {
        jdbcTemplate.update(
                "UPDATE `user` SET submit_count = submit_count + 1 WHERE id = ?", userId);
    }

    /**
     * 将用户通过题数加一。仅在首次通过某题后调用。
     *
     * @param userId 用户 ID
     */
    public void incrementSolvedCount(long userId) {
        jdbcTemplate.update(
                "UPDATE `user` SET solved_count = solved_count + 1 WHERE id = ?", userId);
    }
}
