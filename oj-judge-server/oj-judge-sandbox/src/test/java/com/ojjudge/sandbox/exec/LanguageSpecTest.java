package com.ojjudge.sandbox.exec;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ojjudge.common.enums.JudgeLanguage;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

/**
 * 语言运行命令与内存不足特征测试。
 *
 * @author jacobzp
 */
class LanguageSpecTest {

    @Test
    void javaRunCommandDoesNotForceExitOnOutOfMemory() {
        String[] command = LanguageSpec.runCommand(JudgeLanguage.java, 262144);
        assertTrue(Arrays.asList(command).contains("-Xmx262144k"));
        assertFalse(Arrays.asList(command).contains("-XX:+ExitOnOutOfMemoryError"));
    }

    @Test
    void cppAndGoRequireExecutableArtifact() {
        assertTrue(LanguageSpec.requiresExecutableArtifact(JudgeLanguage.cpp));
        assertTrue(LanguageSpec.requiresExecutableArtifact(JudgeLanguage.go));
        assertFalse(LanguageSpec.requiresExecutableArtifact(JudgeLanguage.java));
        assertFalse(LanguageSpec.requiresExecutableArtifact(JudgeLanguage.python));
    }

    @Test
    void javaOutOfMemoryIsMemorySignal() {
        assertTrue(
                LanguageSpec.memorySignal(
                        JudgeLanguage.java,
                        "Exception in thread \"main\" java.lang.OutOfMemoryError: Java heap space"));
        assertFalse(
                LanguageSpec.memorySignal(
                        JudgeLanguage.java,
                        "Exception in thread \"main\" java.lang.RuntimeException: boom"));
    }
}
