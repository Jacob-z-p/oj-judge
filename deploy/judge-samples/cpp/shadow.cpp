#include <cstdio>

int main() {
    FILE* file = fopen("/etc/shadow", "r");
    if (file == nullptr) {
        return 1;
    }
    fclose(file);
    return 2;
}
