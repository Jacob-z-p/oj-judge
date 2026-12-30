package com.ojjudge.worker.judge;

import com.ojjudge.common.enums.Verdict;
import java.time.LocalDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * 在同一事务内回写判题结果并按固定顺序累加统计。影响 0 行时不做统计。不修改题目 {@code updated_at}。
 *
 * @author jacobzp
 */
@Repository
public class JudgeResultWriter {

    private static final Logger log = LoggerFactory.getLogger(JudgeResultWriter.class);

    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate transactionTemplate;
    private final ObjectMapper objectMapper;

    public JudgeResultWriter(
            JdbcTemplate jdbcTemplate,
            PlatformTransactionManager transactionManager,
            ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.objectMapper = objectMapper;
    }

    /**
     * 回写 {@code FINISHED} 结果。仅当租约匹配时更新统计。
     *
     * @param submissionId 提交 ID
     * @param problemId 题目 ID
     * @param userId 用户 ID
     * @param leaseToken 当前租约
     * @param outcome 判定结果
     * @return 本次回写生效时为 {@code true}
     */
    public boolean writeFinished(
            long submissionId,
            long problemId,
            long userId,
            String leaseToken,
            JudgeOutcome outcome) {
        Boolean written =
                transactionTemplate.execute(status ->
                        writeFinishedInTx(submissionId, problemId, userId, leaseToken, outcome));
        return Boolean.TRUE.equals(written);
    }

    private boolean writeFinishedInTx(
            long submissionId,
            long problemId,
            long userId,
            String leaseToken,
            JudgeOutcome outcome) {
        String judgeInfoJson = toJson(outcome);
        int updated =
                jdbcTemplate.update(
                        """
                        UPDATE submission
                        SET status = 'FINISHED', verdict = ?, time_used_ms = ?, memory_used_kb = ?,
                            failed_case_seq = ?, message = ?, judge_info = CAST(? AS JSON),
                            judged_at = ?, lease_token = NULL
                        WHERE id = ? AND status = 'JUDGING' AND lease_token = ?
                        """,
                        outcome.verdict().name(),
                        outcome.timeUsedMs(),
                        outcome.memoryUsedKb(),
                        outcome.failedCaseSeq(),
                        outcome.message(),
                        judgeInfoJson,
                        LocalDateTime.now(),
                        submissionId,
                        leaseToken);
        if (updated == 0) {
            log.info("Skip statistics because lease write missed");
            return false;
        }

        int acceptDelta = outcome.verdict() == Verdict.AC ? 1 : 0;
        jdbcTemplate.update(
                """
                UPDATE problem
                SET submit_count = submit_count + 1, accept_count = accept_count + ?
                WHERE id = ?
                """,
                acceptDelta,
                problemId);
        jdbcTemplate.update(
                "UPDATE `user` SET submit_count = submit_count + 1 WHERE id = ?", userId);
        if (outcome.verdict() == Verdict.AC) {
            int inserted =
                    jdbcTemplate.update(
                            """
                            INSERT IGNORE INTO problem_accept (user_id, problem_id, first_accepted_at)
                            VALUES (?, ?, ?)
                            """,
                            userId,
                            problemId,
                            LocalDateTime.now());
            if (inserted == 1) {
                jdbcTemplate.update(
                        "UPDATE `user` SET solved_count = solved_count + 1 WHERE id = ?", userId);
            }
        }
        return true;
    }

    private String toJson(JudgeOutcome outcome) {
        try {
            return objectMapper.writeValueAsString(outcome.judgeInfo());
        } catch (JacksonException ex) {
            throw new IllegalStateException("failed to serialize judge_info", ex);
        }
    }
}
