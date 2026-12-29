package com.ojjudge.api.entity;

/**
 * 题目样例 JSON 元素，对应 {@code problem.samples} 中的一项。
 *
 * <p>结构：{@code { "seq": 1, "input": "1 2\n", "output": "3\n" }}。
 *
 * @author jacobzp
 */
public class SampleItem {

    private Integer seq;
    private String input;
    private String output;

    public Integer getSeq() {
        return seq;
    }

    public void setSeq(Integer seq) {
        this.seq = seq;
    }

    public String getInput() {
        return input;
    }

    public void setInput(String input) {
        this.input = input;
    }

    public String getOutput() {
        return output;
    }

    public void setOutput(String output) {
        this.output = output;
    }
}
