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
import com.ojjudge.api.entity.UserEntity;
import com.ojjudge.api.mapper.ProblemMapper;
import com.ojjudge.api.mapper.SubmissionMapper;
import com.ojjudge.api.mapper.UserMapper;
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
    private final UserMapper userMapper;
    private final JudgeQueueProducer judgeQueueProducer;

    public SubmissionService(
            SubmissionMapper submissionMapper,
            ProblemMapper problemMapper,
            UserMapper userMapper,
            JudgeQueueProducer judgeQueueProducer) {
        this.submissionMapper = submissionMapper;
        this.problemMapper = problemMapper;
        this.userMapper = userMapper;
        this.judgeQueueProducer = judgeQueueProducer;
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
        // 校验request是否为空以及其中的各字段
        if (request == null) {
            throw new BizException(ErrorCode.BAD_REQUEST);
        }
        long problemId = SubmissionRules.requirePositiveId(request.getProblemId(), "problemId");
        JudgeLanguage language = SubmissionRules.requireLanguage(request.getLanguage());
        String code = SubmissionRules.requireCode(request.getCode());

        // 根据问题ID查询problem表中的真实问题信息
        ProblemEntity problem = problemMapper.selectById(problemId);
        if (problem == null || !SubmissionRules.PROBLEM_PUBLISHED.equals(problem.getStatus())) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }
        // 判断该问题是否支持language.getCode()这种语言
        List<String> allowed = problem.getLanguages() == null ? List.of() : problem.getLanguages();
        if (!allowed.contains(language.getCode())) {
            throw new BizException(ErrorCode.BAD_REQUEST, "该题目不支持此语言");
        }

        // 向submission表插入一条记录
        LocalDateTime now = LocalDateTime.now();
        SubmissionEntity entity = new SubmissionEntity();
        entity.setProblemId(problemId);
        entity.setUserId(user.getId());
        entity.setLanguage(language.getCode());
        entity.setCode(code);
        entity.setStatus(SubmissionStatus.PENDING.name()); // 凡是通过校验并写入数据库的提交，初始状态都设为"PENDING"
        entity.setRetryCount(0);
        entity.setDispatchAt(now.plusSeconds(JudgeLimits.DISPATCH_DELAY_SECONDS)); // 记录补偿投递的时间点
        entity.setCreatedAt(now);
        submissionMapper.insert(entity); // 向submission表插入该记录
        submissionMapper.scheduleDispatch(entity.getId(), JudgeLimits.DISPATCH_DELAY_SECONDS);// 再次更新dispatchAt字段,保证补偿时间不会算错(统一用mysql的时间)

        Long submissionId = entity.getId(); // 在插入时,mp会把生成的主键ID回填到entity中
        String traceId = MDC.get(TraceIdFilter.MDC_KEY); // 拿到本次请求的追踪编号
        enqueueAfterCommit(submissionId, traceId); // 给当前事务添加一个回调,当事务提交后,自动将判题任务入队
        MDC.put(MDC_SUBMISSION_ID, String.valueOf(submissionId)); // 把当前提交的ID放进日志上下文,让接下来打印的日志在固定位置自动带上这个ID
        try {
            log.info(
                    "Created submission id={} problemId={} language={}",
                    submissionId,
                    problemId,
                    language.getCode());
        } finally {
            // 清理mdc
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
        // 校验各字段
        int current = SubmissionRules.normalizePage(page);
        int size = SubmissionRules.normalizePageSize(pageSize);
        Long problemFilter = SubmissionRules.optionalPositiveId(problemId, "problemId");
        String statusFilter = SubmissionRules.optionalStatus(status);
        String languageFilter = SubmissionRules.optionalLanguage(language);
        String verdictFilter = SubmissionRules.optionalVerdict(verdict);

        // 构造mp的条件构造器
        LambdaQueryWrapper<SubmissionEntity> wrapper = listWrapper();
        wrapper.eq(SubmissionEntity::getUserId, user.getId());
        applyCommonFilters(wrapper, problemFilter, statusFilter, languageFilter, verdictFilter);
        wrapper.orderByDesc(SubmissionEntity::getCreatedAt).orderByDesc(SubmissionEntity::getId);

        // 分页查询+包装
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
        // 校验相关字段
        int current = SubmissionRules.normalizePage(page);
        int size = SubmissionRules.normalizePageSize(pageSize);
        Long problemFilter = SubmissionRules.optionalPositiveId(problemId, "problemId");
        String statusFilter = SubmissionRules.optionalStatus(status);
        String languageFilter = SubmissionRules.optionalLanguage(language);
        String verdictFilter = SubmissionRules.optionalVerdict(verdict);
        Long userFilter = SubmissionRules.optionalPositiveId(userId, "userId");
        String usernameFilter = SubmissionRules.optionalUsername(username);

        // 根据用户名查询用户ID
        if (usernameFilter != null) {
            // 根据用户名查询user表的真实用户ID
            Long matchedUserId = findUserIdByUsername(usernameFilter);
            // 如果未查询到或者查询到的与前端传入的userId不一致则返回空页
            if (matchedUserId == null
                    || (userFilter != null && !userFilter.equals(matchedUserId))) {
                return PageResult.empty(current, size);
            }
            // 返回用户ID
            userFilter = matchedUserId;
        }

        // 构造mp的条件构造器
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
        wrapper.orderByDesc(SubmissionEntity::getCreatedAt).orderByDesc(SubmissionEntity::getId); // 排序:创建时间+ID

        // 分页查询和包装
        Page<SubmissionEntity> result =
                submissionMapper.selectPage(new Page<>(current, size), wrapper);
        Map<Long, String> titles = loadProblemTitles(problemIds(result.getRecords())); // 根据问题ids获取对应问题的标题
        Map<Long, UserBrief> users = loadUsers(userIds(result.getRecords())); // 根据用户ids获取对应用户的简单信息(用户名+昵称)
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
        // 根据id获取提交的信息
        SubmissionEntity entity = submissionMapper.selectById(id);
        if (entity == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }

        // 校验提交者
        boolean admin = SubmissionRules.isAdmin(user.getRole());
        boolean owner = user.getId() != null && user.getId().equals(entity.getUserId());
        if (!admin && !owner && !isProblemPubliclyVisible(entity.getProblemId())) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }

        // 获取提交者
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

    /**
     * 给当前线程添加一个回调事件:当事务提交后，把判题任务放入redis队列中
     * <p>所用技术：Spring 的事务同步回调机制</p>
     * @param submissionId 提交ID
     * @param traceId 请求的追踪编号
     */
    private void enqueueAfterCommit(Long submissionId, String traceId) {
        // 如果当前线程在spring管理的事务中
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            // 向当前事务注册一个回调对象
            TransactionSynchronizationManager.registerSynchronization(
                    new TransactionSynchronization() {
                        // 事务提交后，由spring自动调用，在里面执行入队
                        @Override
                        public void afterCommit() {
                            // 将判题任务放入redis队列中
                            judgeQueueProducer.enqueue(submissionId, traceId);
                        }
                    });
        } else { // 没有事务时直接入队,这主要是用于测试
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

    /**
     * 查询问题ids对应的标题
     * @param ids 问题ids集
     * @return Map<id, 标题>
     */
    private Map<Long, String> loadProblemTitles(Collection<Long> ids) {
        Map<Long, String> titles = new HashMap<>();
        List<Long> unique = uniqueIds(ids); // 对ids去重
        if (unique.isEmpty()) {
            return titles;
        }
        for (ProblemEntity problem : problemMapper.selectTitlesIncludingDeleted(unique)) {
            titles.put(problem.getId(), problem.getTitle());
        }
        return titles;
    }

    private Map<Long, UserBrief> loadUsers(Collection<Long> ids) {
        Map<Long, UserBrief> users = new HashMap<>();
        List<Long> unique = uniqueIds(ids); // 对ids去重
        if (unique.isEmpty()) {
            return users;
        }
        for (UserEntity user : userMapper.selectBriefsIncludingDeleted(unique)) {
            users.put(user.getId(), new UserBrief(user.getUsername(), user.getNickname()));
        }
        return users;
    }

    private Long findUserIdByUsername(String username) {
        return userMapper.selectIdByUsernameIncludingDeleted(username);
    }

    private static List<Long> problemIds(List<SubmissionEntity> records) {
        List<Long> ids = new ArrayList<>();
        for (SubmissionEntity entity : records) {
            ids.add(entity.getProblemId());
        }
        return ids;
    }

    /**
     * 获取SubmissionEntity中的userId
     * @param records List<SubmissionEntity>
     * @return List<id>
     */
    private static List<Long> userIds(List<SubmissionEntity> records) {
        List<Long> ids = new ArrayList<>();
        for (SubmissionEntity entity : records) {
            ids.add(entity.getUserId());
        }
        return ids;
    }

    /**
     * 将ids去重
     * <p>时间复杂度:O(N)</p>
     * @param ids ids
     * @return 去重后的ids
     */
    private static List<Long> uniqueIds(Collection<Long> ids) {
        Set<Long> unique = new HashSet<>(); // 为什么不用LinkedHashMap?因为ids不要求顺序,降低空间成本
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

    private record UserBrief(String username, String nickname) {}
}
