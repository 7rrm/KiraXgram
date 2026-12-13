/* KiraXgram independent native identity validator. GPL-3.0-or-later.
 * Deliberate replacement for missing private native sources, not claimed APK parity.
 * Original developer identities, entitlement gates and network keys are not reused.
 */
#include "secure_validator.hpp"
#include "colorado/apk_certificate.hpp"
#include "tgnet/ConnectionsManager.h"
#include <string>

namespace secure_validator {
namespace {
std::string string_value(JNIEnv *env, jstring value) {
    if (!value) return {};
    const char *chars = env->GetStringUTFChars(value, nullptr);
    if (!chars) return {};
    std::string result(chars);
    env->ReleaseStringUTFChars(value, chars);
    return result;
}
}
bool validate_signature(JNIEnv *env) {
    if (!env || env->ExceptionCheck() || env->PushLocalFrame(16) < 0) return false;
    bool valid = false;
    do {
        jclass loader = env->FindClass("org/telegram/messenger/ApplicationLoader");
        if (!loader) break;
        jfieldID context_field = env->GetStaticFieldID(loader, "applicationContext", "Landroid/content/Context;");
        if (!context_field) break;
        jobject context = env->GetStaticObjectField(loader, context_field);
        if (!context) break;
        jclass context_class = env->GetObjectClass(context);
        if (!context_class) break;
        jmethodID get_package = env->GetMethodID(context_class, "getPackageName", "()Ljava/lang/String;");
        if (!get_package) break;
        jstring package = static_cast<jstring>(env->CallObjectMethod(context, get_package));
        if (env->ExceptionCheck() || !package) break;
        if (string_value(env, package) != colorado::expected_package()) break;
        jmethodID get_info = env->GetMethodID(context_class, "getApplicationInfo", "()Landroid/content/pm/ApplicationInfo;");
        if (!get_info) break;
        jobject info = env->CallObjectMethod(context, get_info);
        if (env->ExceptionCheck() || !info) break;
        jclass info_class = env->GetObjectClass(info);
        if (!info_class) break;
        jfieldID source_field = env->GetFieldID(info_class, "sourceDir", "Ljava/lang/String;");
        if (!source_field) break;
        jstring source = static_cast<jstring>(env->GetObjectField(info, source_field));
        if (!source || env->ExceptionCheck()) break;
        std::string path = string_value(env, source);
        if (path.empty() || env->ExceptionCheck()) break;
        valid = colorado::verify_apk(path);
    } while (false);
    bool exception = env->ExceptionCheck();
    env->PopLocalFrame(nullptr);
    return valid && !exception;
}
void maybeForceDisconnectOrUpdate(JNIEnv *env, int32_t instance, int32_t policyVersion) {
    (void) policyVersion; // Existing ABI argument; proprietary upstream semantics are unknown.
    if (validate_signature(env)) return;
    ConnectionsManager::getInstance(instance).pauseNetwork();
    if (!env || env->ExceptionCheck()) return;
    jclass error = env->FindClass("java/lang/SecurityException");
    if (error) {
        env->ThrowNew(error, "KiraXgram package or signing certificate does not match this build");
        env->DeleteLocalRef(error);
    }
}
}
