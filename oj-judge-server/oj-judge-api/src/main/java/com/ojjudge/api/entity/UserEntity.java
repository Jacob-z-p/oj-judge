package com.ojjudge.api.entity;

import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import java.time.LocalDateTime;

/**
 * 用户表实体。{@code user} 是 MySQL 保留字，表名必须带反引号。
 *
 * @author jacobzp
 */
@TableName("`user`")
public class UserEntity {

    /** 主键，雪花ID */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /** 用户名(唯一) */
    private String username;

    /** 密码哈希 - Bcrypt */
    private String passwordHash;

    /** 昵称 */
    private String nickname;

    /** 用户简介 */
    private String bio;

    /** 角色：user / admin */
    private String role;

    /** 状态：active / banned */
    private String status;

    /** 通过题数。仅允许 Worker 原子累加，实体更新不写回该列。 */
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private Integer solvedCount;

    /** 提交题数。仅允许 Worker 原子累加，实体更新不写回该列。 */
    @TableField(updateStrategy = FieldStrategy.NEVER)
    private Integer submitCount;

    /** 创建时间 */
    private LocalDateTime createdAt;

    /** 更新时间 */
    private LocalDateTime updatedAt;

    /** 逻辑删除：0 未删除，1 已删除 */
    private Integer deleted;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getBio() {
        return bio;
    }

    public void setBio(String bio) {
        this.bio = bio;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Integer getSolvedCount() {
        return solvedCount;
    }

    public void setSolvedCount(Integer solvedCount) {
        this.solvedCount = solvedCount;
    }

    public Integer getSubmitCount() {
        return submitCount;
    }

    public void setSubmitCount(Integer submitCount) {
        this.submitCount = submitCount;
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
