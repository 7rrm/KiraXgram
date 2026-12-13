/* KiraXgram independent native integrity implementation. GPL-3.0-or-later. */
#include "apk_certificate.hpp"
#include <array>
#include <cerrno>
#include <cstring>
#include <sys/stat.h>
#include <unistd.h>

namespace colorado {
namespace {
uint32_t le32(const uint8_t *p) {
    return uint32_t(p[0]) | uint32_t(p[1]) << 8 | uint32_t(p[2]) << 16 | uint32_t(p[3]) << 24;
}
uint64_t le64(const uint8_t *p) { return le32(p) | uint64_t(le32(p + 4)) << 32; }
bool read_at(int fd, void *target, size_t count, uint64_t offset) {
    auto *p = static_cast<uint8_t *>(target);
    while (count) {
        ssize_t n = pread(fd, p, count, static_cast<off_t>(offset));
        if (n < 0 && errno == EINTR) continue;
        if (n <= 0) return false;
        p += n; count -= size_t(n); offset += uint64_t(n);
    }
    return true;
}
struct Slice {
    const uint8_t *data = nullptr;
    size_t size = 0;
    bool prefixed(Slice &out) {
        if (size < 4) return false;
        uint32_t n = le32(data);
        if (n > size - 4) return false;
        out = {data + 4, n}; data += n + 4; size -= n + 4;
        return true;
    }
};
std::vector<uint8_t> parse_v2(Slice value) {
    Slice signers, signer, signed_data, digests, certificates, cert;
    if (!value.prefixed(signers) || value.size || !signers.prefixed(signer) || signers.size
            || !signer.prefixed(signed_data) || !signed_data.prefixed(digests)
            || !signed_data.prefixed(certificates) || !certificates.prefixed(cert)
            || cert.size == 0 || cert.size > 65536) return {};
    return {cert.data, cert.data + cert.size};
}
}
std::vector<uint8_t> read_certificate(int fd) {
    struct stat st{};
    if (fstat(fd, &st) != 0 || st.st_size < 22) return {};
    const uint64_t size = uint64_t(st.st_size);
    std::vector<uint8_t> tail(size < 65557 ? size_t(size) : 65557);
    if (!read_at(fd, tail.data(), tail.size(), size - tail.size())) return {};
    uint64_t central = 0;
    bool found = false;
    for (size_t cursor = tail.size() - 22 + 1; cursor > 0;) {
        --cursor;
        const uint8_t *p = tail.data() + cursor;
        if (le32(p) != 0x06054b50) continue;
        uint16_t comment = uint16_t(p[20]) | uint16_t(p[21]) << 8;
        if (cursor + 22 + comment != tail.size()) continue;
        // Reject multi-disk and ZIP64 inputs; Android's standard APK format uses neither.
        if (p[4] || p[5] || p[6] || p[7] || p[8] != p[10] || p[9] != p[11]) return {};
        central = le32(p + 16);
        uint64_t eocd = size - tail.size() + cursor;
        if (central < 24 || central > eocd || uint64_t(le32(p + 12)) != eocd - central) return {};
        found = true; break;
    }
    if (!found) return {};
    std::array<uint8_t, 24> footer{};
    if (!read_at(fd, footer.data(), footer.size(), central - footer.size())
            || std::memcmp(footer.data() + 8, "APK Sig Block 42", 16) != 0) return {};
    uint64_t block_size = le64(footer.data());
    constexpr uint64_t MAX_BLOCK = 16 * 1024 * 1024;
    if (block_size < 24 || block_size > MAX_BLOCK || block_size > central - 8) return {};
    std::vector<uint8_t> block(size_t(block_size) + 8);
    if (!read_at(fd, block.data(), block.size(), central - block.size())
            || le64(block.data()) != block_size) return {};
    size_t pos = 8, end = block.size() - 24;
    bool seen = false;
    std::vector<uint8_t> certificate;
    while (pos < end) {
        if (end - pos < 8) return {};
        uint64_t length = le64(block.data() + pos); pos += 8;
        if (length < 4 || length > end - pos) return {};
        if (le32(block.data() + pos) == 0x7109871a) {
            if (seen) return {};
            seen = true;
            certificate = parse_v2({block.data() + pos + 4, size_t(length - 4)});
            if (certificate.empty()) return {};
        }
        pos += size_t(length);
    }
    return pos == end ? certificate : std::vector<uint8_t>{};
}
}
