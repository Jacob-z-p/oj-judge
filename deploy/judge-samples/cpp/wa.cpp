#include <cstdio>

int main() {
    int a = 0;
    int b = 0;
    if (scanf("%d%d", &a, &b) != 2) {
        return 1;
    }
    printf("%d\n", a + b + 1);
    return 0;
}
