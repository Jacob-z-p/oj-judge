int main() {
    volatile int sink = 0;
    while (1) {
        sink = sink + 1;
    }
}
