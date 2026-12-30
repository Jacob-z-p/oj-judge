package com.ojjudge.sandbox.exec;

import com.ojjudge.common.enums.JudgeLanguage;
import java.util.ArrayList;
import java.util.List;

/**
 * 四种语言的源文件名、编译命令和运行命令。参数以数组传递，不经过 shell。
 *
 * @author jacobzp
 */
public final class LanguageSpec {

    private LanguageSpec() {}

    public static String sourceFile(JudgeLanguage language) {
        return switch (language) {
            case cpp -> "main.cpp";
            case java -> "Main.java";
            case python -> "main.py";
            case go -> "main.go";
        };
    }

    public static String artifactFile(JudgeLanguage language) {
        return switch (language) {
            case cpp, go -> "main";
            case java -> "Main.class";
            case python -> "main.py";
        };
    }

    /** C++ / Go 的运行命令直接执行产物，产物必须带可执行位。 */
    public static boolean requiresExecutableArtifact(JudgeLanguage language) {
        return language == JudgeLanguage.cpp || language == JudgeLanguage.go;
    }

    public static String[] compileCommand(JudgeLanguage language) {
        return switch (language) {
            case cpp ->
                    new String[] {
                        "g++",
                        "-O2",
                        "-std=c++17",
                        "-pipe",
                        "-fmax-errors=20",
                        "-o",
                        "main",
                        "main.cpp"
                    };
            case java ->
                    new String[] {
                        "javac",
                        "-J-Xmx256m",
                        "-J-XX:+UseSerialGC",
                        "-encoding",
                        "UTF-8",
                        "-proc:none",
                        "Main.java"
                    };
            case python ->
                    new String[] {
                        "python3",
                        "-I",
                        "-c",
                        "compile(open('main.py','rb').read(),'main.py','exec')"
                    };
            case go -> new String[] {"go", "build", "-o", "main", "main.go"};
        };
    }

    public static String[] runCommand(JudgeLanguage language, int memoryLimitKb) {
        return switch (language) {
            case cpp, go -> new String[] {"./main"};
            case python -> new String[] {"python3", "-I", "-B", "main.py"};
            case java ->
                    new String[] {
                        "java",
                        "-Xmx" + memoryLimitKb + "k",
                        "-Xss64m",
                        "-XX:+UseSerialGC",
                        "-XX:ActiveProcessorCount=1",
                        "-XX:-UsePerfData",
                        "-XX:MaxMetaspaceSize=64m",
                        "-Dfile.encoding=UTF-8",
                        "-cp",
                        "/workspace",
                        "Main"
                    };
        };
    }

    public static List<String> compileEnv(JudgeLanguage language) {
        if (language != JudgeLanguage.go) {
            return List.of();
        }
        return List.of(
                "GO111MODULE=off",
                "CGO_ENABLED=0",
                "GOPROXY=off",
                "GOTOOLCHAIN=local",
                "GOCACHE=/tmp/go-cache",
                "GOPATH=/tmp/gopath",
                "GOTMPDIR=/tmp",
                "HOME=/tmp");
    }

    public static long memoryThresholdKb(JudgeLanguage language, int memoryLimitKb) {
        if (language == JudgeLanguage.java) {
            return memoryLimitKb + 64L * 1024;
        }
        return memoryLimitKb;
    }

    public static long containerMemoryBytes(JudgeLanguage language, int memoryLimitKb) {
        long extraMb = language == JudgeLanguage.java ? 128L : 32L;
        return (memoryLimitKb + extraMb * 1024L) * 1024L;
    }

    public static boolean memorySignal(JudgeLanguage language, String stderr) {
        if (stderr == null || stderr.isEmpty()) {
            return false;
        }
        return switch (language) {
            case java -> stderr.contains("java.lang.OutOfMemoryError");
            case cpp -> stderr.contains("std::bad_alloc");
            case python -> stderr.contains("MemoryError");
            case go ->
                    stderr.contains("fatal error: runtime: out of memory")
                            || stderr.contains("fatal error: out of memory");
        };
    }

    public static String[] runnerCommand(
            long cpuMs,
            long wallMs,
            long outBytes,
            long errBytes,
            String stdin,
            String stdout,
            String stderr,
            List<String> env,
            String[] program) {
        List<String> cmd = new ArrayList<>();
        cmd.add("oj-runner");
        cmd.add("--cpu-ms");
        cmd.add(Long.toString(cpuMs));
        cmd.add("--wall-ms");
        cmd.add(Long.toString(wallMs));
        cmd.add("--out-bytes");
        cmd.add(Long.toString(outBytes));
        cmd.add("--err-bytes");
        cmd.add(Long.toString(errBytes));
        cmd.add("--stdin");
        cmd.add(stdin);
        cmd.add("--stdout");
        cmd.add(stdout);
        cmd.add("--stderr");
        cmd.add(stderr);
        if (env != null) {
            for (String item : env) {
                cmd.add("--env");
                cmd.add(item);
            }
        }
        cmd.add("--");
        for (String part : program) {
            cmd.add(part);
        }
        return cmd.toArray(String[]::new);
    }
}
