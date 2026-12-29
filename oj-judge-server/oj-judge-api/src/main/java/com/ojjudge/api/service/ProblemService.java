package com.ojjudge.api.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ojjudge.api.dto.ProblemPublicDetailResponse;
import com.ojjudge.api.dto.ProblemPublicListItem;
import com.ojjudge.api.entity.ProblemEntity;
import com.ojjudge.api.mapper.ProblemMapper;
import com.ojjudge.common.api.PageResult;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 公开题目查询。列表只返回已发布题目；详情对未发布题统一表现为不存在。样例只读 {@code problem.samples}。
 *
 * @author jacobzp
 */
@Service
public class ProblemService {

    static final String STATUS_PUBLISHED = "published";

    private final ProblemMapper problemMapper;

    public ProblemService(ProblemMapper problemMapper) {
        this.problemMapper = problemMapper;
    }

    @Transactional(readOnly = true)
    public PageResult<ProblemPublicListItem> listPublic(
            Integer page, Integer pageSize, String keyword, String tag, String difficulty) {
        int current = ProblemRules.normalizePage(page);
        int size = ProblemRules.normalizePageSize(pageSize);
        String difficultyFilter = ProblemRules.optionalDifficulty(difficulty);
        String keywordFilter = ProblemRules.trimToNull(keyword);
        String tagFilter = ProblemRules.trimToNull(tag);

        LambdaQueryWrapper<ProblemEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ProblemEntity::getStatus, STATUS_PUBLISHED);
        if (keywordFilter != null) {
            wrapper.like(ProblemEntity::getTitle, keywordFilter);
        }
        if (difficultyFilter != null) {
            wrapper.eq(ProblemEntity::getDifficulty, difficultyFilter);
        }
        if (tagFilter != null) {
            wrapper.apply("JSON_CONTAINS(tags, JSON_QUOTE({0}))", tagFilter);
        }
        wrapper.orderByDesc(ProblemEntity::getUpdatedAt).orderByDesc(ProblemEntity::getId);

        Page<ProblemEntity> result = problemMapper.selectPage(new Page<>(current, size), wrapper);
        List<ProblemPublicListItem> list = new ArrayList<>();
        for (ProblemEntity entity : result.getRecords()) {
            list.add(ProblemMappings.toPublicListItem(entity));
        }
        return PageResult.of(list, result.getTotal(), current, size);
    }

    @Transactional(readOnly = true)
    public ProblemPublicDetailResponse getPublicDetail(long id) {
        ProblemEntity entity = problemMapper.selectById(id);
        if (entity == null || !STATUS_PUBLISHED.equals(entity.getStatus())) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        return ProblemMappings.toPublicDetail(entity);
    }
}
