package com.ojjudge.api.service;

import com.ojjudge.api.dto.AdminSubmissionListItem;
import com.ojjudge.api.dto.SubmissionDetailResponse;
import com.ojjudge.api.dto.SubmissionListItem;
import com.ojjudge.api.entity.SubmissionEntity;
import com.ojjudge.common.judge.JudgeInfo;

/**
 * 提交实体到列表与详情响应的映射，并按访问身份裁剪字段。
 *
 * @author jacobzp
 */
final class SubmissionMappings {

    private SubmissionMappings() {}

    static SubmissionListItem toListItem(SubmissionEntity entity, String problemTitle) {
        return new SubmissionListItem(
                entity.getId(),
                entity.getProblemId(),
                problemTitle,
                entity.getLanguage(),
                entity.getStatus(),
                entity.getVerdict(),
                entity.getTimeUsedMs(),
                entity.getMemoryUsedKb(),
                entity.getCreatedAt());
    }

    static AdminSubmissionListItem toAdminListItem(
            SubmissionEntity entity, String problemTitle, String username, String nickname) {
        return new AdminSubmissionListItem(
                entity.getId(),
                entity.getProblemId(),
                problemTitle,
                entity.getUserId(),
                username,
                nickname,
                entity.getLanguage(),
                entity.getStatus(),
                entity.getVerdict(),
                entity.getTimeUsedMs(),
                entity.getMemoryUsedKb(),
                entity.getFailedCaseSeq(),
                entity.getRetryCount(),
                entity.getCreatedAt(),
                entity.getJudgedAt());
    }

    static SubmissionDetailResponse toDetail(
            SubmissionEntity entity, String problemTitle, String nickname, String access) {
        SubmissionDetailResponse response = new SubmissionDetailResponse();
        // 一定要设置的信息
        response.setId(entity.getId());
        response.setProblemId(entity.getProblemId());
        response.setProblemTitle(problemTitle);
        response.setUserId(entity.getUserId());
        response.setNickname(nickname);
        response.setLanguage(entity.getLanguage());
        response.setStatus(entity.getStatus());
        response.setVerdict(entity.getVerdict());
        response.setTimeUsedMs(entity.getTimeUsedMs());
        response.setMemoryUsedKb(entity.getMemoryUsedKb());
        response.setCreatedAt(entity.getCreatedAt());
        response.setJudgedAt(entity.getJudgedAt());
        response.setAccess(access);

        boolean ownerOrAdmin =
                SubmissionRules.ACCESS_OWNER.equals(access)
                        || SubmissionRules.ACCESS_ADMIN.equals(access);
        // 如果是管理员或自己的提交
        if (ownerOrAdmin) {
            response.setCode(entity.getCode()); // code
            response.setMessage(entity.getMessage()); // 提交信息
            response.setCompileMessage(compileMessage(entity.getJudgeInfo())); // 编译信息
        }
        // 如果是管理员
        if (SubmissionRules.ACCESS_ADMIN.equals(access)) {
            response.setFailedCaseSeq(entity.getFailedCaseSeq()); // 首个失败的测试用例序号
            response.setRetryCount(entity.getRetryCount()); // 判题任务重试次数
            response.setJudgeInfo(entity.getJudgeInfo()); // 详细判题信息
        }
        return response;
    }

    private static String compileMessage(JudgeInfo judgeInfo) {
        return judgeInfo == null ? null : judgeInfo.compileMessage();
    }
}
