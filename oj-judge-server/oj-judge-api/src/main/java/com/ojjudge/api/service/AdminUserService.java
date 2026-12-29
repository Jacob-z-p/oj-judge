package com.ojjudge.api.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ojjudge.api.dto.AdminUserItemResponse;
import com.ojjudge.api.entity.UserEntity;
import com.ojjudge.api.mapper.UserMapper;
import com.ojjudge.api.security.CurrentUser;
import com.ojjudge.common.api.PageResult;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 管理端用户分页与启用 / 禁用。
 *
 * @author jacobzp
 */
@Service
public class AdminUserService {

    private final UserMapper userMapper;

    public AdminUserService(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    public PageResult<AdminUserItemResponse> list(
            Integer page, Integer pageSize, String keyword, String status) {
        long resolvedPage = page == null || page < 1 ? 1 : page;
        long resolvedSize = pageSize == null || pageSize < 1 ? 20 : pageSize;
        if (resolvedSize > 50) {
            throw new BizException(ErrorCode.BAD_REQUEST, "pageSize 最大为 50");
        }
        if (status != null
                && !status.isBlank()
                && !AccountRules.STATUS_ACTIVE.equals(status)
                && !AccountRules.STATUS_BANNED.equals(status)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "status 只能是 active 或 banned");
        }

        LambdaQueryWrapper<UserEntity> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            wrapper.and(w ->
                    w.like(UserEntity::getUsername, trimmed)
                            .or()
                            .like(UserEntity::getNickname, trimmed));
        }
        if (status != null && !status.isBlank()) {
            wrapper.eq(UserEntity::getStatus, status);
        }
        wrapper.orderByDesc(UserEntity::getCreatedAt).orderByDesc(UserEntity::getId);

        Page<UserEntity> result =
                userMapper.selectPage(new Page<>(resolvedPage, resolvedSize), wrapper);
        List<AdminUserItemResponse> list =
                result.getRecords().stream().map(UserViews::toAdminItem).toList();
        return PageResult.of(list, result.getTotal(), resolvedPage, resolvedSize);
    }

    @Transactional
    public void updateStatus(Long id, String status) {
        if (!AccountRules.STATUS_ACTIVE.equals(status)
                && !AccountRules.STATUS_BANNED.equals(status)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "status 只能是 active 或 banned");
        }
        if (id != null
                && id.equals(CurrentUser.require().getId())
                && AccountRules.STATUS_BANNED.equals(status)) {
            throw new BizException(ErrorCode.BAD_REQUEST, "不能禁用自己");
        }
        UserEntity user = userMapper.selectById(id);
        if (user == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        user.setStatus(status);
        user.setUpdatedAt(LocalDateTime.now());
        userMapper.updateById(user);
    }
}
