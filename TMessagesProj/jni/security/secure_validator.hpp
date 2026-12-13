/* KiraXgram independent native identity validator. GPL-3.0-or-later. */
#pragma once
#include <jni.h>
#include <cstdint>
namespace secure_validator {
bool validate_signature(JNIEnv *env);
// ABI adapter for the two retained TgNetWrapper call sites. On invalid identity,
// pause this account's networking and throw, never grant access or silently accept.
void maybeForceDisconnectOrUpdate(JNIEnv *env, int32_t instance, int32_t policyVersion);
}
