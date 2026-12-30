package com.ojjudge.api.service;

import com.ojjudge.api.dto.AdminProblemCaseResponse;
import com.ojjudge.api.dto.AdminProblemDetailResponse;
import com.ojjudge.api.dto.AdminProblemListItem;
import com.ojjudge.api.dto.ProblemPublicDetailResponse;
import com.ojjudge.api.dto.ProblemPublicListItem;
import com.ojjudge.api.dto.ProblemSampleResponse;
import com.ojjudge.api.entity.ProblemCaseEntity;
import com.ojjudge.api.entity.ProblemEntity;
import com.ojjudge.api.entity.SampleItem;
import java.util.ArrayList;
import java.util.List;

/**
 * 题目实体到公开 / 管理端响应的映射。公开详情只读取 {@code problem.samples}。
 *
 * @author jacobzp
 */
final class ProblemMappings {

    private ProblemMappings() {}

    static ProblemPublicListItem toPublicListItem(ProblemEntity entity) {
        return new ProblemPublicListItem(
                entity.getId(),
                entity.getTitle(),
                entity.getDifficulty(),
                ProblemRules.copyOrEmpty(entity.getTags()),
                ProblemRules.acceptRate(entity.getAcceptCount(), entity.getSubmitCount()),
                zeroIfNull(entity.getSubmitCount()),
                zeroIfNull(entity.getAcceptCount()));
    }

    static ProblemPublicDetailResponse toPublicDetail(ProblemEntity entity) {
        return new ProblemPublicDetailResponse(
                entity.getId(),
                entity.getTitle(),
                entity.getSlug(),
                entity.getDifficulty(),
                ProblemRules.copyOrEmpty(entity.getTags()),
                entity.getStatementMd(),
                entity.getInputDesc(),
                entity.getOutputDesc(),
                toSampleResponses(entity.getSamples()),
                entity.getTimeLimitMs(),
                entity.getMemoryLimitKb(),
                ProblemRules.copyOrEmpty(entity.getLanguages()),
                ProblemRules.acceptRate(entity.getAcceptCount(), entity.getSubmitCount()),
                zeroIfNull(entity.getSubmitCount()),
                zeroIfNull(entity.getAcceptCount()));
    }

    /**
     * 将ProblemEntity包装成AdminProblemListItem
     *
     * @param entity problem表实体类
     * @return 管理员查看的题目列表包装类
     */
    static AdminProblemListItem toAdminListItem(ProblemEntity entity) {
        return new AdminProblemListItem(
                entity.getId(),
                entity.getTitle(),
                entity.getSlug(),
                entity.getDifficulty(),
                ProblemRules.copyOrEmpty(entity.getTags()),
                entity.getStatus(),
                zeroIfNull(entity.getSubmitCount()),
                zeroIfNull(entity.getAcceptCount()),
                entity.getCreatedBy(),
                entity.getCreatedAt(),
                entity.getUpdatedAt());
    }

    static AdminProblemDetailResponse toAdminDetail(
            ProblemEntity entity, List<ProblemCaseEntity> cases) {
        List<AdminProblemCaseResponse> caseResponses = new ArrayList<>();
        if (cases != null) {
            for (ProblemCaseEntity item : cases) {
                caseResponses.add(toAdminCase(item));
            }
        }
        return new AdminProblemDetailResponse(
                entity.getId(),
                entity.getTitle(),
                entity.getSlug(),
                entity.getDifficulty(),
                ProblemRules.copyOrEmpty(entity.getTags()),
                entity.getStatementMd(),
                entity.getInputDesc(),
                entity.getOutputDesc(),
                toSampleResponses(entity.getSamples()),
                entity.getAnswerMd(),
                entity.getTimeLimitMs(),
                entity.getMemoryLimitKb(),
                ProblemRules.copyOrEmpty(entity.getLanguages()),
                entity.getStatus(),
                zeroIfNull(entity.getSubmitCount()),
                zeroIfNull(entity.getAcceptCount()),
                ProblemRules.acceptRate(entity.getAcceptCount(), entity.getSubmitCount()),
                entity.getCreatedBy(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                caseResponses);
    }

    static AdminProblemCaseResponse toAdminCase(ProblemCaseEntity entity) {
        boolean sample = entity.getSample() != null && entity.getSample() == 1;
        return new AdminProblemCaseResponse(
                entity.getId(),
                entity.getSeq(),
                entity.getInputData(),
                entity.getOutputData(),
                sample,
                entity.getScore() == null ? 0 : entity.getScore());
    }

    static List<ProblemSampleResponse> toSampleResponses(List<SampleItem> samples) {
        if (samples == null || samples.isEmpty()) {
            return List.of();
        }
        List<ProblemSampleResponse> result = new ArrayList<>(samples.size());
        for (SampleItem sample : samples) {
            result.add(
                    new ProblemSampleResponse(
                            sample.getSeq(), sample.getInput(), sample.getOutput()));
        }
        return result;
    }

    static List<SampleItem> toSampleItems(List<ProblemCaseEntity> cases) {
        List<SampleItem> samples = new ArrayList<>();
        if (cases == null) {
            return samples;
        }
        for (ProblemCaseEntity item : cases) {
            if (item.getSample() != null && item.getSample() == 1) {
                SampleItem sample = new SampleItem();
                sample.setSeq(item.getSeq());
                sample.setInput(item.getInputData());
                sample.setOutput(item.getOutputData());
                samples.add(sample);
            }
        }
        return samples;
    }

    private static int zeroIfNull(Integer value) {
        return value == null ? 0 : value;
    }
}
