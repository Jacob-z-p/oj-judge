/*
 * 容器内运行器：以受限 root 监督用户程序，计量 CPU / 内存 / 输出，并在超限时终止。
 * 用户代码在 exec 前切换到 uid/gid 10001。
 * 作者：jacobzp
 */
#define _GNU_SOURCE
#include <dirent.h>
#include <errno.h>
#include <fcntl.h>
#include <grp.h>
#include <poll.h>
#include <signal.h>
#include <stdbool.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/resource.h>
#include <sys/stat.h>
#include <sys/types.h>
#include <sys/wait.h>
#include <time.h>
#include <unistd.h>

#define RUN_UID 10001
#define RUN_GID 10001
#define MAX_ENV 32
#define MAX_ARGS 64
#define POLL_MS 10
#define PATH_BUF 4096

struct options {
    long cpu_ms;
    long wall_ms;
    long out_bytes;
    long err_bytes;
    const char *stdin_path;
    const char *stdout_path;
    const char *stderr_path;
    const char *envs[MAX_ENV];
    int env_count;
    char *cmd[MAX_ARGS];
    int cmd_count;
};

struct cgroup_sample {
    long usage_usec;
    long oom_kill;
    long pids_max;
};

static volatile sig_atomic_t child_exited = 0;

static void on_sigchld(int signo) {
    (void)signo;
    child_exited = 1;
}

static void die(const char *msg) {
    fprintf(stderr, "oj-runner: %s\n", msg);
    exit(2);
}

static long parse_long(const char *text, const char *name) {
    char *end = NULL;
    errno = 0;
    long value = strtol(text, &end, 10);
    if (errno != 0 || end == text || *end != '\0' || value < 0) {
        fprintf(stderr, "oj-runner: invalid %s\n", name);
        exit(2);
    }
    return value;
}

static void parse_args(int argc, char **argv, struct options *opt) {
    memset(opt, 0, sizeof(*opt));
    opt->cpu_ms = -1;
    opt->wall_ms = -1;
    opt->out_bytes = -1;
    opt->err_bytes = -1;
    int i = 1;
    while (i < argc) {
        if (strcmp(argv[i], "--") == 0) {
            i++;
            break;
        }
        if (i + 1 >= argc) {
            die("missing option value");
        }
        if (strcmp(argv[i], "--cpu-ms") == 0) {
            opt->cpu_ms = parse_long(argv[i + 1], "cpu-ms");
        } else if (strcmp(argv[i], "--wall-ms") == 0) {
            opt->wall_ms = parse_long(argv[i + 1], "wall-ms");
        } else if (strcmp(argv[i], "--out-bytes") == 0) {
            opt->out_bytes = parse_long(argv[i + 1], "out-bytes");
        } else if (strcmp(argv[i], "--err-bytes") == 0) {
            opt->err_bytes = parse_long(argv[i + 1], "err-bytes");
        } else if (strcmp(argv[i], "--stdin") == 0) {
            opt->stdin_path = argv[i + 1];
        } else if (strcmp(argv[i], "--stdout") == 0) {
            opt->stdout_path = argv[i + 1];
        } else if (strcmp(argv[i], "--stderr") == 0) {
            opt->stderr_path = argv[i + 1];
        } else if (strcmp(argv[i], "--env") == 0) {
            if (opt->env_count >= MAX_ENV) {
                die("too many --env");
            }
            if (strchr(argv[i + 1], '=') == NULL) {
                die("invalid --env");
            }
            opt->envs[opt->env_count++] = argv[i + 1];
        } else {
            die("unknown option");
        }
        i += 2;
    }
    while (i < argc) {
        if (opt->cmd_count >= MAX_ARGS - 1) {
            die("too many command arguments");
        }
        opt->cmd[opt->cmd_count++] = argv[i++];
    }
    opt->cmd[opt->cmd_count] = NULL;
    if (opt->cpu_ms < 0 || opt->wall_ms < 0 || opt->out_bytes < 0 || opt->err_bytes < 0) {
        die("cpu-ms, wall-ms, out-bytes and err-bytes are required");
    }
    if (opt->stdout_path == NULL || opt->stderr_path == NULL) {
        die("stdout and stderr paths are required");
    }
    if (opt->cmd_count == 0) {
        die("missing command");
    }
}

static long read_keyed_long(const char *path, const char *key) {
    FILE *fp = fopen(path, "r");
    if (fp == NULL) {
        return 0;
    }
    char line[256];
    size_t key_len = strlen(key);
    long value = 0;
    while (fgets(line, sizeof(line), fp) != NULL) {
        if (strncmp(line, key, key_len) == 0 &&
            (line[key_len] == ' ' || line[key_len] == '\t')) {
            value = strtol(line + key_len, NULL, 10);
            break;
        }
    }
    fclose(fp);
    return value;
}

static struct cgroup_sample read_cgroup(void) {
    struct cgroup_sample sample;
    sample.usage_usec = read_keyed_long("/sys/fs/cgroup/cpu.stat", "usage_usec");
    sample.oom_kill = read_keyed_long("/sys/fs/cgroup/memory.events", "oom_kill");
    sample.pids_max = read_keyed_long("/sys/fs/cgroup/pids.events", "max");
    return sample;
}

static long monotonic_ms(void) {
    struct timespec ts;
    if (clock_gettime(CLOCK_MONOTONIC, &ts) != 0) {
        return 0;
    }
    return ts.tv_sec * 1000L + ts.tv_nsec / 1000000L;
}

static int set_nonblock(int fd) {
    int flags = fcntl(fd, F_GETFL, 0);
    if (flags < 0) {
        return -1;
    }
    return fcntl(fd, F_SETFL, flags | O_NONBLOCK);
}

static int open_output(const char *path) {
    int fd = open(path, O_WRONLY | O_CREAT | O_TRUNC | O_CLOEXEC, 0600);
    if (fd < 0) {
        die("cannot open output file");
    }
    return fd;
}

static void apply_child_env(const struct options *opt) {
    if (clearenv() != 0) {
        _exit(127);
    }
    setenv("PATH",
           "/opt/java/openjdk/bin:/usr/local/go/bin:/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin",
           1);
    setenv("LANG", "C.UTF-8", 1);
    setenv("HOME", "/tmp", 1);
    for (int i = 0; i < opt->env_count; i++) {
        char buf[1024];
        strncpy(buf, opt->envs[i], sizeof(buf) - 1);
        buf[sizeof(buf) - 1] = '\0';
        char *eq = strchr(buf, '=');
        *eq = '\0';
        setenv(buf, eq + 1, 1);
    }
}

static void drop_privileges(void) {
    if (setgroups(0, NULL) != 0) {
        _exit(127);
    }
    if (setgid(RUN_GID) != 0) {
        _exit(127);
    }
    if (setuid(RUN_UID) != 0) {
        _exit(127);
    }
    if (getuid() != RUN_UID || geteuid() != RUN_UID || getgid() != RUN_GID ||
        getegid() != RUN_GID) {
        _exit(127);
    }
}

static void kill_user_processes(void) {
    for (int round = 0; round < 8; round++) {
        DIR *dir = opendir("/proc");
        if (dir == NULL) {
            return;
        }
        int killed = 0;
        struct dirent *ent;
        while ((ent = readdir(dir)) != NULL) {
            char *end = NULL;
            long pid = strtol(ent->d_name, &end, 10);
            if (end == ent->d_name || *end != '\0' || pid <= 1 || pid == getpid()) {
                continue;
            }
            char status_path[64];
            snprintf(status_path, sizeof(status_path), "/proc/%ld/status", pid);
            FILE *fp = fopen(status_path, "r");
            if (fp == NULL) {
                continue;
            }
            char line[256];
            int uid = -1;
            while (fgets(line, sizeof(line), fp) != NULL) {
                if (strncmp(line, "Uid:", 4) == 0) {
                    uid = (int)strtol(line + 4, NULL, 10);
                    break;
                }
            }
            fclose(fp);
            if (uid == RUN_UID) {
                kill((pid_t)pid, SIGKILL);
                killed++;
            }
        }
        closedir(dir);
        if (killed == 0) {
            break;
        }
        usleep(20000);
    }
}

static void remove_tree_contents(const char *path) {
    DIR *dir = opendir(path);
    if (dir == NULL) {
        return;
    }
    struct dirent *ent;
    while ((ent = readdir(dir)) != NULL) {
        if (strcmp(ent->d_name, ".") == 0 || strcmp(ent->d_name, "..") == 0) {
            continue;
        }
        char child[PATH_BUF];
        if (snprintf(child, sizeof(child), "%s/%s", path, ent->d_name) >= (int)sizeof(child)) {
            continue;
        }
        struct stat st;
        if (lstat(child, &st) != 0) {
            continue;
        }
        if (S_ISDIR(st.st_mode)) {
            remove_tree_contents(child);
            rmdir(child);
        } else {
            unlink(child);
        }
    }
    closedir(dir);
}

static void clear_tmp_as_user(void) {
    pid_t pid = fork();
    if (pid < 0) {
        return;
    }
    if (pid == 0) {
        drop_privileges();
        remove_tree_contents("/tmp");
        _exit(0);
    }
    waitpid(pid, NULL, 0);
}

/* 返回 1 表示读到数据，0 表示 EOF，-1 表示暂时无数据。 */
static int drain_pipe(int fd, int out_fd, long limit, long *count, bool *exceeded) {
    char buf[8192];
    int saw_data = 0;
    while (1) {
        ssize_t n = read(fd, buf, sizeof(buf));
        if (n > 0) {
            saw_data = 1;
            long remain = limit - *count;
            if (remain > 0) {
                ssize_t to_write = n < remain ? n : (ssize_t)remain;
                ssize_t off = 0;
                while (off < to_write) {
                    ssize_t w = write(out_fd, buf + off, (size_t)(to_write - off));
                    if (w < 0) {
                        if (errno == EINTR) {
                            continue;
                        }
                        break;
                    }
                    off += w;
                }
            }
            *count += n;
            if (*count > limit) {
                *exceeded = true;
            }
            continue;
        }
        if (n == 0) {
            return 0;
        }
        if (errno == EINTR) {
            continue;
        }
        if (errno == EAGAIN || errno == EWOULDBLOCK) {
            return saw_data ? 1 : -1;
        }
        return 0;
    }
}

int main(int argc, char **argv) {
    if (geteuid() != 0) {
        die("must run as root");
    }
    struct options opt;
    parse_args(argc, argv, &opt);

    signal(SIGPIPE, SIG_IGN);
    struct sigaction sa;
    memset(&sa, 0, sizeof(sa));
    sa.sa_handler = on_sigchld;
    sigemptyset(&sa.sa_mask);
    sa.sa_flags = SA_RESTART | SA_NOCLDSTOP;
    sigaction(SIGCHLD, &sa, NULL);

    struct cgroup_sample baseline = read_cgroup();
    long start_ms = monotonic_ms();

    int out_pipe[2];
    int err_pipe[2];
    if (pipe(out_pipe) != 0 || pipe(err_pipe) != 0) {
        die("pipe failed");
    }

    pid_t child = fork();
    if (child < 0) {
        die("fork failed");
    }
    if (child == 0) {
        if (setpgid(0, 0) != 0) {
            _exit(127);
        }
        umask(022);
        close(out_pipe[0]);
        close(err_pipe[0]);
        int in_fd;
        if (opt.stdin_path != NULL) {
            in_fd = open(opt.stdin_path, O_RDONLY | O_CLOEXEC);
        } else {
            in_fd = open("/dev/null", O_RDONLY | O_CLOEXEC);
        }
        if (in_fd < 0) {
            _exit(127);
        }
        if (dup2(in_fd, STDIN_FILENO) < 0 || dup2(out_pipe[1], STDOUT_FILENO) < 0 ||
            dup2(err_pipe[1], STDERR_FILENO) < 0) {
            _exit(127);
        }
        if (in_fd != STDIN_FILENO) {
            close(in_fd);
        }
        close(out_pipe[1]);
        close(err_pipe[1]);
        if (chdir("/workspace") != 0) {
            /* 编译/运行容器工作目录应为 /workspace；若未设置则保持当前目录。 */
        }
        apply_child_env(&opt);
        drop_privileges();
        execvp(opt.cmd[0], opt.cmd);
        _exit(127);
    }

    setpgid(child, child);
    close(out_pipe[1]);
    close(err_pipe[1]);
    set_nonblock(out_pipe[0]);
    set_nonblock(err_pipe[0]);

    int stdout_fd = open_output(opt.stdout_path);
    int stderr_fd = open_output(opt.stderr_path);

    long out_count = 0;
    long err_count = 0;
    bool timeout = false;
    bool output_exceeded = false;
    bool child_done = false;
    bool out_eof = false;
    bool err_eof = false;
    int status = 0;
    struct rusage usage;
    memset(&usage, 0, sizeof(usage));

    while (1) {
        struct pollfd fds[2];
        fds[0].fd = out_pipe[0];
        fds[0].events = POLLIN;
        fds[0].revents = 0;
        fds[1].fd = err_pipe[0];
        fds[1].events = POLLIN;
        fds[1].revents = 0;
        poll(fds, 2, POLL_MS);

        bool dummy = false;
        if (!out_eof && drain_pipe(out_pipe[0], stdout_fd, opt.out_bytes, &out_count, &output_exceeded) == 0) {
            out_eof = true;
        }
        if (!err_eof && drain_pipe(err_pipe[0], stderr_fd, opt.err_bytes, &err_count, &dummy) == 0) {
            err_eof = true;
        }
        if (dummy) {
            output_exceeded = true;
        }

        struct cgroup_sample now = read_cgroup();
        long cpu_ms = (now.usage_usec - baseline.usage_usec) / 1000L;
        if (cpu_ms < 0) {
            cpu_ms = 0;
        }
        long wall_ms = monotonic_ms() - start_ms;
        if (wall_ms < 0) {
            wall_ms = 0;
        }
        if (!timeout && (cpu_ms > opt.cpu_ms || wall_ms > opt.wall_ms)) {
            timeout = true;
        }
        if (timeout || output_exceeded) {
            kill(-child, SIGKILL);
            kill(child, SIGKILL);
            kill_user_processes();
        }

        if (!child_done) {
            pid_t waited = wait4(child, &status, WNOHANG, &usage);
            if (waited == child) {
                child_done = true;
                /* 主进程退出后立刻清掉仍占用管道的用户子进程，避免读端一直等不到 EOF。 */
                kill_user_processes();
            }
        }
        if (child_done && out_eof && err_eof) {
            break;
        }
    }

    kill_user_processes();
    if (!child_done) {
        wait4(child, &status, 0, &usage);
        child_done = true;
    }
    if (!out_eof) {
        drain_pipe(out_pipe[0], stdout_fd, opt.out_bytes, &out_count, &output_exceeded);
    }
    bool err_dummy = false;
    if (!err_eof) {
        drain_pipe(err_pipe[0], stderr_fd, opt.err_bytes, &err_count, &err_dummy);
    }
    if (err_dummy) {
        output_exceeded = true;
    }
    close(out_pipe[0]);
    close(err_pipe[0]);
    close(stdout_fd);
    close(stderr_fd);

    clear_tmp_as_user();

    struct cgroup_sample end = read_cgroup();
    long cpu_ms = (end.usage_usec - baseline.usage_usec) / 1000L;
    if (cpu_ms < 0) {
        cpu_ms = 0;
    }
    long wall_ms = monotonic_ms() - start_ms;
    if (wall_ms < 0) {
        wall_ms = 0;
    }
    long max_rss_kb = usage.ru_maxrss;
    int signal_no = 0;
    int exit_code = 0;
    if (WIFSIGNALED(status)) {
        signal_no = WTERMSIG(status);
        exit_code = 128 + signal_no;
    } else if (WIFEXITED(status)) {
        exit_code = WEXITSTATUS(status);
    } else {
        exit_code = 1;
    }
    bool oom = end.oom_kill > baseline.oom_kill;
    bool pids_exceeded = end.pids_max > baseline.pids_max;
    if (!timeout && cpu_ms > opt.cpu_ms) {
        timeout = true;
    }

    printf("{\"cpuMs\":%ld,\"wallMs\":%ld,\"maxRssKb\":%ld,\"exitCode\":%d,\"signal\":%d,"
           "\"timeout\":%s,\"oom\":%s,\"outputExceeded\":%s,\"pidsExceeded\":%s}\n",
           cpu_ms, wall_ms, max_rss_kb, exit_code, signal_no, timeout ? "true" : "false",
           oom ? "true" : "false", output_exceeded ? "true" : "false",
           pids_exceeded ? "true" : "false");
    fflush(stdout);
    return 0;
}
