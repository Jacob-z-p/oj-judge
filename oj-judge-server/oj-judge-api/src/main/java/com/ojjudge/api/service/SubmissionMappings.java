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
        if (ownerOrAdmin) {
            response.setCode(entity.getCode());
            response.setMessage(entity.getMessage());
            response.setCompileMessage(compileMessage(entity.getJudgeInfo()));
        }
        if (SubmissionRules.ACCESS_ADMIN.equals(access)) {
            response.setFailedCaseSeq(entity.getFailedCaseSeq());
            response.setRetryCount(entity.getRetryCount());
            response.setJudgeInfo(entity.getJudgeInfo());
        }
        return response;
    }

    private static String compileMessage(JudgeInfo judgeInfo) {
        return judgeInfo == null ? null : judgeInfo.compileMessage();
    }
}
