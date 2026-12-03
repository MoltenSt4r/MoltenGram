import os
import sys
import tempfile
import unittest

PYTHON_ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "../../main/python"))
if PYTHON_ROOT not in sys.path:
    sys.path.insert(0, PYTHON_ROOT)


class DataclassPluginLoadTest(unittest.TestCase):
    def test_elyx_python_mapping_rejects_executable_dataclass(self):
        from elyx_runtime.errors import MetainfoError
        from elyx_runtime.metadata import _parse_python_mapping

        literal_source = (
            '"""Literal metadata."""\n'
            "__id__ = 'dc_meta_test'\n"
            "name = 'Demo Literal'\n"
            "version = '1.2.3'\n"
        )
        mapping = _parse_python_mapping("metainfo.py", literal_source)
        self.assertEqual(mapping["name"], "Demo Literal")
        self.assertEqual(mapping["version"], "1.2.3")

        exec_source = (
            "from __future__ import annotations\n"
            "from dataclasses import dataclass\n"
            "@dataclass\n"
            "class Entry:\n"
            "    name: str\n"
            "ITEM = Entry('ok')\n"
        )
        with self.assertRaises(MetainfoError):
            _parse_python_mapping("metainfo.py", exec_source)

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
