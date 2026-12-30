package com.ojjudge.common.sandbox;

/**
 * 沙箱执行请求中的单条用例。{@code toString()} 不输出输入内容。
 *
 * @param seq 用例序号，从 1 起且严格递增
 * @param input 用例输入，非 null
 * @param outputLimitBytes 输出上限，缺省 16MB
 * @author jacobzp
 */
public record ExecuteCase(Integer seq, String input, Integer outputLimitBytes) {

    @Override
    public String toString() {
        return "ExecuteCase[seq=" + seq + ", outputLimitBytes=" + outputLimitBytes + "]";
    }
}
