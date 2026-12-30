#include <unistd.h>

int main() {
    for (;;) {
        pid_t pid = fork();
        if (pid == 0) {
            pause();
            return 0;
        }
        if (pid < 0) {
            return 1;
        }
    }
}
