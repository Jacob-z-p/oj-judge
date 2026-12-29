package com.ojjudge.api.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.extension.handlers.Jackson3TypeHandler;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 题目表实体。JSON 字段通过 {@link Jackson3TypeHandler} 映射，查询依赖 {@code autoResultMap}。
 *
 * @author jacobzp
 */
@TableName(value = "problem", autoResultMap = true)
public class ProblemEntity {

    /**
     * 主键，雪花ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 标题
     */
    private String title;
    /**
     * 可选标识
     */
    private String slug;
    /**
     * 难度：easy / medium / hard
     */
    private String difficulty;

    /**
     * 标签数组
     */
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private List<String> tags;

    /**
     * markdown 题面
     */
    private String statementMd;
    /**
     * 输入说明
     */
    private String inputDesc;
    /**
     * 输出说明
     */
    private String outputDesc;

    /**
     * 对用户可见样例
     */
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private List<SampleItem> samples;

    /**
     * 参考说明，仅管理员可见
     */
    private String answerMd;
    /**
     * 时间限制，毫秒
     */
    private Integer timeLimitMs;
    /**
     * 内存限制，KB
     */
    private Integer memoryLimitKb;

    /**
     * 支持语言：cpp / java / python / go
     */
    @TableField(typeHandler = Jackson3TypeHandler.class)
    private List<String> languages;

    /**
     * 状态：draft / published / archived
     */
    private String status;
    /**
     * 提交数
     */
    private Integer submitCount;
    /**
     * 通过提交数
     */
    private Integer acceptCount;
    /**
     * 创建人用户ID
     */
    private Long createdBy;
    /**
     * 创建时间
     */
    private LocalDateTime createdAt;
    /**
     * 更新时间
     */
    private LocalDateTime updatedAt;
    /**
     * 逻辑删除：0 未删除，1 已删除
     */
    private Integer deleted;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getDifficulty() {
        return difficulty;
    }

    public void setDifficulty(String difficulty) {
        this.difficulty = difficulty;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public String getStatementMd() {
        return statementMd;
    }

    public void setStatementMd(String statementMd) {
        this.statementMd = statementMd;
    }

    public String getInputDesc() {
        return inputDesc;
    }

    public void setInputDesc(String inputDesc) {
        this.inputDesc = inputDesc;
    }

    public String getOutputDesc() {
        return outputDesc;
    }

    public void setOutputDesc(String outputDesc) {
        this.outputDesc = outputDesc;
    }

    public List<SampleItem> getSamples() {
        return samples;
    }

    public void setSamples(List<SampleItem> samples) {
        this.samples = samples;
    }

    public String getAnswerMd() {
        return answerMd;
    }

    public void setAnswerMd(String answerMd) {
        this.answerMd = answerMd;
    }

    public Integer getTimeLimitMs() {
        return timeLimitMs;
    }

    public void setTimeLimitMs(Integer timeLimitMs) {
        this.timeLimitMs = timeLimitMs;
    }

    public Integer getMemoryLimitKb() {
        return memoryLimitKb;
    }

    public void setMemoryLimitKb(Integer memoryLimitKb) {
        this.memoryLimitKb = memoryLimitKb;
    }

    public List<String> getLanguages() {
        return languages;
    }

    public void setLanguages(List<String> languages) {
        this.languages = languages;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getSubmitCount() {
        return submitCount;
    }

    public void setSubmitCount(Integer submitCount) {
        this.submitCount = submitCount;
    }

    public Integer getAcceptCount() {
        return acceptCount;
    }

    public void setAcceptCount(Integer acceptCount) {
        this.acceptCount = acceptCount;
    }

    public Long getCreatedBy() {
        return createdBy;
    }

    public void setCreatedBy(Long createdBy) {
        this.createdBy = createdBy;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public Integer getDeleted() {
        return deleted;
    }

    public void setDeleted(Integer deleted) {
        this.deleted = deleted;
    }
}
