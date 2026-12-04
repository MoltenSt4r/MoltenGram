#ifndef MOLTENHOOK_EXTERAHOOK_H
#define MOLTENHOOK_EXTERAHOOK_H

#include <jni.h>

#ifdef __cplusplus
extern "C" {
#endif

jint ExteraHookJniOnLoad(JavaVM *vm);
void ExteraHookJniOnUnload(JavaVM *vm);

#ifdef __cplusplus
}
#endif

#endif  // MOLTENHOOK_EXTERAHOOK_H
