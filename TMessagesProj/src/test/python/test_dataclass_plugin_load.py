import os
import sys
import tempfile
import unittest

PYTHON_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "../../main/python"))
if PYTHON_ROOT not in sys.path:
    sys.path.insert(0, PYTHON_ROOT)


class DataclassPluginLoadTest(unittest.TestCase):
    def test_elyx_python_mapping_supports_future_annotations_dataclass(self):
        from elyx_runtime.metadata import _exec_python_mapping

        source = (
            "from __future__ import annotations\n"
            "from dataclasses import dataclass\n"
            "__id__ = 'dc_meta_test'\n"
            "@dataclass\n"
            "class Entry:\n"
            "    name: str\n"
            "    count: int = 1\n"
            "ITEM = Entry('ok')\n"
        )
        mapping = _exec_python_mapping("dc_meta_test.plugin", source)
        self.assertEqual(mapping["ITEM"].name, "ok")
        self.assertEqual(mapping["ITEM"].count, 1)

        meta_source = (
            "from __future__ import annotations\n"
            "from dataclasses import dataclass\n"
            "@dataclass(frozen=True)\n"
            "class MetaCfg:\n"
            "    plugin_id: str\n"
            "    version: str\n"
            "_cfg = MetaCfg('demo_dc', '1.2.3')\n"
            "id = _cfg.plugin_id\n"
            "name = 'Demo Dataclass'\n"
            "version = _cfg.version\n"
        )
        meta_mapping = _exec_python_mapping("metainfo.py", meta_source)
        self.assertEqual(meta_mapping["id"], "demo_dc")
        self.assertEqual(meta_mapping["name"], "Demo Dataclass")
        self.assertEqual(meta_mapping["version"], "1.2.3")
        self.assertEqual([k for k in sys.modules if k.startswith("__elyx_data_")], [])

    def test_plugin_loader_import_module_supports_future_annotations_dataclass(self):
        from extera_utils import plugin_loader

        plugin_loader._install_dataclass_shim()
        source = (
            "from __future__ import annotations\n"
            "from dataclasses import dataclass\n"
            "__id__ = 'plugin_system_diagnostics'\n"
            "__name__ = 'Plugin System Diagnostics'\n"
            "@dataclass\n"
            "class Probe:\n"
            "    value: str\n"
            "    enabled: bool = True\n"
            "PROBE = Probe('works')\n"
        )
        with tempfile.TemporaryDirectory() as tmp:
            path = os.path.join(tmp, "plugin_system_diagnostics.plugin")
            with open(path, "w", encoding="utf-8") as fh:
                fh.write(source)
            module, mod_name = plugin_loader._import_module(path, "plugin_system_diagnostics")
            try:
                self.assertIn(mod_name, sys.modules)
                self.assertIs(sys.modules[mod_name], module)
                self.assertIn("Plugin System Diagnostics", sys.modules)
                self.assertIs(sys.modules["Plugin System Diagnostics"], module)
                self.assertEqual(module.PROBE.value, "works")
                self.assertTrue(module.PROBE.enabled)
            finally:
                for alias in plugin_loader._module_aliases.pop(mod_name, ()):
                    if sys.modules.get(alias) is module:
                        sys.modules.pop(alias, None)
                sys.modules.pop(mod_name, None)


if __name__ == "__main__":
    unittest.main()
