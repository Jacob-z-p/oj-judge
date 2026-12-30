package com.ojjudge.worker.repo;

/**
 * 已过期的 JUDGING 租约。
 *
 * @param submissionId 提交 ID
 * @param leaseToken 过期时的租约令牌
 * @param retryCount 已重试次数
 * @author jacobzp
 */
public record ExpiredLease(long submissionId, String leaseToken, int retryCount) {}
