import os
import sys
import tempfile
import unittest

PYTHON_SRC = os.path.abspath(
    os.path.join(os.path.dirname(__file__), "..", "..", "main", "python")
)
if PYTHON_SRC not in sys.path:
    sys.path.insert(0, PYTHON_SRC)


class DataclassPluginLoadTest(unittest.TestCase):
    def test_elyx_python_mapping_supports_future_annotations_dataclass(self):
        from elyx_runtime.metadata import _exec_python_mapping

        source = """from __future__ import annotations
from dataclasses import dataclass

@dataclass(frozen=True)
class MetaCfg:
    plugin_id: str
    version: str

_cfg = MetaCfg("demo_dc", "1.2.3")
id = _cfg.plugin_id
name = "Demo Dataclass"
version = _cfg.version
"""
        result = _exec_python_mapping("metainfo.py", source)
        self.assertEqual(result["id"], "demo_dc")
        self.assertEqual(result["name"], "Demo Dataclass")
        self.assertEqual(result["version"], "1.2.3")
        leftover = [k for k in sys.modules if k.startswith("__elyx_data_")]
        self.assertEqual(leftover, [])

    def test_plugin_loader_import_module_supports_future_annotations_dataclass(self):
        from extera_utils import plugin_loader

        source = """from __future__ import annotations
from dataclasses import dataclass

@dataclass(frozen=True)
class SampleConfig:
    title: str
    count: int = 1

CFG = SampleConfig(title="ok", count=42)
"""
        with tempfile.TemporaryDirectory() as tmpdir:
            plugin_path = os.path.join(tmpdir, "dc_test_plugin.plugin")
            with open(plugin_path, "w", encoding="utf-8") as f:
                f.write(source)
            module, mod_name = plugin_loader._import_module(plugin_path, "dc_test_plugin")
            try:
                self.assertIn(mod_name, sys.modules)
                self.assertEqual(module.CFG.title, "ok")
                self.assertEqual(module.CFG.count, 42)
            finally:
                sys.modules.pop(mod_name, None)


if __name__ == "__main__":
    unittest.main()
