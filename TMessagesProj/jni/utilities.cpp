#include <jni.h>
#include <sys/stat.h>
#include <climits>
#include <cstddef>
#include <unistd.h>
#include <string>

#include <android/log.h>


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

#if defined(__ANDROID__) && defined(_LIBCPP_VERSION) && _LIBCPP_VERSION < 210000
namespace std {
inline namespace __ndk1 {
__attribute__((weak, visibility("hidden")))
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
