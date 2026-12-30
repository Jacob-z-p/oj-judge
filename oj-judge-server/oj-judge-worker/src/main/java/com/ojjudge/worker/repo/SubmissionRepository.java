package com.ojjudge.worker.repo;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * 提交表条件更新与恢复扫描。时间比较一律使用数据库 {@code NOW(3)}。
 *
 * @author jacobzp
 */
@Repository
public class SubmissionRepository {

    private final JdbcTemplate jdbcTemplate;

    public SubmissionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 仅当状态为 {@code PENDING} 时领取，写入租约令牌和 {@code claimed_at}。
     *
     * @param id 提交 ID
     * @param leaseToken 32 位无横线 UUID
     * @return 领取成功时为 {@code true}
     */
    public boolean claim(long id, String leaseToken) {
        int updated =
                jdbcTemplate.update(
                        """
                        UPDATE submission
                        SET status = 'JUDGING', claimed_at = NOW(3), lease_token = ?
                        WHERE id = ? AND status = 'PENDING'
                        """,
                        leaseToken,
                        id);
        return updated == 1;
    }

    /**
     * 按主键读取提交。不存在时返回空。
     *
     * @param id 提交 ID
     * @return 提交行
     */
    public Optional<SubmissionRecord> findById(long id) {
        List<SubmissionRecord> rows =
                jdbcTemplate.query(
                        """
                        SELECT id, problem_id, user_id, language, code, status, retry_count, lease_token
                        FROM submission WHERE id = ?
                        """,
                        (rs, rowNum) ->
                                new SubmissionRecord(
                                        rs.getLong("id"),
                                        rs.getLong("problem_id"),
                                        rs.getLong("user_id"),
                                        rs.getString("language"),
                                        rs.getString("code"),
                                        rs.getString("status"),
                                        rs.getInt("retry_count"),
                                        rs.getString("lease_token")),
                        id);
        return rows.stream().findFirst();
    }

    /**
     * 安排重试：回到 {@code PENDING}，增加重试次数，并推迟 {@code dispatch_at}。
     *
     * @param id 提交 ID
     * @param leaseToken 当前租约
     * @param delaySeconds 延迟秒数
     * @return 更新成功时为 {@code true}
     */
    public boolean scheduleRetry(long id, String leaseToken, int delaySeconds) {
        int updated =
                jdbcTemplate.update(
                        """
                        UPDATE submission
                        SET status = 'PENDING', retry_count = retry_count + 1,
                            dispatch_at = DATE_ADD(NOW(3), INTERVAL ? SECOND), lease_token = NULL
                        WHERE id = ? AND status = 'JUDGING' AND lease_token = ?
                        """,
                        delaySeconds,
                        id,
                        leaseToken);
        return updated == 1;
    }

    /**
     * 超过重试次数或不可重试时标记 {@code FAILED} / {@code SE}。
     *
     * @param id 提交 ID
     * @param leaseToken 当前租约
     * @param judgedAt 完成时间，由应用写入
     * @return 更新成功时为 {@code true}
     */
    public boolean markFailed(long id, String leaseToken, LocalDateTime judgedAt) {
        int updated =
                jdbcTemplate.update(
                        """
                        UPDATE submission
                        SET status = 'FAILED', verdict = 'SE',
                            message = '判题服务异常，请稍后重新提交',
                            judged_at = ?, lease_token = NULL, judge_info = NULL
                        WHERE id = ? AND status = 'JUDGING' AND lease_token = ?
                        """,
                        judgedAt,
                        id,
                        leaseToken);
        return updated == 1;
    }

    /**
     * 仅当仍为 {@code JUDGING} 且租约匹配时回写 {@code FINISHED} 结果，并清空租约。
     *
     * @param id 提交 ID
     * @param leaseToken 当前租约
     * @param verdict 判定结论
     * @param timeUsedMs 耗时，可空
     * @param memoryUsedKb 内存，可空
     * @param failedCaseSeq 首个失败用例序号，可空
     * @param message 错误摘要，可空
     * @param judgeInfoJson {@code judge_info} JSON 文本
     * @param judgedAt 完成时间，由应用写入
     * @return 影响行数
     */
    public int finishJudging(
            long id,
            String leaseToken,
            String verdict,
            Integer timeUsedMs,
            Integer memoryUsedKb,
            Integer failedCaseSeq,
            String message,
            String judgeInfoJson,
            LocalDateTime judgedAt) {
        return jdbcTemplate.update(
                """
                UPDATE submission
                SET status = 'FINISHED', verdict = ?, time_used_ms = ?, memory_used_kb = ?,
                    failed_case_seq = ?, message = ?, judge_info = CAST(? AS JSON),
                    judged_at = ?, lease_token = NULL
                WHERE id = ? AND status = 'JUDGING' AND lease_token = ?
                """,
                verdict,
                timeUsedMs,
                memoryUsedKb,
                failedCaseSeq,
                message,
                judgeInfoJson,
                judgedAt,
                id,
                leaseToken);
    }

    /**
     * 查询到期仍未领取的 PENDING 提交。
     *
     * @param limit 最大条数
     * @return 提交 ID 列表
     */
    public List<Long> findDuePending(int limit) {
        return jdbcTemplate.query(
                """
                SELECT id FROM submission
                WHERE status = 'PENDING' AND dispatch_at <= NOW(3)
                ORDER BY dispatch_at, id
                LIMIT ?
                """,
                (rs, rowNum) -> rs.getLong("id"),
                limit);
    }

    /**
     * 把到期 PENDING 的 {@code dispatch_at} 条件更新为指定秒数之后，避免多 Worker 重复投递。
     *
     * @param id 提交 ID
     * @param delaySeconds 推迟秒数
     * @return 抢到投递权时为 {@code true}
     */
    public boolean bumpDispatch(long id, int delaySeconds) {
        int updated =
                jdbcTemplate.update(
                        """
                        UPDATE submission
                        SET dispatch_at = DATE_ADD(NOW(3), INTERVAL ? SECOND)
                        WHERE id = ? AND status = 'PENDING' AND dispatch_at <= NOW(3)
                        """,
                        delaySeconds,
                        id);
        return updated == 1;
    }

    /**
     * 查询租约已过期的 JUDGING 提交。
     *
     * @param leaseSeconds 租约秒数
     * @param limit 最大条数
     * @return 过期租约
     */
    public List<ExpiredLease> findExpiredLeases(int leaseSeconds, int limit) {
        return jdbcTemplate.query(
                """
                SELECT id, lease_token, retry_count FROM submission
                WHERE status = 'JUDGING'
                  AND claimed_at < DATE_SUB(NOW(3), INTERVAL ? SECOND)
                  AND lease_token IS NOT NULL
                ORDER BY claimed_at, id
                LIMIT ?
                """,
                (rs, rowNum) ->
                        new ExpiredLease(
                                rs.getLong("id"),
                                rs.getString("lease_token"),
                                rs.getInt("retry_count")),
                leaseSeconds,
                limit);
    }

    /**
     * 读取当前重试次数，供写死信使用。
     *
     * @param id 提交 ID
     * @return 重试次数，不存在时为 0
     */
    public int currentRetryCount(long id) {
        Integer count =
                jdbcTemplate.query(
                        "SELECT retry_count FROM submission WHERE id = ?",
                        rs -> rs.next() ? rs.getInt(1) : 0,
                        id);
        return count == null ? 0 : count;
    }
}
