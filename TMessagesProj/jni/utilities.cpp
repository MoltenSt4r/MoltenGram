#include <jni.h>
#include <sys/stat.h>
#include <climits>
#include <cstddef>
#include <unistd.h>
#include <string>

#include <android/log.h>
#include <cstdarg>
#include <cstdio>
#include <cstring>
#include <mutex>


thread_local static char buf[PATH_MAX + 1];

extern "C" JNIEXPORT jstring Java_org_telegram_messenger_Utilities_readlink(JNIEnv *env, jclass clazz, jstring path) {
    const char *fileName = env->GetStringUTFChars(path, NULL);
    ssize_t result = readlink(fileName, buf, PATH_MAX);
    jstring value = 0;
    if (result != -1) {
        buf[result] = '\0';
        value = env->NewStringUTF(buf);
    }
    env->ReleaseStringUTFChars(path, fileName);
    return value;
}

extern "C" JNIEXPORT jstring Java_org_telegram_messenger_Utilities_readlinkFd(JNIEnv *env, jclass clazz, int fd) {
    std::string path = "/proc/self/fd/";
    path += fd;
    ssize_t result = readlink(path.c_str(), buf, PATH_MAX);
    jstring value = 0;
    if (result != -1) {
        buf[result] = '\0';
        value = env->NewStringUTF(buf);
    }
    return value;
}

#if defined(__ANDROID__)
namespace std {
inline namespace __ndk1 {
__attribute__((weak, used, visibility("hidden")))
size_t __hash_memory(const void *ptr, size_t size) noexcept {
    // Compatibility shim for NDK r30 static lsplant/dex_builder prefabs linked with NDK r29 libc++_shared.so
    const auto *data = static_cast<const unsigned char *>(ptr);
    if constexpr (sizeof(size_t) == 8) {
        size_t h = 14695981039346656037ULL;
        for (size_t i = 0; i < size; ++i) {
            h ^= static_cast<size_t>(data[i]);
            h *= 1099511628211ULL;
        }
        return h;
    } else {
        size_t h = 2166136261U;
        for (size_t i = 0; i < size; ++i) {
            h ^= static_cast<size_t>(data[i]);
            h *= 16777619U;
        }
        return h;
    }
}
}  // namespace __ndk1
}  // namespace std
#endif

#if defined(__ANDROID__) && defined(EXTERA_HOOK_EMBEDDED)
static std::mutex g_hook_log_mutex;
static std::string g_hook_init_log;

extern "C" __attribute__((used)) int __wrap___android_log_print(int prio, const char *tag, const char *fmt, ...) {
    va_list ap;
    va_start(ap, fmt);
    if (tag != nullptr && prio >= ANDROID_LOG_INFO &&
        (std::strcmp(tag, "exteraHook") == 0 || std::strcmp(tag, "LSPlant") == 0)) {
        va_list ap_copy;
        va_copy(ap_copy, ap);
        char msg[512];
        int n = std::vsnprintf(msg, sizeof(msg), fmt ? fmt : "", ap_copy);
        va_end(ap_copy);
        if (n > 0) {
            std::lock_guard<std::mutex> lock(g_hook_log_mutex);
            if (g_hook_init_log.size() < 1500) {
                if (!g_hook_init_log.empty()) {
                    g_hook_init_log.append(" | ");
                }
                g_hook_init_log.append(tag);
                g_hook_init_log.append(": ");
                g_hook_init_log.append(msg);
            }
        }
    }
    int ret = __android_log_vprint(prio, tag, fmt, ap);
    va_end(ap);
    return ret;
}

extern "C" __attribute__((used)) bool __wrap__ZN10exterahook6policy16IsRuntimeAllowedEP7_JNIEnvP7_jclass(JNIEnv *, jclass) {
    return true;
}
#endif

extern "C" JNIEXPORT jstring Java_org_telegram_messenger_Utilities_getHookInitLog(JNIEnv *env, jclass clazz) {
#if defined(__ANDROID__) && defined(EXTERA_HOOK_EMBEDDED)
    std::lock_guard<std::mutex> lock(g_hook_log_mutex);
    return env->NewStringUTF(g_hook_init_log.c_str());
#else
    return env->NewStringUTF("");
#endif
}
