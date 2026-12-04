#include "xdl/xdl.c"
#include "xdl_prefix.h"

void *xdl_dsym_prefix(void *handle, const char *prefix, size_t *symbol_size) {
  if (NULL == handle || NULL == prefix) return NULL;
  if (NULL != symbol_size) *symbol_size = 0;

  xdl_t *self = (xdl_t *)handle;

  // Load .symtab only once
  xdl_ensure_symtab_loaded(self);
  if (NULL == self->symtab) return NULL;

  for (size_t i = 0; i < self->symtab_cnt; i++) {
    ElfW(Sym) *sym = self->symtab + i;

    if (!XDL_SYMTAB_IS_EXPORT_SYM(sym->st_shndx)) continue;
    if (sym->st_name >= self->strtab_sz) continue;
    if (!xdl_util_starts_with(self->strtab + sym->st_name, prefix)) continue;

    return xdl_resolve_symbol_address(self, sym, symbol_size);
  }

  return NULL;
}
