package com.ojjudge.api.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 覆盖保存用例时的单条用例。
 *
 * @author jacobzp
 */
public class ProblemCaseSaveItem {

    @NotNull
    @Min(1)
    private Integer seq;

    @NotNull private String inputData;

    @NotNull private String outputData;

    private Boolean sample;

    @Min(0)
    private Integer score;

    public Integer getSeq() {
        return seq;
    }

    public void setSeq(Integer seq) {
        this.seq = seq;
    }

    public String getInputData() {
        return inputData;
    }

    public void setInputData(String inputData) {
        this.inputData = inputData;
    }

    public String getOutputData() {
        return outputData;
    }

    public void setOutputData(String outputData) {
        this.outputData = outputData;
    }

    public Boolean getSample() {
        return sample;
    }

    public void setSample(Boolean sample) {
        this.sample = sample;
    }

    public Integer getScore() {
        return score;
    }

    public void setScore(Integer score) {
        this.score = score;
    }
}
