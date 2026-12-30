package com.ojjudge.common.sandbox;

/**
 * 沙箱编译结果。编译失败时 {@code success=false}，{@code message} 最多 4096 个字符。
 *
 * @param success 是否编译成功
 * @param message 编译输出或提示
 * @author jacobzp
 */
public record CompileResult(Boolean success, String message) {}
