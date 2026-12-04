#ifndef MOLTENHOOK_XDL_PREFIX_H
#define MOLTENHOOK_XDL_PREFIX_H

#include <stddef.h>
#include "xdl.h"

#ifdef __cplusplus
extern "C" {
#endif

void *xdl_dsym_prefix(void *handle, const char *prefix, size_t *symbol_size);

#ifdef __cplusplus
}
#endif

#endif  // MOLTENHOOK_XDL_PREFIX_H
