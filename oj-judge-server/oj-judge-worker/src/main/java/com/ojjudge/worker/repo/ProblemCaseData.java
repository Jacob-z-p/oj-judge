package com.ojjudge.worker.repo;

/**
 * 判题用例。{@code toString()} 不输出输入和期望输出。
 *
 * @param seq 用例序号
 * @param input 输入
 * @param output 期望输出
 * @author jacobzp
 */
public record ProblemCaseData(int seq, String input, String output) {

    @Override
    public String toString() {
        return "ProblemCaseData[seq=" + seq + "]";
    }
}
