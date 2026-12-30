package com.ojjudge.api.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.Jackson3TypeHandler;
import com.ojjudge.common.judge.JudgeInfo;
import java.time.LocalDateTime;

/**
 * 提交表实体。本表不做逻辑删除。{@code judge_info} 通过 {@link Jackson3TypeHandler} 映射，查询依赖 {@code
 * autoResultMap}。{@code lease_token} 不出现在任何接口中。
 *
 * @author jacobzp
 */
@TableName(value = "submission", autoResultMap = true)
public class SubmissionEntity {

    /** 主键，雪花 ID */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 题目 ID */
    private Long problemId;

    /** 用户 ID */
    private Long userId;

    /** 语言：cpp / java / python / go */
    private String language;

    /** 源代码，最大 64KB */
    private String code;

    /** 流程状态：PENDING / JUDGING / FINISHED / FAILED */
    private String status;

    /** 判题结论，未完成时为空 */
    private String verdict;

    /** 各用例最大耗时，毫秒 */
    private Integer timeUsedMs;

    /** 各用例最大内存，KB */
    private Integer memoryUsedKb;

    /** 首个失败用例序号 */
    private Integer failedCaseSeq;

    /** 错误摘要 */
    private String message;

    /** 判题详情，不含用例输入输出 */
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private JudgeInfo judgeInfo;

    /** 已重试次数 */
    private Integer retryCount;

    /** PENDING 状态下一次由 Worker 投递的时间 */
    private LocalDateTime dispatchAt;

    /** 本次领取时间 */
    private LocalDateTime claimedAt;

    /** 本次领取的租约令牌 */
    private String leaseToken;

    /** 提交时间 */
    private LocalDateTime createdAt;

    /** 判题完成时间 */
    private LocalDateTime judgedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getProblemId() {
        return problemId;
    }

    public void setProblemId(Long problemId) {
        this.problemId = problemId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getVerdict() {
        return verdict;
    }

    public void setVerdict(String verdict) {
        this.verdict = verdict;
    }

    public Integer getTimeUsedMs() {
        return timeUsedMs;
    }

    public void setTimeUsedMs(Integer timeUsedMs) {
        this.timeUsedMs = timeUsedMs;
    }

    public Integer getMemoryUsedKb() {
        return memoryUsedKb;
    }

    public void setMemoryUsedKb(Integer memoryUsedKb) {
        this.memoryUsedKb = memoryUsedKb;
    }

    public Integer getFailedCaseSeq() {
        return failedCaseSeq;
    }

    public void setFailedCaseSeq(Integer failedCaseSeq) {
        this.failedCaseSeq = failedCaseSeq;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public JudgeInfo getJudgeInfo() {
        return judgeInfo;
    }

    public void setJudgeInfo(JudgeInfo judgeInfo) {
        this.judgeInfo = judgeInfo;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    public LocalDateTime getDispatchAt() {
        return dispatchAt;
    }

    public void setDispatchAt(LocalDateTime dispatchAt) {
        this.dispatchAt = dispatchAt;
    }

    public LocalDateTime getClaimedAt() {
        return claimedAt;
    }

    public void setClaimedAt(LocalDateTime claimedAt) {
        this.claimedAt = claimedAt;
    }

    public String getLeaseToken() {
        return leaseToken;
    }

    public void setLeaseToken(String leaseToken) {
        this.leaseToken = leaseToken;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getJudgedAt() {
        return judgedAt;
    }

    public void setJudgedAt(LocalDateTime judgedAt) {
        this.judgedAt = judgedAt;
    }
}
