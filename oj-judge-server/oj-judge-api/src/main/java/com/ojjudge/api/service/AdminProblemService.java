package com.ojjudge.api.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ojjudge.api.dto.AdminProblemDetailResponse;
import com.ojjudge.api.dto.AdminProblemListItem;
import com.ojjudge.api.dto.ProblemCaseSaveItem;
import com.ojjudge.api.dto.ProblemCasesSaveRequest;
import com.ojjudge.api.dto.ProblemIdResponse;
import com.ojjudge.api.dto.ProblemUpsertRequest;
import com.ojjudge.api.entity.ProblemCaseEntity;
import com.ojjudge.api.entity.ProblemEntity;
import com.ojjudge.api.mapper.ProblemCaseMapper;
import com.ojjudge.api.mapper.ProblemMapper;
import com.ojjudge.common.api.PageResult;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import com.ojjudge.common.judge.JudgeLimits;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 管理端题目全生命周期。覆盖保存用例时物理删除旧用例并重写 {@code problem.samples}。日志不打印隐藏用例内容。
 *
 * @author jacobzp
 */
@Service
public class AdminProblemService {

    private static final Logger log = LoggerFactory.getLogger(AdminProblemService.class);

    static final String STATUS_DRAFT = "draft";
    static final String STATUS_PUBLISHED = "published";
    static final String STATUS_ARCHIVED = "archived";

    private final ProblemMapper problemMapper;
    private final ProblemCaseMapper problemCaseMapper;

    public AdminProblemService(ProblemMapper problemMapper, ProblemCaseMapper problemCaseMapper) {
        this.problemMapper = problemMapper;
        this.problemCaseMapper = problemCaseMapper;
    }

    /**
     * 查询管理端题目列表
     *
     * @param page page
     * @param pageSize pageSize
     * @param keyword 关键词
     * @param difficulty 难度
     * @param status 状态
     * @return PageResult<AdminProblemListItem>
     */
    @Transactional(readOnly = true)
    public PageResult<AdminProblemListItem> listAdmin(
            Integer page, Integer pageSize, String keyword, String difficulty, String status) {
        int current = ProblemRules.normalizePage(page); // 校验page
        int size = ProblemRules.normalizePageSize(pageSize); // 校验pageSize
        String difficultyFilter = ProblemRules.optionalDifficulty(difficulty); // 校验difficulty
        String statusFilter = ProblemRules.optionalStatus(status); // 校验status
        String keywordFilter = ProblemRules.trimToNull(keyword); // 校验keyword

        LambdaQueryWrapper<ProblemEntity> wrapper = new LambdaQueryWrapper<>();
        if (keywordFilter != null) {
            wrapper.like(ProblemEntity::getTitle, keywordFilter); // like keyword
        }
        if (difficultyFilter != null) {
            System.out.println("进入difficultyFilter");
            wrapper.eq(ProblemEntity::getDifficulty, difficultyFilter); // = difficultyFilter
        }
        if (statusFilter != null) {
            wrapper.eq(ProblemEntity::getStatus, statusFilter); // = statusFilter
        }
        wrapper.orderByDesc(ProblemEntity::getUpdatedAt)
                .orderByDesc(ProblemEntity::getId); // 更新时间+ID

        // 查询problem表并包装到ProblemEntity中
        Page<ProblemEntity> result = problemMapper.selectPage(new Page<>(current, size), wrapper);
        // 将ProblemEntity包装成AdminProblemListItem
        List<AdminProblemListItem> list = new ArrayList<>();
        for (ProblemEntity entity : result.getRecords()) {
            list.add(ProblemMappings.toAdminListItem(entity));
        }
        return PageResult.of(list, result.getTotal(), current, size);
    }

    /**
     * 根据ID获取题目详细信息
     *
     * @param id 题目ID
     * @return AdminProblemDetailResponse
     */
    @Transactional(readOnly = true)
    public AdminProblemDetailResponse getAdminDetail(long id) {
        ProblemEntity entity = requireProblem(id);
        return ProblemMappings.toAdminDetail(entity, listCases(id));
    }

    @Transactional
    public ProblemIdResponse create(ProblemUpsertRequest request, long createdBy) {
        LocalDateTime now = LocalDateTime.now();
        ProblemEntity entity = new ProblemEntity();
        applyUpsert(entity, request, true);
        entity.setSamples(List.of());
        entity.setStatus(STATUS_DRAFT);
        entity.setSubmitCount(0);
        entity.setAcceptCount(0);
        entity.setCreatedBy(createdBy);
        entity.setCreatedAt(now);
        entity.setUpdatedAt(now);
        entity.setDeleted(0);
        problemMapper.insert(entity);
        log.info("Created problem id={}", entity.getId());
        return new ProblemIdResponse(entity.getId());
    }

    @Transactional
    public void update(long id, ProblemUpsertRequest request) {
        ProblemEntity entity = requireProblem(id);
        applyUpsert(entity, request, false);
        entity.setUpdatedAt(LocalDateTime.now());
        problemMapper.updateById(entity);
        log.info("Updated problem id={}", id);
    }

    @Transactional
    public void saveCases(long id, ProblemCasesSaveRequest request) {
        ProblemEntity entity = requireProblem(id);
        List<ProblemCaseSaveItem> items = normalizeCases(request.getCases());
        problemCaseMapper.delete(
                Wrappers.<ProblemCaseEntity>lambdaQuery().eq(ProblemCaseEntity::getProblemId, id));

        LocalDateTime now = LocalDateTime.now();
        List<ProblemCaseEntity> inserted = new ArrayList<>();
        for (ProblemCaseSaveItem item : items) {
            ProblemCaseEntity caseEntity = new ProblemCaseEntity();
            caseEntity.setProblemId(id);
            caseEntity.setSeq(item.getSeq());
            caseEntity.setInputData(item.getInputData());
            caseEntity.setOutputData(item.getOutputData());
            caseEntity.setSample(Boolean.TRUE.equals(item.getSample()) ? 1 : 0);
            caseEntity.setScore(item.getScore() == null ? 0 : item.getScore());
            caseEntity.setCreatedAt(now);
            problemCaseMapper.insert(caseEntity);
            inserted.add(caseEntity);
        }

        entity.setSamples(ProblemMappings.toSampleItems(inserted));
        entity.setUpdatedAt(now);
        problemMapper.updateById(entity);
        log.info("Saved {} cases for problem id={}", inserted.size(), id);
    }

    @Transactional
    public void publish(long id) {
        ProblemEntity entity = requireProblem(id);
        if (STATUS_PUBLISHED.equals(entity.getStatus())) {
            return;
        }
        if (!STATUS_DRAFT.equals(entity.getStatus())
                && !STATUS_ARCHIVED.equals(entity.getStatus())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "当前状态不能发布");
        }
        long caseCount =
                problemCaseMapper.selectCount(
                        Wrappers.<ProblemCaseEntity>lambdaQuery()
                                .eq(ProblemCaseEntity::getProblemId, id));
        if (caseCount < 1) {
            throw new BizException(ErrorCode.BAD_REQUEST, "发布前至少需要 1 组用例");
        }
        entity.setStatus(STATUS_PUBLISHED);
        entity.setUpdatedAt(LocalDateTime.now());
        problemMapper.updateById(entity);
        log.info("Published problem id={}", id);
    }

    @Transactional
    public void archive(long id) {
        ProblemEntity entity = requireProblem(id);
        if (!STATUS_PUBLISHED.equals(entity.getStatus())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "仅已发布题目可以下架");
        }
        entity.setStatus(STATUS_ARCHIVED);
        entity.setUpdatedAt(LocalDateTime.now());
        problemMapper.updateById(entity);
        log.info("Archived problem id={}", id);
    }

    @Transactional
    public void delete(long id) {
        requireProblem(id);
        problemMapper.deleteById(id);
        log.info("Deleted problem id={}", id);
    }

    /**
     * 根据ID查询problem表
     *
     * @param id 题目ID
     * @return ProblemEntity
     */
    private ProblemEntity requireProblem(long id) {
        ProblemEntity entity = problemMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        return entity;
    }

    private List<ProblemCaseEntity> listCases(long problemId) {
        return problemCaseMapper.selectList(
                Wrappers.<ProblemCaseEntity>lambdaQuery()
                        .eq(ProblemCaseEntity::getProblemId, problemId)
                        .orderByAsc(ProblemCaseEntity::getSeq));
    }

    private void applyUpsert(ProblemEntity entity, ProblemUpsertRequest request, boolean creating) {
        String title = ProblemRules.trimToNull(request.getTitle());
        if (title == null || title.length() > 128) {
            throw new BizException(ErrorCode.BAD_REQUEST, "title 长度必须在 1 到 128 之间");
        }
        String statementMd = request.getStatementMd() == null ? null : request.getStatementMd();
        if (statementMd == null || statementMd.isBlank()) {
            throw new BizException(ErrorCode.BAD_REQUEST, "statementMd 不能为空");
        }

        entity.setTitle(title);
        entity.setSlug(ProblemRules.normalizeSlug(request.getSlug()));
        entity.setDifficulty(ProblemRules.requireDifficulty(request.getDifficulty()));
        entity.setStatementMd(statementMd);
        entity.setAnswerMd(request.getAnswerMd());

        if (creating || request.getTags() != null) {
            entity.setTags(ProblemRules.normalizeTags(request.getTags()));
        }
        if (creating || request.getInputDesc() != null) {
            entity.setInputDesc(ProblemRules.emptyIfNull(request.getInputDesc()));
        }
        if (creating || request.getOutputDesc() != null) {
            entity.setOutputDesc(ProblemRules.emptyIfNull(request.getOutputDesc()));
        }
        if (creating || request.getTimeLimitMs() != null) {
            entity.setTimeLimitMs(
                    request.getTimeLimitMs() == null
                            ? ProblemRules.DEFAULT_TIME_LIMIT_MS
                            : request.getTimeLimitMs());
        }
        if (creating || request.getMemoryLimitKb() != null) {
            entity.setMemoryLimitKb(
                    request.getMemoryLimitKb() == null
                            ? ProblemRules.DEFAULT_MEMORY_LIMIT_KB
                            : request.getMemoryLimitKb());
        }
        if (creating || request.getLanguages() != null) {
            entity.setLanguages(ProblemRules.normalizeLanguages(request.getLanguages(), creating));
        }
    }

    private List<ProblemCaseSaveItem> normalizeCases(List<ProblemCaseSaveItem> cases) {
        if (cases == null || cases.isEmpty() || cases.size() > 50) {
            throw new BizException(ErrorCode.BAD_REQUEST, "cases 数量必须在 1 到 50 之间");
        }
        List<ProblemCaseSaveItem> sorted = new ArrayList<>(cases);
        sorted.sort(
                Comparator.comparing(
                        ProblemCaseSaveItem::getSeq, Comparator.nullsLast(Integer::compareTo)));
        Set<Integer> seen = new HashSet<>();
        for (int i = 0; i < sorted.size(); i++) {
            ProblemCaseSaveItem item = sorted.get(i);
            if (item.getSeq() == null || item.getSeq() != i + 1) {
                throw new BizException(ErrorCode.BAD_REQUEST, "seq 必须从 1 开始连续且不重复");
            }
            if (!seen.add(item.getSeq())) {
                throw new BizException(ErrorCode.BAD_REQUEST, "seq 必须从 1 开始连续且不重复");
            }
            if (item.getInputData() == null || item.getOutputData() == null) {
                throw new BizException(ErrorCode.BAD_REQUEST, "用例输入输出不能为空");
            }
        }
        requireCaseSizeLimits(sorted);
        return sorted;
    }

    private static void requireCaseSizeLimits(List<ProblemCaseSaveItem> cases) {
        long total = 0;
        for (ProblemCaseSaveItem item : cases) {
            int inputBytes = utf8Bytes(item.getInputData());
            int outputBytes = utf8Bytes(item.getOutputData());
            if (inputBytes > JudgeLimits.CASE_IO_MAX_BYTES
                    || outputBytes > JudgeLimits.CASE_IO_MAX_BYTES) {
                throw new BizException(ErrorCode.BAD_REQUEST, "单条用例输入或输出不能超过 8MB");
            }
            total += (long) inputBytes + outputBytes;
            if (total > JudgeLimits.CASES_TOTAL_MAX_BYTES) {
                throw new BizException(ErrorCode.BAD_REQUEST, "全部用例输入输出合计不能超过 32MB");
            }
        }
    }

    private static int utf8Bytes(String value) {
        return value.getBytes(StandardCharsets.UTF_8).length;
    }
}
