#include <cstdlib>

int main() {
    const unsigned long long bytes = 272ULL * 1024ULL * 1024ULL;
    volatile char* data = static_cast<char*>(std::malloc(bytes));
    if (data == nullptr) {
        return 1;
    }
    for (unsigned long long i = 0; i < bytes; i += 4096) {
        data[i] = 1;
    }
    data[bytes - 1] = 1;
    return data[0] == 1 ? 0 : 1;
}
