import sys
import types
import unittest
from pathlib import Path

PYTHON_SRC = Path(__file__).resolve().parents[2] / "main" / "python"
if str(PYTHON_SRC) not in sys.path:
    sys.path.insert(0, str(PYTHON_SRC))


def _make_strict_chaquopy_java_module():
    """Simulate Chaquopy's ProxyClass.__new__ restriction:
    dynamic_proxy(...) must be the first direct base in any proxy subclass.
    """
    java_mod = types.ModuleType("java")
    proxy_init_calls = []

    class ProxyClass(type):
        def __new__(mcs, name, bases, namespace):
            if not bases or not getattr(bases[0], "_is_dynamic_proxy_marker", False):
                raise TypeError("dynamic_proxy must be used first in class bases")
            return super().__new__(mcs, name, bases, namespace)

    def dynamic_proxy(*interfaces):
        class _Marker(metaclass=ProxyClass):
            _is_dynamic_proxy_marker = True
            _interfaces = interfaces

            def __init__(self):
                proxy_init_calls.append((type(self).__name__, interfaces))

        # Chaquopy creates the marker itself bypassing the subclass check.
        return _Marker

    # Bypass ProxyClass.__new__ when creating the marker class itself.
    def real_dynamic_proxy(*interfaces):
        def _marker_init(self):
            proxy_init_calls.append((type(self).__name__, interfaces))

        return type.__new__(
            ProxyClass,
            f"DynamicProxy_{len(interfaces)}",
            (object,),
            {
                "_is_dynamic_proxy_marker": True,
                "_interfaces": interfaces,
                "__init__": _marker_init,
            },
        )

    def jclass(name):
        return f"JClass<{name}>"

    java_mod.dynamic_proxy = real_dynamic_proxy
    java_mod.jclass = jclass
    java_mod._proxy_init_calls = proxy_init_calls
    return java_mod


class SubclassableDynamicProxyTest(unittest.TestCase):
    def setUp(self):
        self._orig_java = sys.modules.get("java")
        self.fake_java = _make_strict_chaquopy_java_module()
        sys.modules["java"] = self.fake_java

    def tearDown(self):
        if self._orig_java is None:
            sys.modules.pop("java", None)
        else:
            sys.modules["java"] = self._orig_java

    def test_notification_center_delegate_multi_level_subclass(self):
        import client_utils

        # Clear cache so the fake java module is used fresh.
        client_utils.NotificationCenterDelegate._proxy_class_cache.clear()
        orig_jclass = client_utils._jclass
        client_utils._jclass = self.fake_java.jclass
        try:
            events = []

            class _ProbeNotificationDelegate(client_utils.NotificationCenterDelegate):
                def __init__(self, tag):
                    super().__init__()
                    self.tag = tag

                def didReceivedNotification(self, notif_id, account, args):
                    events.append((self.tag, notif_id, account, args))

            class _DeepProbe(_ProbeNotificationDelegate):
                def __init__(self, tag, extra):
                    super().__init__(tag)
                    self.extra = extra

            d1 = _ProbeNotificationDelegate("lvl1")
            self.assertIsInstance(d1, _ProbeNotificationDelegate)
            self.assertIsInstance(d1, client_utils.NotificationCenterDelegate)
            self.assertIs(d1.java, d1)
            self.assertEqual(d1.tag, "lvl1")
            d1.didReceivedNotification(42, 0, ("ok",))
            self.assertEqual(events, [("lvl1", 42, 0, ("ok",))])

            d2 = _DeepProbe("lvl2", 99)
            self.assertIsInstance(d2, _DeepProbe)
            self.assertIsInstance(d2, _ProbeNotificationDelegate)
            self.assertIsInstance(d2, client_utils.NotificationCenterDelegate)
            self.assertEqual((d2.tag, d2.extra), ("lvl2", 99))

            d0 = client_utils.NotificationCenterDelegate()
            self.assertIsInstance(d0, client_utils.NotificationCenterDelegate)
            self.assertIs(d0.java, d0)

            self.assertEqual(len(self.fake_java._proxy_init_calls), 3)
        finally:
            client_utils._jclass = orig_jclass
            client_utils.NotificationCenterDelegate._proxy_class_cache.clear()

    def test_onclick_listener_subclass(self):
        import android_utils

        android_utils.OnClickListener._proxy_class_cache.clear()
        try:
            clicked = []

            class _CustomClick(android_utils.OnClickListener):
                def __init__(self, label):
                    super().__init__(lambda v: clicked.append((label, v)))
                    self.label = label

            inst = _CustomClick("btn")
            self.assertIsInstance(inst, _CustomClick)
            self.assertIsInstance(inst, android_utils.OnClickListener)
            inst.onClick("view1")
            self.assertEqual(clicked, [("btn", "view1")])
        finally:
            android_utils.OnClickListener._proxy_class_cache.clear()


if __name__ == "__main__":
    unittest.main()
