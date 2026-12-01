package app.exteraless.plugins.xposed;

import com.chaquo.python.PyObject;

import org.telegram.messenger.FileLog;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;

import de.robv.android.xposed.XC_MethodHook;

/**
 * Замена метода: Python-метод {@code replace_hooked_method(param)} вызывается ВМЕСТО
 * оригинала, его возвращаемое значение становится результатом (None -> null для
 * ссылочных типов). Гейтится только "before"-фильтрами.
 *
 * Наследуемся от XC_MethodHook, а не от XC_MethodReplacement, намеренно: у
 * XC_MethodReplacement.beforeHookedMethod (final) любой вылет из replaceHookedMethod
 * превращается в param.setThrowable — исключение улетит в вызывающий код приложения.
 * Нам это нельзя: при ошибке Python param не трогаем, и выполняется оригинальный метод.
 */
public class PyMethodReplacement extends XC_MethodHook {

    private final String pluginId;
    private final PyObject handler;
    private final HookFilter[] beforeFilters;
    private volatile java.lang.reflect.Member cachedMethod;
    private volatile Class<?> cachedReturnType;

    public PyMethodReplacement(String pluginId, PyObject handler) {
        this(pluginId, handler, PRIORITY_DEFAULT);
    }

    public PyMethodReplacement(String pluginId, PyObject handler, int priority) {
        this(pluginId, handler, priority, HookFilter.EMPTY);
    }

    public PyMethodReplacement(String pluginId, PyObject handler, int priority,
                        List<HookFilter> beforeFilters) {
        this(pluginId, handler, priority, HookFilter.toArray(beforeFilters));
    }

    PyMethodReplacement(String pluginId, PyObject handler, int priority,
                        HookFilter[] beforeFilters) {
        super(priority);
        this.pluginId = pluginId;
        this.handler = handler;
        this.beforeFilters = beforeFilters != null ? beforeFilters : HookFilter.EMPTY;
    }

    @Override
    public void beforeHookedMethod(MethodHookParam param) {
        if (!HookFilter.evaluateAll(beforeFilters, param, false)) {
            return;
        }
        XposedHooks.PyResult result =
                XposedHooks.callPython(pluginId, handler, "replace_hooked_method", param);
        if (!result.ok) {
            return; // ошибка уже ушла в watchdog; param не тронут — выполнится оригинал
        }
        try {
            applyResult(param, result.value);
        } catch (Throwable t) {
            // Результат не сконвертировался в returnType — param не трогаем.
            XposedHooks.reportError(pluginId, t);
        }
    }

    /**
     * Поставить результат замены в param. Конвертация — через Chaquopy toJava под
     * точный returnType метода (Python int -> правильный примитив и т.п.).
     */
    private void applyResult(MethodHookParam param, PyObject pyResult) {
        if (!(param.method instanceof Method)) {
            // Конструктор: объект уже аллоцирован, setResult бессмысленен — Xposed
            // не умеет подменять результат конструктора.
            return;
        }
        Class<?> returnType;
        if (param.method == cachedMethod) {
            returnType = cachedReturnType;
        } else {
            returnType = ((Method) param.method).getReturnType();
            cachedReturnType = returnType;
            cachedMethod = param.method;
        }
        if (returnType == void.class || returnType == Void.class) {
            param.setResult(null); // просто подавляем вызов оригинала
            return;
        }
        if (pyResult == null) { // Chaquopy может вернуть Java null для Python None
            setNullResult(param, returnType);
            return;
        }
        if (returnType.isPrimitive()) {
            // Single JNI/GIL crossing: convert to Java Object once, then unbox/narrow in pure Java.
            Object val = pyResult.toJava(Object.class);
            if (val == null) { // Python вернул None
                setNullResult(param, returnType);
                return;
            }
            Object coerced = coercePrimitive(val, returnType);
            param.setResult(coerced != null ? coerced : pyResult.toJava(returnType));
            return;
        }
        param.setResult(pyResult.toJava(returnType)); // None -> null для ссылочных типов
    }

    private static Object coercePrimitive(Object val, Class<?> returnType) {
        if (returnType == boolean.class) {
            return val instanceof Boolean ? val : null;
        }
        if (returnType == int.class) {
            return val instanceof Number ? ((Number) val).intValue() : null;
        }
        if (returnType == long.class) {
            return val instanceof Number ? ((Number) val).longValue() : null;
        }
        if (returnType == double.class) {
            return val instanceof Number ? ((Number) val).doubleValue() : null;
        }
        if (returnType == float.class) {
            return val instanceof Number ? ((Number) val).floatValue() : null;
        }
        if (returnType == short.class) {
            return val instanceof Number ? ((Number) val).shortValue() : null;
        }
        if (returnType == byte.class) {
            return val instanceof Number ? ((Number) val).byteValue() : null;
        }
        if (returnType == char.class) {
            if (val instanceof Character) {
                return val;
            }
            if (val instanceof String && ((String) val).length() == 1) {
                return ((String) val).charAt(0);
            }
            return null;
        }
        return null;
    }

    private void setNullResult(MethodHookParam param, Class<?> returnType) {
        if (returnType.isPrimitive()) {
            // null в примитив не распакуется (NPE в бридже) — оставляем оригинал.
            FileLog.e("XposedHooks: replacement for " + param.method
                    + " returned None for primitive " + returnType + ", running original");
            return;
        }
        param.setResult(null);
    }
}
