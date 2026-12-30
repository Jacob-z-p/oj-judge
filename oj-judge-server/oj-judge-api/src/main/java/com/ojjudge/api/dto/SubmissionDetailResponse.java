package com.ojjudge.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.ojjudge.common.judge.JudgeInfo;
import java.time.LocalDateTime;
import tools.jackson.databind.annotation.JsonSerialize;
import tools.jackson.databind.ser.std.ToStringSerializer;

/**
 * 提交详情。不可见字段保持 {@code null}，序列化时从 JSON 中省略。
 *
 * @author jacobzp
 */
public class SubmissionDetailResponse {

    @JsonSerialize(using = ToStringSerializer.class)
    private Long id;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long problemId;

    private String problemTitle;

    @JsonSerialize(using = ToStringSerializer.class)
    private Long userId;

    private String nickname;
    private String language;
    private String status;
    private String verdict;
    private Integer timeUsedMs;
    private Integer memoryUsedKb;
    private LocalDateTime createdAt;
    private LocalDateTime judgedAt;
    private String access;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String code;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String message;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private String compileMessage;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Integer failedCaseSeq;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private Integer retryCount;

    @JsonInclude(JsonInclude.Include.NON_NULL)
    private JudgeInfo judgeInfo;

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

    public String getProblemTitle() {
        return problemTitle;
    }

    public void setProblemTitle(String problemTitle) {
        this.problemTitle = problemTitle;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getLanguage() {
        return language;
    }

    public void setLanguage(String language) {
        this.language = language;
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

    public String getAccess() {
        return access;
    }

    public void setAccess(String access) {
        this.access = access;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getCompileMessage() {
        return compileMessage;
    }

    public void setCompileMessage(String compileMessage) {
        this.compileMessage = compileMessage;
    }

    public Integer getFailedCaseSeq() {
        return failedCaseSeq;
    }

    public void setFailedCaseSeq(Integer failedCaseSeq) {
        this.failedCaseSeq = failedCaseSeq;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

    public JudgeInfo getJudgeInfo() {
        return judgeInfo;
    }

    public void setJudgeInfo(JudgeInfo judgeInfo) {
        this.judgeInfo = judgeInfo;
    }
}
