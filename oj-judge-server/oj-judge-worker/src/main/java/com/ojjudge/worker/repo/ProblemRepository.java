package com.ojjudge.worker.repo;

import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * 读取题目限制与用例。已受理提交即使题目下架或删除也继续判题，因此不过滤 {@code status} 和 {@code deleted}。
 *
 * @author jacobzp
 */
@Repository
public class ProblemRepository {

    private final JdbcTemplate jdbcTemplate;

    public ProblemRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 读取题目时间与内存限制。
     *
     * @param problemId 题目 ID
     * @return 题目数据
     */
    public Optional<ProblemJudgeData> findById(long problemId) {
        List<ProblemJudgeData> rows =
                jdbcTemplate.query(
                        "SELECT id, time_limit_ms, memory_limit_kb FROM problem WHERE id = ?",
                        (rs, rowNum) ->
                                new ProblemJudgeData(
                                        rs.getLong("id"),
                                        rs.getInt("time_limit_ms"),
                                        rs.getInt("memory_limit_kb")),
                        problemId);
        return rows.stream().findFirst();
    }

    /**
     * 按序号升序读取全部用例。
     *
     * @param problemId 题目 ID
     * @return 用例列表
     */
    public List<ProblemCaseData> findCases(long problemId) {
        return jdbcTemplate.query(
                """
                SELECT seq, input_data, output_data
                FROM problem_case WHERE problem_id = ? ORDER BY seq
                """,
                (rs, rowNum) ->
                        new ProblemCaseData(
                                rs.getInt("seq"),
                                rs.getString("input_data"),
                                rs.getString("output_data")),
                problemId);
    }

    /**
     * 累加题目提交数与通过数。不修改 {@code updated_at}。
     *
     * @param problemId 题目 ID
     * @param acceptDelta AC 时为 1，否则为 0
     */
    public void incrementFinishedStats(long problemId, int acceptDelta) {
        jdbcTemplate.update(
                """
                UPDATE problem
                SET submit_count = submit_count + 1, accept_count = accept_count + ?
                WHERE id = ?
                """,
                acceptDelta,
                problemId);
    }
}
