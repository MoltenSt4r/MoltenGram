/*
 * MoltenHook — open-source JNI bridge over LSPlant v2 + ShadowHook + xDL.
 * Replaces the closed-source hook-core native runtime with zero package/class blacklists.
 */

#include "exterahook.h"
#include "xdl_prefix.h"

#include <android/log.h>
#include <jni.h>
#include <lsplant.hpp>
#include <shadowhook.h>

#include <atomic>
#include <iterator>
#include <mutex>
#include <string>
#include <string_view>
#include <unordered_map>
#include <vector>

#define MH_LOG_TAG "MoltenHook"
#define MH_LOGI(...) __android_log_print(ANDROID_LOG_INFO, MH_LOG_TAG, __VA_ARGS__)
#define MH_LOGE(...) __android_log_print(ANDROID_LOG_ERROR, MH_LOG_TAG, __VA_ARGS__)

namespace {

constexpr jint kTargetAllowed = 0;
constexpr jint kTargetRefused = 1;
constexpr jint kTargetUnavailable = 2;

std::mutex g_init_mutex;
std::atomic<bool> g_initialized{false};
void *g_art_handle = nullptr;

std::mutex g_hook_map_mutex;
std::unordered_map<void *, void *> g_hook_stubs;

void *EnsureArtHandleLocked() {
    if (!g_art_handle) {
        g_art_handle = xdl_open("libart.so", XDL_TRY_FORCE_LOAD);
        if (!g_art_handle) {
            MH_LOGE("xdl_open(libart.so) failed");
        }
    }
    return g_art_handle;
}

void *ResolveArtSymbol(std::string_view symbol) {
    if (!g_art_handle || symbol.empty()) {
        return nullptr;
    }
    std::string name(symbol);
    void *addr = xdl_sym(g_art_handle, name.c_str(), nullptr);
    if (!addr) {
        addr = xdl_dsym(g_art_handle, name.c_str(), nullptr);
    }
    return addr;
}

void *ResolveArtSymbolPrefix(std::string_view prefix) {
    if (!g_art_handle || prefix.empty()) {
        return nullptr;
    }
    std::string name(prefix);
    void *addr = xdl_sym(g_art_handle, name.c_str(), nullptr);
    if (!addr) {
        addr = xdl_dsym_prefix(g_art_handle, name.c_str(), nullptr);
    }
    return addr;
}

jboolean NativeInitialize(JNIEnv *env, jclass) {
    if (g_initialized.load(std::memory_order_acquire)) {
        return JNI_TRUE;
    }
    std::lock_guard<std::mutex> lock(g_init_mutex);
    if (g_initialized.load(std::memory_order_relaxed)) {
        return JNI_TRUE;
    }

    int sh_ret = shadowhook_init(SHADOWHOOK_MODE_UNIQUE, false);
    if (sh_ret != SHADOWHOOK_ERRNO_OK) {
        int init_err = shadowhook_get_init_errno();
        if (init_err != SHADOWHOOK_ERRNO_OK) {
            MH_LOGE("shadowhook_init failed: ret=%d err=%d (%s)",
                    sh_ret, init_err, shadowhook_to_errmsg(init_err));
            return JNI_FALSE;
        }
    }

    if (!EnsureArtHandleLocked()) {
        return JNI_FALSE;
    }

    lsplant::v2::InitInfo info{};
    info.inline_hooker_with_backup = [](void *target, void *hooker, void **backup) -> bool {
        void *orig = nullptr;
        void *stub = shadowhook_hook_func_addr(target, hooker, &orig);
        if (!stub) {
            return false;
        }
        if (backup) {
            *backup = orig;
        }
        std::lock_guard<std::mutex> map_lock(g_hook_map_mutex);
        g_hook_stubs[target] = stub;
        return true;
    };
    info.inline_hooker = [](void *target, void *hooker) -> void * {
        void *orig = nullptr;
        void *stub = shadowhook_hook_func_addr(target, hooker, &orig);
        if (!stub) {
            return nullptr;
        }
        std::lock_guard<std::mutex> map_lock(g_hook_map_mutex);
        g_hook_stubs[target] = stub;
        return orig;
    };
    info.inline_unhooker = [](void *target) -> bool {
        void *stub = nullptr;
        {
            std::lock_guard<std::mutex> map_lock(g_hook_map_mutex);
            auto it = g_hook_stubs.find(target);
            if (it == g_hook_stubs.end()) {
                return false;
            }
            stub = it->second;
            g_hook_stubs.erase(it);
        }
        return shadowhook_unhook(stub) == SHADOWHOOK_ERRNO_OK;
    };
    info.art_symbol_resolver = ResolveArtSymbol;
    info.art_symbol_prefix_resolver = ResolveArtSymbolPrefix;
    info.generated_class_name = "LSPHooker_";
    info.generated_source_name = "LSP";
    info.generated_field_name = "hooker";
    info.generated_method_name = "{target}";

    if (!lsplant::v2::Init(env, info)) {
        MH_LOGE("lsplant::v2::Init failed");
        return JNI_FALSE;
    }

    g_initialized.store(true, std::memory_order_release);
    MH_LOGI("MoltenHook initialized via LSPlant v2 + ShadowHook");
    return JNI_TRUE;
}

jint NativeCheckTarget(JNIEnv *, jclass, jobject target) {
    if (!target || !g_initialized.load(std::memory_order_acquire)) {
        return kTargetUnavailable;
    }
    return kTargetAllowed;
}

jobject NativeHook(JNIEnv *env, jclass, jobject context, jobject target, jobject callback) {
    if (!g_initialized.load(std::memory_order_acquire) || !context || !target || !callback) {
        return nullptr;
    }
    return lsplant::v2::Hook(env, target, context, callback);
}

jboolean NativeUnhook(JNIEnv *env, jclass, jobject target) {
    if (!g_initialized.load(std::memory_order_acquire) || !target) {
        return JNI_FALSE;
    }
    return lsplant::v2::UnHook(env, target) ? JNI_TRUE : JNI_FALSE;
}

jboolean NativeIsHooked(JNIEnv *env, jclass, jobject target) {
    if (!g_initialized.load(std::memory_order_acquire) || !target) {
        return JNI_FALSE;
    }
    return lsplant::v2::IsHooked(env, target) ? JNI_TRUE : JNI_FALSE;
}

jboolean NativeDeoptimize(JNIEnv *env, jclass, jobject target) {
    if (!g_initialized.load(std::memory_order_acquire) || !target) {
        return JNI_FALSE;
    }
    return lsplant::v2::Deoptimize(env, target) ? JNI_TRUE : JNI_FALSE;
}

jboolean NativeMakeClassInheritable(JNIEnv *env, jclass, jclass target) {
    if (!g_initialized.load(std::memory_order_acquire) || !target) {
        return JNI_FALSE;
    }
    return lsplant::v2::MakeClassInheritable(env, target) ? JNI_TRUE : JNI_FALSE;
}

jobject NativeAllocateInstance(JNIEnv *env, jclass, jclass type) {
    if (!type) {
        return nullptr;
    }
    return env->AllocObject(type);
}

bool UnboxPrimitiveArg(JNIEnv *env, const std::string &type_name, jobject arg, jvalue &out) {
    if (!arg) {
        return false;
    }
    if (type_name == "boolean") {
        jclass c = env->FindClass("java/lang/Boolean");
        jmethodID m = c ? env->GetMethodID(c, "booleanValue", "()Z") : nullptr;
        if (!m) {
            if (c) env->DeleteLocalRef(c);
            return false;
        }
        out.z = env->CallBooleanMethod(arg, m);
        env->DeleteLocalRef(c);
        return !env->ExceptionCheck();
    }
    if (type_name == "byte") {
        jclass c = env->FindClass("java/lang/Byte");
        jmethodID m = c ? env->GetMethodID(c, "byteValue", "()B") : nullptr;
        if (!m) {
            if (c) env->DeleteLocalRef(c);
            return false;
        }
        out.b = env->CallByteMethod(arg, m);
        env->DeleteLocalRef(c);
        return !env->ExceptionCheck();
    }
    if (type_name == "char") {
        jclass c = env->FindClass("java/lang/Character");
        jmethodID m = c ? env->GetMethodID(c, "charValue", "()C") : nullptr;
        if (!m) {
            if (c) env->DeleteLocalRef(c);
            return false;
        }
        out.c = env->CallCharMethod(arg, m);
        env->DeleteLocalRef(c);
        return !env->ExceptionCheck();
    }
    if (type_name == "short") {
        jclass c = env->FindClass("java/lang/Short");
        jmethodID m = c ? env->GetMethodID(c, "shortValue", "()S") : nullptr;
        if (!m) {
            if (c) env->DeleteLocalRef(c);
            return false;
        }
        out.s = env->CallShortMethod(arg, m);
        env->DeleteLocalRef(c);
        return !env->ExceptionCheck();
    }
    if (type_name == "int") {
        jclass c = env->FindClass("java/lang/Integer");
        jmethodID m = c ? env->GetMethodID(c, "intValue", "()I") : nullptr;
        if (!m) {
            if (c) env->DeleteLocalRef(c);
            return false;
        }
        out.i = env->CallIntMethod(arg, m);
        env->DeleteLocalRef(c);
        return !env->ExceptionCheck();
    }
    if (type_name == "long") {
        jclass c = env->FindClass("java/lang/Long");
        jmethodID m = c ? env->GetMethodID(c, "longValue", "()J") : nullptr;
        if (!m) {
            if (c) env->DeleteLocalRef(c);
            return false;
        }
        out.j = env->CallLongMethod(arg, m);
        env->DeleteLocalRef(c);
        return !env->ExceptionCheck();
    }
    if (type_name == "float") {
        jclass c = env->FindClass("java/lang/Float");
        jmethodID m = c ? env->GetMethodID(c, "floatValue", "()F") : nullptr;
        if (!m) {
            if (c) env->DeleteLocalRef(c);
            return false;
        }
        out.f = env->CallFloatMethod(arg, m);
        env->DeleteLocalRef(c);
        return !env->ExceptionCheck();
    }
    if (type_name == "double") {
        jclass c = env->FindClass("java/lang/Double");
        jmethodID m = c ? env->GetMethodID(c, "doubleValue", "()D") : nullptr;
        if (!m) {
            if (c) env->DeleteLocalRef(c);
            return false;
        }
        out.d = env->CallDoubleMethod(arg, m);
        env->DeleteLocalRef(c);
        return !env->ExceptionCheck();
    }
    return false;
}

jboolean NativeInvokeConstructor(JNIEnv *env, jclass, jobject instance, jobject constructor,
                                 jobjectArray args) {
    if (!instance || !constructor) {
        return JNI_FALSE;
    }

    jmethodID ctor_id = env->FromReflectedMethod(constructor);
    if (!ctor_id || env->ExceptionCheck()) {
        return JNI_FALSE;
    }

    jclass ctor_cls = env->GetObjectClass(constructor);
    jmethodID get_declaring = env->GetMethodID(ctor_cls, "getDeclaringClass", "()Ljava/lang/Class;");
    jmethodID get_params = env->GetMethodID(ctor_cls, "getParameterTypes", "()[Ljava/lang/Class;");
    env->DeleteLocalRef(ctor_cls);
    if (!get_declaring || !get_params) {
        return JNI_FALSE;
    }

    auto declaring_cls = static_cast<jclass>(env->CallObjectMethod(constructor, get_declaring));
    auto param_types = static_cast<jobjectArray>(env->CallObjectMethod(constructor, get_params));
    if (!declaring_cls || !param_types || env->ExceptionCheck()) {
        if (declaring_cls) env->DeleteLocalRef(declaring_cls);
        if (param_types) env->DeleteLocalRef(param_types);
        return JNI_FALSE;
    }

    jsize param_count = env->GetArrayLength(param_types);
    jsize arg_count = args ? env->GetArrayLength(args) : 0;
    if (param_count != arg_count) {
        env->DeleteLocalRef(declaring_cls);
        env->DeleteLocalRef(param_types);
        return JNI_FALSE;
    }

    jclass class_cls = env->FindClass("java/lang/Class");
    jmethodID is_primitive_id = env->GetMethodID(class_cls, "isPrimitive", "()Z");
    jmethodID get_name_id = env->GetMethodID(class_cls, "getName", "()Ljava/lang/String;");
    env->DeleteLocalRef(class_cls);

    std::vector<jvalue> jargs(static_cast<size_t>(param_count));
    std::vector<jobject> local_refs;
    local_refs.reserve(static_cast<size_t>(param_count));

    bool ok = true;
    for (jsize i = 0; i < param_count; ++i) {
        jobject ptype = env->GetObjectArrayElement(param_types, i);
        jobject elem = env->GetObjectArrayElement(args, i);
        if (elem) {
            local_refs.push_back(elem);
        }
        jboolean is_prim = env->CallBooleanMethod(ptype, is_primitive_id);
        if (is_prim) {
            auto name_str = static_cast<jstring>(env->CallObjectMethod(ptype, get_name_id));
            const char *chars = name_str ? env->GetStringUTFChars(name_str, nullptr) : nullptr;
            std::string type_name = chars ? chars : "";
            if (name_str && chars) {
                env->ReleaseStringUTFChars(name_str, chars);
            }
            if (name_str) {
                env->DeleteLocalRef(name_str);
            }
            if (!UnboxPrimitiveArg(env, type_name, elem, jargs[static_cast<size_t>(i)])) {
                ok = false;
            }
        } else {
            jargs[static_cast<size_t>(i)].l = elem;
        }
        env->DeleteLocalRef(ptype);
        if (!ok || env->ExceptionCheck()) {
            ok = false;
            break;
        }
    }

    if (ok) {
        env->CallNonvirtualVoidMethodA(
            instance, declaring_cls, ctor_id, param_count > 0 ? jargs.data() : nullptr);
        if (env->ExceptionCheck()) {
            ok = false;
        }
    }

    for (jobject ref : local_refs) {
        env->DeleteLocalRef(ref);
    }
    env->DeleteLocalRef(declaring_cls);
    env->DeleteLocalRef(param_types);
    return ok ? JNI_TRUE : JNI_FALSE;
}

jboolean NativeDisableProfileSaver(JNIEnv *, jclass) {
    std::lock_guard<std::mutex> lock(g_init_mutex);
    if (!EnsureArtHandleLocked()) {
        return JNI_FALSE;
    }
    using StopFn = void (*)(bool);
    auto stop_fn = reinterpret_cast<StopFn>(ResolveArtSymbol("_ZN3art12ProfileSaver4StopEb"));
    if (stop_fn) {
        stop_fn(false);
        return JNI_TRUE;
    }
    return JNI_FALSE;
}

jboolean NativeDisableHiddenApiRestrictions(JNIEnv *env, jclass) {
    std::lock_guard<std::mutex> lock(g_init_mutex);
    if (!EnsureArtHandleLocked()) {
        return JNI_FALSE;
    }
    using SetExemptionsFn = void (*)(JNIEnv *, jclass, jobjectArray);
    auto fn = reinterpret_cast<SetExemptionsFn>(
        ResolveArtSymbolPrefix("_ZN3artL32VMRuntime_setHiddenApiExemptions"));
    if (!fn) {
        return JNI_FALSE;
    }
    jclass vm_runtime = env->FindClass("dalvik/system/VMRuntime");
    jclass str_cls = env->FindClass("java/lang/String");
    if (!vm_runtime || !str_cls || env->ExceptionCheck()) {
        env->ExceptionClear();
        if (vm_runtime) env->DeleteLocalRef(vm_runtime);
        if (str_cls) env->DeleteLocalRef(str_cls);
        return JNI_FALSE;
    }
    jstring prefix = env->NewStringUTF("L");
    jobjectArray arr = env->NewObjectArray(1, str_cls, prefix);
    if (arr) {
        fn(env, vm_runtime, arr);
    }
    bool ok = !env->ExceptionCheck();
    if (!ok) {
        env->ExceptionClear();
    }
    if (arr) env->DeleteLocalRef(arr);
    if (prefix) env->DeleteLocalRef(prefix);
    env->DeleteLocalRef(vm_runtime);
    env->DeleteLocalRef(str_cls);
    return ok ? JNI_TRUE : JNI_FALSE;
}

const JNINativeMethod kNativeMethods[] = {
    {"initialize0", "()Z", reinterpret_cast<void *>(NativeInitialize)},
    {"checkTarget0", "(Ljava/lang/reflect/Member;)I", reinterpret_cast<void *>(NativeCheckTarget)},
    {"hook0",
     "(Ljava/lang/Object;Ljava/lang/reflect/Member;Ljava/lang/reflect/Method;)Ljava/lang/reflect/Method;",
     reinterpret_cast<void *>(NativeHook)},
    {"unhook0", "(Ljava/lang/reflect/Member;)Z", reinterpret_cast<void *>(NativeUnhook)},
    {"isHooked0", "(Ljava/lang/reflect/Member;)Z", reinterpret_cast<void *>(NativeIsHooked)},
    {"deoptimize0", "(Ljava/lang/reflect/Member;)Z", reinterpret_cast<void *>(NativeDeoptimize)},
    {"makeClassInheritable0", "(Ljava/lang/Class;)Z",
     reinterpret_cast<void *>(NativeMakeClassInheritable)},
    {"allocateInstance0", "(Ljava/lang/Class;)Ljava/lang/Object;",
     reinterpret_cast<void *>(NativeAllocateInstance)},
    {"invokeConstructor0",
     "(Ljava/lang/Object;Ljava/lang/reflect/Constructor;[Ljava/lang/Object;)Z",
     reinterpret_cast<void *>(NativeInvokeConstructor)},
    {"disableProfileSaver0", "()Z", reinterpret_cast<void *>(NativeDisableProfileSaver)},
    {"disableHiddenApiRestrictions0", "()Z",
     reinterpret_cast<void *>(NativeDisableHiddenApiRestrictions)},
};

}  // namespace

extern "C" jint ExteraHookJniOnLoad(JavaVM *vm) {
    if (!vm) {
        return JNI_ERR;
    }
    JNIEnv *env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void **>(&env), JNI_VERSION_1_6) != JNI_OK || !env) {
        return JNI_ERR;
    }

    jclass bindings = env->FindClass("com/exteragram/hook/runtime/NativeBindings");
    if (!bindings) {
        MH_LOGE("Failed to find com/exteragram/hook/runtime/NativeBindings");
        return JNI_ERR;
    }

    if (env->RegisterNatives(bindings, kNativeMethods,
                             static_cast<jint>(std::size(kNativeMethods))) != JNI_OK) {
        MH_LOGE("RegisterNatives failed for NativeBindings");
        env->DeleteLocalRef(bindings);
        return JNI_ERR;
    }
    env->DeleteLocalRef(bindings);
    return JNI_VERSION_1_6;
}

extern "C" void ExteraHookJniOnUnload(JavaVM *) {
    std::lock_guard<std::mutex> lock(g_init_mutex);
    if (g_art_handle) {
        xdl_close(g_art_handle);
        g_art_handle = nullptr;
    }
}
