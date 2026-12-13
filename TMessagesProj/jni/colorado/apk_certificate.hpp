/* KiraXgram independent native integrity implementation. GPL-3.0-or-later.
 * APK v2 block format: Android apksig signing-block specification.
 * Not a reconstruction of the original developer's private signing identity.
 */
#pragma once
#include <cstdint>
#include <string>
#include <vector>
namespace colorado {
// Extracts the first signer's leaf certificate from a bounded v2 signing block.
// This is identity pinning, NOT a substitute for Android's cryptographic APK verification.
std::vector<uint8_t> read_certificate(int fd);
bool verify_apk(const std::string &path);
const char *expected_package();
}
