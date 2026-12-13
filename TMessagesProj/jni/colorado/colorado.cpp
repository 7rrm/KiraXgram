/* KiraXgram independent signature-pinning adapter. GPL-3.0-or-later.
 * Retains a real signature check, using this independent project's authorized key.
 */
#include "colorado.h"
#include "apk_certificate.hpp"
#include "kirax_native_identity.h"
#include <openssl/sha.h>
#include <array>
#include <cstring>
#include <dirent.h>
#include <fcntl.h>
#include <limits.h>
#include <unistd.h>

namespace colorado {
const char *expected_package() { return KIRAX_NATIVE_PACKAGE; }
bool verify_apk(const std::string &path) {
    int fd = open(path.c_str(), O_RDONLY | O_CLOEXEC);
    if (fd < 0) return false;
    auto cert = read_certificate(fd);
    close(fd);
    if (cert.empty()) return false;
    std::array<unsigned char, SHA256_DIGEST_LENGTH> digest{};
    SHA256(cert.data(), cert.size(), digest.data());
    constexpr char hex[] = "0123456789ABCDEF";
    const char *expected = KIRAX_NATIVE_SHA256;
    if (std::strlen(expected) != digest.size() * 2) return false;
    unsigned difference = 0;
    for (size_t i = 0; i < digest.size(); ++i) {
        difference |= unsigned(hex[digest[i] >> 4] ^ expected[2 * i]);
        difference |= unsigned(hex[digest[i] & 15] ^ expected[2 * i + 1]);
    }
    return difference == 0;
}
}
extern "C" bool check_signature(void) {
    DIR *dir = opendir("/proc/self/fd");
    if (!dir) return false;
    bool found = false, valid = true;
    while (auto *entry = readdir(dir)) {
        if (entry->d_name[0] == '.') continue;
        char target[PATH_MAX];
        ssize_t n = readlinkat(dirfd(dir), entry->d_name, target, sizeof(target) - 1);
        if (n <= 0) continue;
        target[n] = 0;
        std::string path(target);
        if (path.find(colorado::expected_package()) == std::string::npos
                || path.size() < 4 || path.compare(path.size() - 4, 4, ".apk") != 0) continue;
        found = true;
        if (!colorado::verify_apk(path)) { valid = false; break; }
    }
    closedir(dir);
    return found && valid;
}
