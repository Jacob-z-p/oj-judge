package com.ojjudge.worker.repo;

/**
 * Worker 读取的提交行。{@code toString()} 不输出源代码。
 *
 * @param id 提交 ID
 * @param problemId 题目 ID
 * @param userId 用户 ID
 * @param language 语言编码
 * @param code 源代码
 * @param status 流程状态
 * @param retryCount 已重试次数
 * @param leaseToken 当前租约令牌
 * @author jacobzp
 */
public record SubmissionRecord(
        long id,
        long problemId,
        long userId,
        String language,
        String code,
        String status,
        int retryCount,
        String leaseToken) {

    @Override
    public String toString() {
        return "SubmissionRecord[id="
                + id
                + ", problemId="
                + problemId
                + ", userId="
                + userId
                + ", language="
                + language
                + ", status="
                + status
                + ", retryCount="
                + retryCount
                + "]";
    }
}
