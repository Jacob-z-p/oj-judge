package com.ojjudge.api.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.ojjudge.api.dto.AdminSubmissionListItem;
import com.ojjudge.api.dto.SubmissionCreateRequest;
import com.ojjudge.api.dto.SubmissionCreateResponse;
import com.ojjudge.api.dto.SubmissionDetailResponse;
import com.ojjudge.api.dto.SubmissionListItem;
import com.ojjudge.api.entity.ProblemEntity;
import com.ojjudge.api.entity.SubmissionEntity;
import com.ojjudge.api.mapper.ProblemMapper;
import com.ojjudge.api.mapper.SubmissionMapper;
import com.ojjudge.api.security.AuthUser;
import com.ojjudge.common.api.PageResult;
import com.ojjudge.common.enums.JudgeLanguage;
import com.ojjudge.common.enums.SubmissionStatus;
import com.ojjudge.common.error.BizException;
import com.ojjudge.common.error.ErrorCode;
import com.ojjudge.common.judge.JudgeLimits;
import com.ojjudge.common.web.TraceIdFilter;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 提交落库、入队、查询与可见性裁剪。API 不调用沙箱。日志不记录源代码。
 *
 * @author jacobzp
 */
@Service
public class SubmissionService {

    private static final Logger log = LoggerFactory.getLogger(SubmissionService.class);
    private static final String MDC_SUBMISSION_ID = "submissionId";

    private final SubmissionMapper submissionMapper;
    private final ProblemMapper problemMapper;
    private final JudgeQueueProducer judgeQueueProducer;
    private final JdbcTemplate jdbcTemplate;

    public SubmissionService(
            SubmissionMapper submissionMapper,
            ProblemMapper problemMapper,
            JudgeQueueProducer judgeQueueProducer,
            JdbcTemplate jdbcTemplate) {
        this.submissionMapper = submissionMapper;
        this.problemMapper = problemMapper;
        this.judgeQueueProducer = judgeQueueProducer;
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 校验后写入 {@code PENDING} 记录，事务提交后再入队。入队失败仍返回成功。
     *
     * @param user 当前登录用户
     * @param request 提交内容
     * @return 字符串化前的提交编号与 {@code PENDING}
     */
    @Transactional
    public SubmissionCreateResponse create(AuthUser user, SubmissionCreateRequest request) {
        if (request == null) {
            throw new BizException(ErrorCode.BAD_REQUEST);
        }
        long problemId = SubmissionRules.requirePositiveId(request.getProblemId(), "problemId");
        JudgeLanguage language = SubmissionRules.requireLanguage(request.getLanguage());
        String code = SubmissionRules.requireCode(request.getCode());

        ProblemEntity problem = problemMapper.selectById(problemId);
        if (problem == null || !SubmissionRules.PROBLEM_PUBLISHED.equals(problem.getStatus())) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        List<String> allowed = problem.getLanguages() == null ? List.of() : problem.getLanguages();
        if (!allowed.contains(language.getCode())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "该题目不支持此语言");
        }

        LocalDateTime now = LocalDateTime.now();
        SubmissionEntity entity = new SubmissionEntity();
        entity.setProblemId(problemId);
        entity.setUserId(user.getId());
        entity.setLanguage(language.getCode());
        entity.setCode(code);
        entity.setStatus(SubmissionStatus.PENDING.name());
        entity.setRetryCount(0);
        entity.setDispatchAt(now.plusSeconds(JudgeLimits.DISPATCH_DELAY_SECONDS));
        entity.setCreatedAt(now);
        submissionMapper.insert(entity);
        submissionMapper.scheduleDispatch(entity.getId(), JudgeLimits.DISPATCH_DELAY_SECONDS);

        Long submissionId = entity.getId();
        String traceId = MDC.get(TraceIdFilter.MDC_KEY);
        enqueueAfterCommit(submissionId, traceId);
        MDC.put(MDC_SUBMISSION_ID, String.valueOf(submissionId));
        try {
            log.info(
                    "Created submission id={} problemId={} language={}",
                    submissionId,
                    problemId,
                    language.getCode());
        } finally {
            MDC.remove(MDC_SUBMISSION_ID);
        }
        return new SubmissionCreateResponse(submissionId, SubmissionStatus.PENDING.name());
    }

    /** 当前用户自己的提交分页。管理员调用时也只返回本人记录。 */
    @Transactional(readOnly = true)
    public PageResult<SubmissionListItem> listMine(
            AuthUser user,
            Integer page,
            Integer pageSize,
            String problemId,
            String status,
            String language,
            String verdict) {
        int current = SubmissionRules.normalizePage(page);
        int size = SubmissionRules.normalizePageSize(pageSize);
        Long problemFilter = SubmissionRules.optionalPositiveId(problemId, "problemId");
        String statusFilter = SubmissionRules.optionalStatus(status);
        String languageFilter = SubmissionRules.optionalLanguage(language);
        String verdictFilter = SubmissionRules.optionalVerdict(verdict);

        LambdaQueryWrapper<SubmissionEntity> wrapper = listWrapper();
        wrapper.eq(SubmissionEntity::getUserId, user.getId());
        applyCommonFilters(wrapper, problemFilter, statusFilter, languageFilter, verdictFilter);
        wrapper.orderByDesc(SubmissionEntity::getCreatedAt).orderByDesc(SubmissionEntity::getId);

        Page<SubmissionEntity> result =
                submissionMapper.selectPage(new Page<>(current, size), wrapper);
        Map<Long, String> titles = loadProblemTitles(problemIds(result.getRecords()));
        List<SubmissionListItem> list = new ArrayList<>();
        for (SubmissionEntity entity : result.getRecords()) {
            list.add(SubmissionMappings.toListItem(entity, titles.get(entity.getProblemId())));
        }
        return PageResult.of(list, result.getTotal(), current, size);
    }

    /** 管理端全站提交分页。{@code username} 精确匹配。 */
    @Transactional(readOnly = true)
    public PageResult<AdminSubmissionListItem> listAdmin(
            Integer page,
            Integer pageSize,
            String problemId,
            String status,
            String language,
            String verdict,
            String userId,
            String username) {
        int current = SubmissionRules.normalizePage(page);
        int size = SubmissionRules.normalizePageSize(pageSize);
        Long problemFilter = SubmissionRules.optionalPositiveId(problemId, "problemId");
        String statusFilter = SubmissionRules.optionalStatus(status);
        String languageFilter = SubmissionRules.optionalLanguage(language);
        String verdictFilter = SubmissionRules.optionalVerdict(verdict);
        Long userFilter = SubmissionRules.optionalPositiveId(userId, "userId");
        String usernameFilter = SubmissionRules.optionalUsername(username);

        if (usernameFilter != null) {
            Long matchedUserId = findUserIdByUsername(usernameFilter);
            if (matchedUserId == null
                    || (userFilter != null && !userFilter.equals(matchedUserId))) {
                return PageResult.empty(current, size);
            }
            userFilter = matchedUserId;
        }

        LambdaQueryWrapper<SubmissionEntity> wrapper = listWrapper();
        wrapper.select(
                SubmissionEntity::getId,
                SubmissionEntity::getProblemId,
                SubmissionEntity::getUserId,
                SubmissionEntity::getLanguage,
                SubmissionEntity::getStatus,
                SubmissionEntity::getVerdict,
                SubmissionEntity::getTimeUsedMs,
                SubmissionEntity::getMemoryUsedKb,
                SubmissionEntity::getFailedCaseSeq,
                SubmissionEntity::getRetryCount,
                SubmissionEntity::getCreatedAt,
                SubmissionEntity::getJudgedAt);
        if (userFilter != null) {
            wrapper.eq(SubmissionEntity::getUserId, userFilter);
        }
        applyCommonFilters(wrapper, problemFilter, statusFilter, languageFilter, verdictFilter);
        wrapper.orderByDesc(SubmissionEntity::getCreatedAt).orderByDesc(SubmissionEntity::getId);

        Page<SubmissionEntity> result =
                submissionMapper.selectPage(new Page<>(current, size), wrapper);
        Map<Long, String> titles = loadProblemTitles(problemIds(result.getRecords()));
        Map<Long, UserBrief> users = loadUsers(userIds(result.getRecords()));
        List<AdminSubmissionListItem> list = new ArrayList<>();
        for (SubmissionEntity entity : result.getRecords()) {
            UserBrief brief = users.get(entity.getUserId());
            list.add(
                    SubmissionMappings.toAdminListItem(
                            entity,
                            titles.get(entity.getProblemId()),
                            brief == null ? null : brief.username(),
                            brief == null ? null : brief.nickname()));
        }
        return PageResult.of(list, result.getTotal(), current, size);
    }

    /** 提交详情。他人仅在题目仍公开时可见，且看不到代码与错误摘要。 */
    @Transactional(readOnly = true)
    public SubmissionDetailResponse getDetail(AuthUser user, long id) {
        SubmissionEntity entity = submissionMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }

        boolean admin = SubmissionRules.isAdmin(user.getRole());
        boolean owner = user.getId() != null && user.getId().equals(entity.getUserId());
        if (!admin && !owner && !isProblemPubliclyVisible(entity.getProblemId())) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }

        String access;
        if (admin) {
            access = SubmissionRules.ACCESS_ADMIN;
        } else if (owner) {
            access = SubmissionRules.ACCESS_OWNER;
        } else {
            access = SubmissionRules.ACCESS_PUBLIC;
        }

        String title = loadProblemTitles(List.of(entity.getProblemId())).get(entity.getProblemId());
        UserBrief brief = loadUsers(List.of(entity.getUserId())).get(entity.getUserId());
        MDC.put(MDC_SUBMISSION_ID, String.valueOf(id));
        try {
            return SubmissionMappings.toDetail(
                    entity, title, brief == null ? null : brief.nickname(), access);
        } finally {
            MDC.remove(MDC_SUBMISSION_ID);
        }
    }

    private void enqueueAfterCommit(Long submissionId, String traceId) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            judgeQueueProducer.enqueue(submissionId, traceId);
                        }
                    });
        } else {
            judgeQueueProducer.enqueue(submissionId, traceId);
        }
    }

    private static LambdaQueryWrapper<SubmissionEntity> listWrapper() {
        LambdaQueryWrapper<SubmissionEntity> wrapper = new LambdaQueryWrapper<>();
        wrapper.select(
                SubmissionEntity::getId,
                SubmissionEntity::getProblemId,
                SubmissionEntity::getUserId,
                SubmissionEntity::getLanguage,
                SubmissionEntity::getStatus,
                SubmissionEntity::getVerdict,
                SubmissionEntity::getTimeUsedMs,
                SubmissionEntity::getMemoryUsedKb,
                SubmissionEntity::getCreatedAt);
        return wrapper;
    }

    private static void applyCommonFilters(
            LambdaQueryWrapper<SubmissionEntity> wrapper,
            Long problemId,
            String status,
            String language,
            String verdict) {
        if (problemId != null) {
            wrapper.eq(SubmissionEntity::getProblemId, problemId);
        }
        if (status != null) {
            wrapper.eq(SubmissionEntity::getStatus, status);
        }
        if (language != null) {
            wrapper.eq(SubmissionEntity::getLanguage, language);
        }
        if (verdict != null) {
            wrapper.eq(SubmissionEntity::getVerdict, verdict);
        }
    }

    private boolean isProblemPubliclyVisible(Long problemId) {
        ProblemEntity problem = problemMapper.selectById(problemId);
        return problem != null && SubmissionRules.PROBLEM_PUBLISHED.equals(problem.getStatus());
    }

    private Map<Long, String> loadProblemTitles(Collection<Long> ids) {
        Map<Long, String> titles = new HashMap<>();
        List<Long> unique = uniqueIds(ids);
        if (unique.isEmpty()) {
            return titles;
        }
        String sql =
                "SELECT id, title FROM problem WHERE id IN (" + placeholders(unique.size()) + ")";
        jdbcTemplate.query(
                sql,
                rs -> {
                    titles.put(rs.getLong("id"), rs.getString("title"));
                },
                unique.toArray());
        return titles;
    }

    private Map<Long, UserBrief> loadUsers(Collection<Long> ids) {
        Map<Long, UserBrief> users = new HashMap<>();
        List<Long> unique = uniqueIds(ids);
        if (unique.isEmpty()) {
            return users;
        }
        String sql =
                "SELECT id, username, nickname FROM `user` WHERE id IN ("
                        + placeholders(unique.size())
                        + ")";
        jdbcTemplate.query(
                sql,
                rs -> {
                    users.put(
                            rs.getLong("id"),
                            new UserBrief(rs.getString("username"), rs.getString("nickname")));
                },
                unique.toArray());
        return users;
    }

    private Long findUserIdByUsername(String username) {
        List<Long> ids =
                jdbcTemplate.query(
                        "SELECT id FROM `user` WHERE username = ? LIMIT 1",
                        (rs, rowNum) -> rs.getLong("id"),
                        username);
        return ids.isEmpty() ? null : ids.get(0);
    }

    private static List<Long> problemIds(List<SubmissionEntity> records) {
        List<Long> ids = new ArrayList<>();
        for (SubmissionEntity entity : records) {
            ids.add(entity.getProblemId());
        }
        return ids;
    }

    private static List<Long> userIds(List<SubmissionEntity> records) {
        List<Long> ids = new ArrayList<>();
        for (SubmissionEntity entity : records) {
            ids.add(entity.getUserId());
        }
        return ids;
    }

    private static List<Long> uniqueIds(Collection<Long> ids) {
        Set<Long> unique = new HashSet<>();
        List<Long> result = new ArrayList<>();
        if (ids == null) {
            return result;
        }
        for (Long id : ids) {
            if (id != null && unique.add(id)) {
                result.add(id);
            }
        }
        return result;
    }

    private static String placeholders(int count) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append('?');
        }
        return builder.toString();
    }

    private record UserBrief(String username, String nickname) {}
}
