package app.exteraless.plugins.xposed;

import android.content.SharedPreferences;

import com.chaquo.python.PyObject;
import com.chaquo.python.Python;

import org.json.JSONArray;
import org.telegram.messenger.ApplicationLoader;
import org.telegram.messenger.FileLog;

import java.lang.reflect.Member;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import app.exteraless.plugins.PluginsConstants;
import app.exteraless.plugins.PluginsController;
import app.exteraless.plugins.PluginsWatchdog;
import de.robv.android.xposed.XC_MethodHook;
import de.robv.android.xposed.XposedBridge;

/**
 * Фасад Xposed-хуков поверх Aliuhook (LSPlant). Сигнатуры финальны — их зовёт
 * {@link app.exteraless.plugins.PluginServices} и Python-SDK.
 *
 * Реестр unhook-объектов: id -> Unhook. При выгрузке плагина контроллер зовёт
 * {@link #unhookAllForPlugin(String)}.
 *
 * Инициализация Aliuhook ленивая ({@link #ensureInitialized()}): статик-блок
 * XposedBridge грузит libaliuhook.so; если нативная часть недоступна — хуки
 * молча выключены (null/"[]"), приложение продолжает работать.
 */
public final class XposedHooks {

    /** unhook id -> Unhook. */
    private static final ConcurrentHashMap<String, XC_MethodHook.Unhook> UNHOOKS = new ConcurrentHashMap<>();
    /** unhook id -> pluginId (обратная связь для чистки реестров в {@link #unhook}). */
    private static final ConcurrentHashMap<String, String> HOOK_OWNERS = new ConcurrentHashMap<>();
    /** pluginId -> id всех его хуков. */
    private static final ConcurrentHashMap<String, Set<String>> PLUGIN_HOOKS = new ConcurrentHashMap<>();

    private static volatile boolean initAttempted;
    private static volatile boolean initOk;
    private static volatile String lastInitError;

    private XposedHooks() {
    }

    // ---------- init Aliuhook ----------

    /**
     * Первое обращение к XposedBridge дёргает его статик-блок (System.loadLibrary
     * ("aliuhook")) и заодно снимает hidden API restrictions. Вызывается лениво из
     * hookMethod/hookAll*; ошибки — в FileLog, без падения приложения.
     */
    /** Поднять Aliuhook и сказать, доступны ли хуки. Для гейта стоков. */
    public static boolean ensureReady() {
        return ensureInitialized();
    }

    public static boolean isReady() {
        return initAttempted && initOk;
    }

    public static String getLastInitError() {
        return lastInitError;
    }

    public static int activeHookCount() {
        return UNHOOKS.size();
    }
    public static boolean isNativeHooksBroken() {
        SharedPreferences preferences = PluginsController.getInstance().getPreferences();
        return preferences != null
                && preferences.getBoolean(PluginsConstants.KEY_NATIVE_HOOKS_BROKEN, false);
    }

    public static void resetNativeHooksBroken() {
        if (app.exteraless.plugins.PluginSinkGate.refuseFromPlugin("resetNativeHooksBroken", false)) {
            return;
        }
        SharedPreferences preferences = PluginsController.getInstance().getPreferences();
        if (preferences != null) {
            preferences.edit()
                    .remove(PluginsConstants.KEY_NATIVE_HOOKS_BROKEN)
                    .remove(PluginsConstants.KEY_NATIVE_HOOKS_BROKEN_STAMP)
                    .remove(PluginsConstants.KEY_NATIVE_HOOKS_STRIKES)
                    .remove(PluginsConstants.KEY_NATIVE_HOOKS_PENDING)
                    .commit();
        }
        synchronized (XposedHooks.class) {
            initAttempted = false;
            initOk = false;
            lastInitError = null;
            UNAVAILABLE_NOTED.clear();
        }
    }

    private static final Set<String> UNAVAILABLE_NOTED = ConcurrentHashMap.newKeySet();

    private static void noteUnavailable(String pluginId) {
        if (pluginId == null || !UNAVAILABLE_NOTED.add(pluginId)) {
            return;
        }
        String detail = lastInitError != null ? " (" + lastInitError + ")" : "";
        app.exteraless.plugins.PluginLog.append(pluginId, "E", isNativeHooksBroken()
                ? "hooks are off: the app crashed twice while starting the hook engine" + detail
                + "; turn them back on in Plugins > Plugins Engine > Retry hooks and restart the app"
                : "hooks are unavailable: the hook engine failed to start" + detail);
    }

    private static boolean ensureInitialized() {
        if (initAttempted) {
            return initOk;
        }
        synchronized (XposedHooks.class) {
            if (initAttempted) {
                return initOk;
            }
            initAttempted = true;
            SharedPreferences preferences = PluginsController.getInstance().getPreferences();
            if (preferences != null) {
                final long installStamp = installStamp();
                if (preferences.getBoolean(PluginsConstants.KEY_NATIVE_HOOKS_BROKEN, false)) {
                    if (preferences.getLong(PluginsConstants.KEY_NATIVE_HOOKS_BROKEN_STAMP, 0) == installStamp) {
                        lastInitError = "disabled by crash-loop guard after previous crashes";
                        FileLog.w("XposedHooks: native hooks disabled after an earlier process death");
                        return false;
                    }
                    preferences.edit()
                            .remove(PluginsConstants.KEY_NATIVE_HOOKS_BROKEN)
                            .remove(PluginsConstants.KEY_NATIVE_HOOKS_BROKEN_STAMP)
                            .remove(PluginsConstants.KEY_NATIVE_HOOKS_STRIKES)
                            .commit();
                    FileLog.w("XposedHooks: app was reinstalled, retrying native hooks");
                }
                if (preferences.getBoolean(PluginsConstants.KEY_NATIVE_HOOKS_PENDING, false)) {
                    final int strikes = preferences.getInt(PluginsConstants.KEY_NATIVE_HOOKS_STRIKES, 0) + 1;
                    if (strikes >= 2) {
                        preferences.edit()
                                .remove(PluginsConstants.KEY_NATIVE_HOOKS_PENDING)
                                .remove(PluginsConstants.KEY_NATIVE_HOOKS_STRIKES)
                                .putBoolean(PluginsConstants.KEY_NATIVE_HOOKS_BROKEN, true)
                                .putLong(PluginsConstants.KEY_NATIVE_HOOKS_BROKEN_STAMP, installStamp)
                                .commit();
                        lastInitError = "process died twice during native hook initialization";
                        FileLog.e("XposedHooks: Aliuhook killed the process twice in a row, hooks are off");
                        return false;
                    }
                    preferences.edit().putInt(PluginsConstants.KEY_NATIVE_HOOKS_STRIKES, strikes).commit();
                    FileLog.w("XposedHooks: process died during hook init last time, retrying");
                }
                preferences.edit()
                        .putBoolean(PluginsConstants.KEY_NATIVE_HOOKS_PENDING, true)
                        .commit();
            }
            try {
                if (ApplicationLoader.applicationContext != null) {
                    org.telegram.messenger.NativeLoader.initNativeLibs(ApplicationLoader.applicationContext);
                }
                com.exteragram.hook.ExteraHook.setLogger((message, throwable) -> {
                    String detail = message + (throwable != null ? ": " + throwable.getClass().getSimpleName() + ": " + throwable.getMessage() : "");
                    if (!initOk && (lastInitError == null || lastInitError.startsWith("ExteraHook.initialize()"))) {
                        lastInitError = detail;
                    }
                    FileLog.e("exteraHook: " + detail, throwable);
                });
                com.exteragram.hook.ExteraHook.useEmbeddedRuntime();
                boolean hiddenApiOk = false;
                try {
                    hiddenApiOk = XposedBridge.disableHiddenApiRestrictions();
                } catch (Throwable t) {
                    FileLog.e("XposedHooks: pre-init disableHiddenApiRestrictions() threw", t);
                }
                if (!hiddenApiOk) {
                    FileLog.e("XposedHooks: pre-init disableHiddenApiRestrictions() returned false");
                }
                if (!com.exteragram.hook.ExteraHook.initialize()) {
                    String abi = android.os.Build.SUPPORTED_ABIS != null && android.os.Build.SUPPORTED_ABIS.length > 0
                            ? android.os.Build.SUPPORTED_ABIS[0] : "unknown";
                    String nativeLog = "";
                    try {
                        String captured = org.telegram.messenger.Utilities.getHookInitLog();
                        if (captured != null && !captured.isEmpty()) {
                            nativeLog = "; native=" + captured;
                        }
                    } catch (Throwable ignored) {
                    }
                    lastInitError = "ExteraHook.initialize() returned false (ABI=" + abi + ", SDK=" + android.os.Build.VERSION.SDK_INT + ", hiddenApiOk=" + hiddenApiOk + nativeLog + ")";
                    FileLog.e("XposedHooks: " + lastInitError + ", method hooks disabled");
                    initOk = false;
                } else {
                    // Preserve ART PGO profile collection by default; only disable ProfileSaver
                    // when the user explicitly enables Compatibility Mode.
                    if (PluginsController.getInstance().isCompatibilityMode()) {
                        boolean profileSaverOff = XposedBridge.disableProfileSaver();
                        FileLog.d("XposedHooks: disableProfileSaver() -> " + profileSaverOff);
                    }
                    initOk = true;
                    lastInitError = null;
                    HookGate.guardBridge();
                }
            } catch (Throwable t) {
                initOk = false;
                lastInitError = t.getClass().getSimpleName() + ": " + t.getMessage();
                FileLog.e("XposedHooks: exteraHook init failed, method hooks disabled", t);
            }
            if (preferences != null) {
                final SharedPreferences.Editor editor = preferences.edit().remove(PluginsConstants.KEY_NATIVE_HOOKS_PENDING);
                if (initOk) {
                    editor.remove(PluginsConstants.KEY_NATIVE_HOOKS_STRIKES);
                }
                editor.commit();
            }
            return initOk;
        }
    }

    private static long installStamp() {
        try {
            final android.content.Context context = ApplicationLoader.applicationContext;
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).lastUpdateTime;
        } catch (Throwable t) {
            return 0;
        }
    }

    // ---------- регистрация хуков ----------

    private static final String[] DENIED_HOOK_PREFIXES = {
            "org.telegram.ui.Wallet.",
            "org.telegram.tgnet.tl.TL_wallet",
            "org.telegram.tgnet.tl.TL_toncenter",
            "java.security.KeyStore",
            "android.security.keystore",
    };

    private static boolean deniedTarget(String pluginId, Class<?> clazz) {
        if (clazz == null) {
            return false;
        }
        final String name = clazz.getName();
        for (String prefix : DENIED_HOOK_PREFIXES) {
            if (name.startsWith(prefix)) {
                FileLog.e("XposedHooks: plugin " + pluginId + " may not hook " + name);
                return true;
            }
        }
        return false;
    }

    private static Class<?> resolveClass(Object clazz) {
        if (clazz == null) {
            return null;
        }
        if (clazz instanceof Class) {
            return (Class<?>) clazz;
        }
        if (clazz instanceof String) {
            String name = ((String) clazz).trim();
            if (name.isEmpty()) {
                return null;
            }
            try {
                ClassLoader cl = ApplicationLoader.applicationContext != null
                        ? ApplicationLoader.applicationContext.getClassLoader()
                        : XposedHooks.class.getClassLoader();
                return Class.forName(name, false, cl);
            } catch (Throwable t) {
                try {
                    return Class.forName(name);
                } catch (Throwable ignored) {
                    return null;
                }
            }
        }
        if (clazz instanceof PyObject) {
            PyObject py = (PyObject) clazz;
            try {
                if (py.containsKey("_exteraless_java")) {
                    PyObject inner = py.get("_exteraless_java");
                    if (inner != null) {
                        Class<?> resolved = resolveClass(inner);
                        if (resolved != null) {
                            return resolved;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
            try {
                if (py.containsKey("class_")) {
                    PyObject clsAttr = py.get("class_");
                    if (clsAttr != null) {
                        Class<?> resolved = clsAttr.toJava(Class.class);
                        if (resolved != null) {
                            return resolved;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
            try {
                if (py.containsKey("__wrapped__")) {
                    PyObject wrapped = py.get("__wrapped__");
                    if (wrapped != null) {
                        Class<?> resolved = resolveClass(wrapped);
                        if (resolved != null) {
                            return resolved;
                        }
                    }
                }
            } catch (Throwable ignored) {
            }
            try {
                Class<?> direct = py.toJava(Class.class);
                if (direct != null) {
                    return direct;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    public static String hookMethod(String pluginId, Object member, PyObject handler,
                                    int priority, String filtersJson) {
        if (!ensureInitialized()) {
            noteUnavailable(pluginId);
            return null;
        }
        if (pluginId == null || handler == null || !(member instanceof Member)) {
            FileLog.e("XposedHooks.hookMethod: bad arguments (pluginId=" + pluginId
                    + ", member=" + member + ", handler=" + handler + ")");
            if (pluginId != null) {
                app.exteraless.plugins.PluginLog.append(pluginId, "E",
                        "hookMethod: invalid argument (member=" + member + ")");
            }
            return null;
        }
        if (deniedTarget(pluginId, ((Member) member).getDeclaringClass())) {
            app.exteraless.plugins.PluginLog.append(pluginId, "E",
                    "hookMethod: target class is restricted (" + ((Member) member).getDeclaringClass().getName() + ")");
            return null;
        }
        try {
            XC_MethodHook hook = createHook(pluginId, handler, priority, filtersJson);
            HookGate.prewarm((Member) member);
            XC_MethodHook.Unhook unhook = XposedBridge.hookMethod((Member) member, hook);
            return register(pluginId, unhook);
        } catch (Throwable t) {
            FileLog.e("XposedHooks.hookMethod failed for plugin " + pluginId, t);
            app.exteraless.plugins.PluginLog.append(pluginId, "E",
                    "hookMethod failed: " + t.getClass().getSimpleName() + ": " + t.getMessage());
            return null;
        }
    }

    public static String hookAllMethods(String pluginId, Object clazz, String methodName,
                                        PyObject handler, int priority, String filtersJson) {
        if (!ensureInitialized()) {
            noteUnavailable(pluginId);
            return "[]";
        }
        Class<?> resolvedClass = resolveClass(clazz);
        if (pluginId == null || handler == null || resolvedClass == null
                || methodName == null || methodName.isEmpty()) {
            FileLog.e("XposedHooks.hookAllMethods: bad arguments (pluginId=" + pluginId
                    + ", clazz=" + clazz + ", methodName=" + methodName + ")");
            if (pluginId != null) {
                app.exteraless.plugins.PluginLog.append(pluginId, "E",
                        "hookAllMethods: could not resolve class (" + clazz + ") for method " + methodName);
            }
            return "[]";
        }
        if (deniedTarget(pluginId, resolvedClass)) {
            app.exteraless.plugins.PluginLog.append(pluginId, "E",
                    "hookAllMethods: target class is restricted (" + resolvedClass.getName() + ")");
            return "[]";
        }
        try {
            XC_MethodHook hook = createHook(pluginId, handler, priority, filtersJson);
            Class<?> target = declaringShimParent(resolvedClass, methodName);
            HookGate.prewarmAllMethods(target, methodName);
            Set<XC_MethodHook.Unhook> unhooks =
                    XposedBridge.hookAllMethods(target, methodName, hook);
            if (unhooks == null || unhooks.isEmpty()) {
                app.exteraless.plugins.PluginLog.append(pluginId, "W",
                        "hookAllMethods: no methods matched " + target.getName() + "." + methodName);
            }
            return registerAll(pluginId, unhooks);
        } catch (Throwable t) {
            FileLog.e("XposedHooks.hookAllMethods failed for plugin " + pluginId, t);
            app.exteraless.plugins.PluginLog.append(pluginId, "E",
                    "hookAllMethods(" + resolvedClass.getName() + "." + methodName + ") failed: "
                            + t.getClass().getSimpleName() + ": " + t.getMessage());
            return "[]";
        }
    }

    private static boolean declares(Class<?> clazz, String methodName) {
        for (java.lang.reflect.Method method : clazz.getDeclaredMethods()) {
            if (method.getName().equals(methodName)) {
                return true;
            }
        }
        return false;
    }

    private static Class<?> declaringShimParent(Class<?> clazz, String methodName) {
        Class<?> current = clazz;
        while (current.getName().startsWith("com.exteragram.") && !declares(current, methodName)) {
            Class<?> parent = current.getSuperclass();
            if (parent == null || !parent.getName().startsWith("app.exteraless.") && !parent.getName().startsWith("com.exteragram.")) {
                return clazz;
            }
            current = parent;
        }
        return declares(current, methodName) ? current : clazz;
    }

    public static String hookAllConstructors(String pluginId, Object clazz, PyObject handler,
                                             int priority, String filtersJson) {
        if (!ensureInitialized()) {
            noteUnavailable(pluginId);
            return "[]";
        }
        Class<?> resolvedClass = resolveClass(clazz);
        if (pluginId == null || handler == null || resolvedClass == null) {
            FileLog.e("XposedHooks.hookAllConstructors: bad arguments (pluginId=" + pluginId
                    + ", clazz=" + clazz + ")");
            if (pluginId != null) {
                app.exteraless.plugins.PluginLog.append(pluginId, "E",
                        "hookAllConstructors: could not resolve class (" + clazz + ")");
            }
            return "[]";
        }
        if (deniedTarget(pluginId, resolvedClass)) {
            app.exteraless.plugins.PluginLog.append(pluginId, "E",
                    "hookAllConstructors: target class is restricted (" + resolvedClass.getName() + ")");
            return "[]";
        }
        try {
            XC_MethodHook hook = createHook(pluginId, handler, priority, filtersJson);
            HookGate.prewarmAllConstructors(resolvedClass);
            Set<XC_MethodHook.Unhook> unhooks = XposedBridge.hookAllConstructors(resolvedClass, hook);
            return registerAll(pluginId, unhooks);
        } catch (Throwable t) {
            FileLog.e("XposedHooks.hookAllConstructors failed for plugin " + pluginId, t);
            app.exteraless.plugins.PluginLog.append(pluginId, "E",
                    "hookAllConstructors(" + resolvedClass.getName() + ") failed: "
                            + t.getClass().getSimpleName() + ": " + t.getMessage());
            return "[]";
        }
    }

    /**
     * Протокол хендлера: есть атрибут replace_hooked_method -> замена метода,
     * иначе before/after-хук (какой-то из колбэков может отсутствовать).
     * В Chaquopy 17 у PyObject нет hasAttr — containsKey это hasattr.
     */
    /**
     * Проверить, переопределён ли у Python-обработчика реальный метод хука
     * (а не пустая заглушка базового {@code MethodHook}). Вызывается один раз при
     * регистрации хука, чтобы не гонять GIL на пустых фазах.
     */
    static boolean hasHookMethod(PyObject handler, String attr) {
        if (handler == null || attr == null) {
            return false;
        }
        PyObject bridge = hookBridge();
        if (bridge != null) {
            try {
                PyObject res = bridge.callAttr("has_hook_method", handler, attr);
                if (res != null) {
                    return res.toBoolean();
                }
            } catch (Throwable ignored) {
            }
        }
        return handler.containsKey(attr);
    }

    private static XC_MethodHook createHook(String pluginId, PyObject handler,
                                            int priority, String filtersJson) {
        HookFilter.Parsed filters = HookFilter.parse(filtersJson);
        if (handler.containsKey("replace_hooked_method")) {
            return new PyMethodReplacement(pluginId, handler, priority, filters.before);
        }
        return new PyMethodHook(pluginId, handler, priority, filters.before, filters.after);
    }

    private static String register(String pluginId, XC_MethodHook.Unhook unhook) {
        String id = UUID.randomUUID().toString();
        UNHOOKS.put(id, unhook);
        HOOK_OWNERS.put(id, pluginId);
        PLUGIN_HOOKS.computeIfAbsent(pluginId, k -> ConcurrentHashMap.newKeySet()).add(id);
        return id;
    }

    private static String registerAll(String pluginId, Set<XC_MethodHook.Unhook> unhooks) {
        JSONArray ids = new JSONArray();
        if (unhooks != null) {
            for (XC_MethodHook.Unhook unhook : unhooks) {
                ids.put(register(pluginId, unhook));
            }
        }
        return ids.toString();
    }

    /**
     * Взять под учёт хук, поставленный плагином напрямую через XposedBridge.
     *
     * Плагины каталога (zwylib) цепляют метод сами и лишь отдают нам Unhook,
     * чтобы он снялся при выгрузке плагина. Повторная регистрация того же
     * объекта ничего не меняет.
     */
    public static String addPluginUnhook(String pluginId, XC_MethodHook.Unhook unhook) {
        if (pluginId == null || unhook == null) {
            return null;
        }
        for (Map.Entry<String, XC_MethodHook.Unhook> entry : UNHOOKS.entrySet()) {
            if (entry.getValue() == unhook) {
                return entry.getKey();
            }
        }
        return register(pluginId, unhook);
    }

    /** Снимает ранее учтённый хук по самому объекту Unhook. */
    public static void removePluginUnhook(String pluginId, XC_MethodHook.Unhook unhook) {
        if (unhook == null) {
            return;
        }
        for (Map.Entry<String, XC_MethodHook.Unhook> entry : UNHOOKS.entrySet()) {
            if (entry.getValue() == unhook) {
                unhook(entry.getKey());
                return;
            }
        }
        try {
            unhook.unhook();
        } catch (Throwable t) {
            FileLog.e("XposedHooks.removePluginUnhook failed for " + pluginId, t);
        }
    }

    // ---------- снятие хуков ----------

    /** Идемпотентно: повторный вызов/неизвестный id — no-op. Потокобезопасно. */
    public static void unhook(String unhookId) {
        if (unhookId == null) {
            return;
        }
        // remove атомарен: unhook() зовёт ровно один поток-победитель.
        XC_MethodHook.Unhook unhook = UNHOOKS.remove(unhookId);
        if (unhook != null) {
            try {
                unhook.unhook();
            } catch (Throwable t) {
                FileLog.e("XposedHooks.unhook failed for id " + unhookId, t);
            }
        }
        String owner = HOOK_OWNERS.remove(unhookId);
        if (owner != null) {
            Set<String> ids = PLUGIN_HOOKS.get(owner);
            if (ids != null) {
                ids.remove(unhookId);
            }
        }
    }

    public static void unhookAllForPlugin(String pluginId) {
        if (pluginId == null) {
            return;
        }
        Set<String> ids = PLUGIN_HOOKS.remove(pluginId);
        if (ids == null) {
            return;
        }
        for (String id : ids) {
            unhook(id);
        }
    }

    // ---------- утилиты для Python ----------

    public static Object invokeOriginalMethod(Object member, Object thisObject, Object[] args) throws Exception {
        return XposedBridge.invokeOriginalMethod((Member) member, thisObject, args);
    }

    public static void deoptimizeMethod(Object member) {
        if (!ensureInitialized()) {
            return;
        }
        try {
            XposedBridge.deoptimizeMethod((Member) member);
        } catch (Throwable t) {
            FileLog.e("XposedHooks.deoptimizeMethod failed for " + member, t);
        }
    }

    public static Object allocateInstance(Object clazz) {
        if (!ensureInitialized()) {
            return null;
        }
        Class<?> resolvedClass = resolveClass(clazz);
        if (resolvedClass == null) {
            FileLog.e("XposedHooks.allocateInstance: could not resolve class " + clazz);
            return null;
        }
        try {
            return XposedBridge.allocateInstance(resolvedClass);
        } catch (Throwable t) {
            FileLog.e("XposedHooks.allocateInstance failed for " + resolvedClass, t);
            return null;
        }
    }

    // ---------- общее для PyMethodHook / PyMethodReplacement ----------

    /** Watchdog может отсутствовать, если PluginsController.init() ещё не вызывали. */
    static PluginsWatchdog watchdog() {
        try {
            return PluginsController.getInstance().getWatchdog();
        } catch (Throwable t) {
            return null;
        }
    }

    /** Ошибка плагина -> watchdog (плагин отключится); watchdog нет — просто лог. */
    static void reportError(String pluginId, Throwable t) {
        PluginsWatchdog watchdog = watchdog();
        if (watchdog != null) {
            try {
                watchdog.handlePluginError(pluginId, t);
                return;
            } catch (Throwable t2) {
                FileLog.e("XposedHooks: watchdog.handlePluginError failed", t2);
            }
        }
        FileLog.e("XposedHooks: plugin " + pluginId + " error", t);
    }

    /** Итог вызова Python-колбэка. ok=false — ошибка уже в watchdog, param не тронут. */
    private static volatile PyObject hookBridge;
    private static volatile boolean hookBridgeResolved;

    /**
     * base_plugin.dispatch_hook оборачивает MethodHookParam так, чтобы из Python
     * работали обе формы: param.getResult()/setResult() и param.result. Если
     * модуль почему-то недоступен, зовём обработчик напрямую — как раньше.
     */
    private static PyObject hookBridge() {
        if (!hookBridgeResolved) {
            synchronized (XposedHooks.class) {
                if (!hookBridgeResolved) {
                    try {
                        hookBridge = Python.getInstance().getModule("base_plugin");
                    } catch (Throwable t) {
                        FileLog.e("XposedHooks: base_plugin bridge unavailable", t);
                        hookBridge = null;
                    }
                    hookBridgeResolved = true;
                }
            }
        }
        return hookBridge;
    }

    static final class PyResult {
        static final PyResult ERROR = new PyResult(false, null);

        final boolean ok;
        final PyObject value;

        private PyResult(boolean ok, PyObject value) {
            this.ok = ok;
            this.value = value;
        }

        static PyResult of(PyObject value) {
            return new PyResult(true, value);
        }
    }

    /**
     * Вызвать Python-метод хука так, чтобы исключение НИКОГДА не улетело в
     * захуканный метод приложения. Обёрнуто в notePluginEnter/notePluginExit
     * (атрибуция падений в watchdog).
     */
    static PyResult callPython(String pluginId, PyObject handler, String attr,
                               XC_MethodHook.MethodHookParam param) {
        if (org.telegram.ui.Wallet.WalletPluginFreeze.isFrozen()) {
            return PyResult.ERROR;
        }
        app.exteraless.plugins.PythonThreadState.onCall();
        PluginsWatchdog watchdog = watchdog();
        boolean entered = false;
        String previousRuntime = app.exteraless.plugins.PluginRuntime.enter(pluginId);
        try {
            if (watchdog != null) {
                watchdog.notePluginEnter(pluginId);
                entered = true;
            }
            PyObject bridge = hookBridge();
            return PyResult.of(bridge != null
                    ? (attr != null ? bridge.callAttr("dispatch_hook", handler, attr, param) : bridge.callAttr("dispatch_hook", handler, param))
                    : (attr != null ? handler.callAttr(attr, param) : handler.call(param)));
        } catch (Throwable t) {
            reportError(pluginId, t);
            return PyResult.ERROR;
        } finally {
            app.exteraless.plugins.PluginRuntime.exit(previousRuntime);
            if (entered) {
                try {
                    watchdog.notePluginExit(pluginId);
                } catch (Throwable ignored) {
                }
            }
        }
    }

    static PyResult callPython(String pluginId, PyObject callable,
                               XC_MethodHook.MethodHookParam param, HookStats stats) {
        return callPython(pluginId, callable, null, param);
    }
}
