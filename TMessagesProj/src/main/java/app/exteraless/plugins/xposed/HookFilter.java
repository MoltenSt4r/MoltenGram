package app.exteraless.plugins.xposed;

import org.json.JSONArray;
import org.json.JSONObject;
import org.mvel2.MVEL;
import org.telegram.messenger.FileLog;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import de.robv.android.xposed.XC_MethodHook;

/**
 * Java-фильтр срабатывания хука. Парсится один раз при регистрации из filtersJson
 * ({"before":[&lt;filter&gt;...], "after":[&lt;filter&gt;...]}), вычисляется на каждый
 * вызов ДО входа в Python. Фильтры внутри списка AND-ятся; type="or" — любой подфильтр.
 *
 * Семантика типов — как в exteraGram: result_* в before-фазе не проходят,
 * аргумент вне диапазона индексов проваливает любой argument_*-фильтр, ошибка
 * вычисления (в т.ч. MVEL) — fail closed (фильтр не пройден) + FileLog.
 */
final class HookFilter {

    static final HookFilter[] EMPTY = new HookFilter[0];
    private static final Parsed EMPTY_PARSED = new Parsed(EMPTY, EMPTY);
    private static final int MAX_CACHE_ENTRIES = 512;

    private static final int TYPE_UNKNOWN = 0;
    private static final int TYPE_OR = 1;
    private static final int TYPE_CONDITION = 2;
    private static final int TYPE_ARG_IS_NULL = 3;
    private static final int TYPE_ARG_NOT_NULL = 4;
    private static final int TYPE_ARG_IS_TRUE = 5;
    private static final int TYPE_ARG_IS_FALSE = 6;
    private static final int TYPE_ARG_EQUAL = 7;
    private static final int TYPE_ARG_NOT_EQUAL = 8;
    private static final int TYPE_ARG_IS_INSTANCE_OF = 9;
    private static final int TYPE_RESULT_IS_NULL = 10;
    private static final int TYPE_RESULT_NOT_NULL = 11;
    private static final int TYPE_RESULT_IS_TRUE = 12;
    private static final int TYPE_RESULT_IS_FALSE = 13;
    private static final int TYPE_RESULT_EQUAL = 14;
    private static final int TYPE_RESULT_NOT_EQUAL = 15;
    private static final int TYPE_RESULT_IS_INSTANCE_OF = 16;

    /** Маркер «класс не найден» для кэша. */
    private static final class Unresolvable {
    }

    /** fqcn -> Class (или Unresolvable.class), bounded LRU (accessed at parse time). */
    private static final Map<String, Class<?>> CLASS_CACHE = Collections.synchronizedMap(
            new LinkedHashMap<String, Class<?>>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Class<?>> eldest) {
                    return size() > MAX_CACHE_ENTRIES;
                }
            });
    /** MVEL-выражение -> скомпилированная форма (CompiledExpression потокобезопасен), bounded LRU. */
    private static final Map<String, Serializable> MVEL_CACHE = Collections.synchronizedMap(
            new LinkedHashMap<String, Serializable>(64, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Serializable> eldest) {
                    return size() > MAX_CACHE_ENTRIES;
                }
            });

    /** Аргумент с запрошенным индексом отсутствует — отличается от null-аргумента. */
    private static final Object MISSING = new Object();

    /** Распарсенные фильтры обеих фаз. */
    static final class Parsed {
        final HookFilter[] before;
        final HookFilter[] after;

        Parsed(HookFilter[] before, HookFilter[] after) {
            this.before = before;
            this.after = after;
        }
    }

    static HookFilter[] toArray(List<HookFilter> list) {
        if (list == null || list.isEmpty()) {
            return EMPTY;
        }
        return list.toArray(new HookFilter[0]);
    }

    private int typeCode = TYPE_UNKNOWN;
    private String type = "";
    private int index = -1;
    private boolean hasIndex;
    private Object value;                    // "value": JSON-литерал -> Java-объект
    private String className;                // "class" для *_is_instance_of
    private Class<?> resolvedClass;          // pre-resolved Class<?> (zero map lookup on hot path)
    private boolean classResolved;
    private String expr;                     // "expression" (или "expr") для condition (MVEL)
    private Serializable compiledExpr;       // pre-compiled MVEL expression (zero map lookup on hot path)
    private Map<String, Object> objectVars;  // "object" -> переменные для MVEL (если Map)
    private Object objectVal;                // "object" -> произвольное значение для vars["object"]
    private boolean hasObject;               // true, если поле "object" присутствовало в JSON
    private HookFilter[] orFilters;          // "filters" для or (zero-alloc indexed loop)
    private boolean valid = true;            // false — фильтр заведомо сломан, никогда не проходит

    private HookFilter() {
    }

    // ---------- парсинг (один раз при регистрации хука) ----------

    /** Никогда не бросает: битый JSON -> пустые массивы + FileLog. */
    static Parsed parse(String filtersJson) {
        if (filtersJson == null || filtersJson.isEmpty()) {
            return EMPTY_PARSED;
        }
        try {
            JSONObject root = new JSONObject(filtersJson);
            HookFilter[] before = parsePhase(root.optJSONArray("before"));
            HookFilter[] after = parsePhase(root.optJSONArray("after"));
            if (before.length == 0 && after.length == 0) {
                return EMPTY_PARSED;
            }
            return new Parsed(before, after);
        } catch (Throwable t) {
            FileLog.e("HookFilter: invalid filtersJson: " + filtersJson, t);
            return EMPTY_PARSED;
        }
    }

    private static HookFilter[] parsePhase(JSONArray array) {
        if (array == null || array.length() == 0) {
            return EMPTY;
        }
        List<HookFilter> out = new ArrayList<>(array.length());
        for (int i = 0; i < array.length(); i++) {
            JSONObject json = array.optJSONObject(i);
            if (json != null) {
                out.add(parseOne(json));
            }
        }
        return out.isEmpty() ? EMPTY : out.toArray(new HookFilter[0]);
    }

    private static HookFilter parseOne(JSONObject json) {
        HookFilter f = new HookFilter();
        f.type = json.optString("type", "");
        f.typeCode = parseTypeCode(f.type);
        if (json.has("index")) {
            f.index = json.optInt("index");
            f.hasIndex = true;
        }
        if (json.has("value")) {
            f.value = jsonToJava(json.opt("value"));
        }
        if (json.has("class")) {
            f.className = app.exteraless.plugins.JsonUtils.optStringOrNull(json, "class");
        }
        if (json.has("expression")) {
            f.expr = app.exteraless.plugins.JsonUtils.optStringOrNull(json, "expression");
        } else if (json.has("expr")) {
            f.expr = app.exteraless.plugins.JsonUtils.optStringOrNull(json, "expr");
        }
        if (json.has("object")) {
            f.hasObject = true;
            f.objectVal = jsonToJava(json.opt("object"));
            if (f.objectVal instanceof Map) {
                @SuppressWarnings("unchecked")
                Map<String, Object> asMap = (Map<String, Object>) f.objectVal;
                f.objectVars = asMap;
            }
        }
        if (f.typeCode == TYPE_OR) {
            f.orFilters = parsePhase(json.optJSONArray("filters"));
        } else if (f.typeCode == TYPE_CONDITION) {
            if (f.expr == null || f.expr.isEmpty()) {
                FileLog.e("HookFilter: condition without expr, disabled");
                f.valid = false;
            } else {
                try {
                    f.compiledExpr = compiled(f.expr); // компилируем сразу и сохраняем в поле
                } catch (Throwable t) {
                    FileLog.e("HookFilter: bad MVEL expression: " + f.expr, t);
                    f.valid = false;
                }
            }
        } else if (f.typeCode == TYPE_ARG_IS_INSTANCE_OF || f.typeCode == TYPE_RESULT_IS_INSTANCE_OF) {
            f.resolvedClass = resolveClass(f.className);
            f.classResolved = true;
        } else if (f.typeCode == TYPE_UNKNOWN) {
            FileLog.e("HookFilter: unknown filter type '" + f.type + "', disabled");
            f.valid = false;
        }
        return f;
    }

    private static int parseTypeCode(String type) {
        if (type == null) {
            return TYPE_UNKNOWN;
        }
        switch (type) {
            case "or":
                return TYPE_OR;
            case "condition":
                return TYPE_CONDITION;
            case "argument_is_null":
                return TYPE_ARG_IS_NULL;
            case "argument_not_null":
                return TYPE_ARG_NOT_NULL;
            case "argument_is_true":
                return TYPE_ARG_IS_TRUE;
            case "argument_is_false":
                return TYPE_ARG_IS_FALSE;
            case "argument_equal":
                return TYPE_ARG_EQUAL;
            case "argument_not_equal":
                return TYPE_ARG_NOT_EQUAL;
            case "argument_is_instance_of":
                return TYPE_ARG_IS_INSTANCE_OF;
            case "result_is_null":
                return TYPE_RESULT_IS_NULL;
            case "result_not_null":
                return TYPE_RESULT_NOT_NULL;
            case "result_is_true":
                return TYPE_RESULT_IS_TRUE;
            case "result_is_false":
                return TYPE_RESULT_IS_FALSE;
            case "result_equal":
                return TYPE_RESULT_EQUAL;
            case "result_not_equal":
                return TYPE_RESULT_NOT_EQUAL;
            case "result_is_instance_of":
                return TYPE_RESULT_IS_INSTANCE_OF;
            default:
                return TYPE_UNKNOWN;
        }
    }

    // ---------- вычисление (на каждый вызов захуканного метода) ----------

    /** AND по массиву (zero-alloc); пустой массив — проходит. Ошибка одного фильтра — fail closed. */
    static boolean evaluateAll(HookFilter[] filters, XC_MethodHook.MethodHookParam param,
                               boolean afterPhase) {
        if (filters == null || filters.length == 0) {
            return true;
        }
        for (int i = 0; i < filters.length; i++) {
            HookFilter filter = filters[i];
            boolean pass;
            try {
                pass = filter.evaluate(param, afterPhase);
            } catch (Throwable t) {
                FileLog.e("HookFilter: evaluation failed, type=" + filter.type, t);
                pass = false;
            }
            if (!pass) {
                return false;
            }
        }
        return true;
    }

    /** AND по списку (zero-alloc indexed loop); пустой список — проходит. */
    static boolean evaluateAll(List<HookFilter> filters, XC_MethodHook.MethodHookParam param,
                               boolean afterPhase) {
        if (filters == null || filters.isEmpty()) {
            return true;
        }
        for (int i = 0, n = filters.size(); i < n; i++) {
            HookFilter filter = filters.get(i);
            boolean pass;
            try {
                pass = filter.evaluate(param, afterPhase);
            } catch (Throwable t) {
                FileLog.e("HookFilter: evaluation failed, type=" + filter.type, t);
                pass = false;
            }
            if (!pass) {
                return false;
            }
        }
        return true;
    }

    private boolean evaluate(XC_MethodHook.MethodHookParam param, boolean afterPhase) {
        if (!valid) {
            return false;
        }
        switch (typeCode) {
            case TYPE_OR: {
                HookFilter[] subs = orFilters;
                if (subs != null) {
                    for (int i = 0; i < subs.length; i++) {
                        if (subs[i].evaluate(param, afterPhase)) {
                            return true;
                        }
                    }
                }
                return false;
            }
            case TYPE_CONDITION:
                return evalCondition(param, afterPhase);
            case TYPE_ARG_IS_NULL:
                return arg(param) == null;
            case TYPE_ARG_NOT_NULL: {
                Object a = arg(param);
                return a != MISSING && a != null;
            }
            case TYPE_ARG_IS_TRUE: {
                Object a = arg(param);
                return a instanceof Boolean && (Boolean) a;
            }
            case TYPE_ARG_IS_FALSE: {
                Object a = arg(param);
                return a instanceof Boolean && !(Boolean) a;
            }
            case TYPE_ARG_EQUAL: {
                Object a = arg(param);
                return a != MISSING && valuesEqual(a, value);
            }
            case TYPE_ARG_NOT_EQUAL: {
                Object a = arg(param);
                return a != MISSING && !valuesEqual(a, value);
            }
            case TYPE_ARG_IS_INSTANCE_OF: {
                Object a = arg(param);
                return a != MISSING && a != null && isInstanceOf(a);
            }
            case TYPE_RESULT_IS_NULL:
            case TYPE_RESULT_NOT_NULL:
            case TYPE_RESULT_IS_TRUE:
            case TYPE_RESULT_IS_FALSE:
            case TYPE_RESULT_EQUAL:
            case TYPE_RESULT_NOT_EQUAL:
            case TYPE_RESULT_IS_INSTANCE_OF:
                // result_* — только after-фаза (как в exteraGram)
                return afterPhase && evalResult(param);
            default:
                return false;
        }
    }

    private boolean evalResult(XC_MethodHook.MethodHookParam param) {
        Object result = param.getResult();
        switch (typeCode) {
            case TYPE_RESULT_IS_NULL:
                return result == null;
            case TYPE_RESULT_NOT_NULL:
                return result != null;
            case TYPE_RESULT_IS_TRUE:
                return result instanceof Boolean && (Boolean) result;
            case TYPE_RESULT_IS_FALSE:
                return result instanceof Boolean && !(Boolean) result;
            case TYPE_RESULT_EQUAL:
                return valuesEqual(result, value);
            case TYPE_RESULT_NOT_EQUAL:
                return !valuesEqual(result, value);
            case TYPE_RESULT_IS_INSTANCE_OF:
                return result != null && isInstanceOf(result);
            default:
                return false;
        }
    }

    private static final ThreadLocal<HashMap<String, Object>> CONDITION_VARS = new ThreadLocal<>();

    private boolean evalCondition(XC_MethodHook.MethodHookParam param, boolean afterPhase) {
        Serializable expression = compiledExpr;
        if (expression == null) {
            return false;
        }
        HashMap<String, Object> vars = CONDITION_VARS.get();
        if (vars != null) {
            CONDITION_VARS.set(null);
            vars.clear();
        } else {
            vars = new HashMap<>(8);
        }
        try {
            if (objectVars != null) {
                vars.putAll(objectVars);
            }
            if (hasObject) {
                vars.put("object", objectVal);
            }
            vars.put("param", param);
            vars.put("thisObject", param.thisObject);
            vars.put("args", param.args);
            vars.put("result", afterPhase ? param.getResult() : null);
            // thisObject — ещё и MVEL-контекст: поля объекта доступны по имени (как в exteraGram).
            return truthy(MVEL.executeExpression(expression, param.thisObject, vars));
        } finally {
            vars.clear();
            CONDITION_VARS.set(vars);
        }
    }

    private Object arg(XC_MethodHook.MethodHookParam param) {
        if (!hasIndex) {
            return MISSING;
        }
        Object[] args = param.args;
        if (args == null || index < 0 || index >= args.length) {
            return MISSING;
        }
        return args[index];
    }

    private boolean isInstanceOf(Object obj) {
        Class<?> cls = resolvedClass;
        if (!classResolved) {
            cls = resolveClass(className);
            resolvedClass = cls;
            classResolved = true;
        }
        return cls != null && cls.isInstance(obj);
    }

    // ---------- утилиты ----------

    private static Serializable compiled(String expression) {
        Serializable s = MVEL_CACHE.get(expression);
        if (s == null) {
            s = MVEL.compileExpression(expression);
            MVEL_CACHE.put(expression, s);
        }
        return s;
    }

    private static boolean truthy(Object r) {
        if (r == null) {
            return false;
        }
        if (r instanceof Boolean) {
            return (Boolean) r;
        }
        if (r instanceof Number) {
            return ((Number) r).doubleValue() != 0;
        }
        String s = String.valueOf(r).trim();
        return !s.isEmpty() && !"false".equalsIgnoreCase(s) && !"0".equals(s);
    }

    /**
     * Ленивое сравнение JSON-литерала с рантайм-значением: equals, числа сравниваются
     * кросс-типово (int/long/double), String с Number/Boolean — через String.valueOf.
     */
    private static boolean valuesEqual(Object a, Object b) {
        if (a == b) {
            return true;
        }
        if (a == null || b == null) {
            return false;
        }
        if (a.equals(b)) {
            return true;
        }
        if (a instanceof Number && b instanceof Number) {
            boolean floating = a instanceof Double || a instanceof Float
                    || b instanceof Double || b instanceof Float;
            return floating
                    ? Double.compare(((Number) a).doubleValue(), ((Number) b).doubleValue()) == 0
                    : ((Number) a).longValue() == ((Number) b).longValue();
        }
        if ((a instanceof String && (b instanceof Number || b instanceof Boolean))
                || (b instanceof String && (a instanceof Number || a instanceof Boolean))) {
            return String.valueOf(a).equals(String.valueOf(b));
        }
        return false;
    }

    private static Class<?> resolveClass(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        Class<?> cached = CLASS_CACHE.get(name);
        if (cached != null) {
            return cached == Unresolvable.class ? null : cached;
        }
        Class<?> loaded = tryLoadClass(name);
        CLASS_CACHE.put(name, loaded != null ? loaded : Unresolvable.class);
        if (loaded == null) {
            FileLog.e("HookFilter: cannot resolve class " + name);
        }
        return loaded;
    }

    private static Class<?> tryLoadClass(String name) {
        String resolved = app.exteraless.plugins.ClassAliases.resolve(name);
        Class<?> cls = tryLoadExactClass(resolved);
        if (cls != null || resolved.equals(name)) {
            return cls;
        }
        return tryLoadExactClass(name);
    }

    private static Class<?> tryLoadExactClass(String name) {
        try {
            return Class.forName(name);
        } catch (Throwable ignored) {
        }
        try {
            ClassLoader cl = Thread.currentThread().getContextClassLoader();
            if (cl != null) {
                return cl.loadClass(name);
            }
        } catch (Throwable ignored) {
        }
        try {
            ClassLoader cl = HookFilter.class.getClassLoader();
            if (cl != null) {
                return cl.loadClass(name);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    // ---------- JSON -> Java ----------

    private static Object jsonToJava(Object o) {
        if (o == null || JSONObject.NULL.equals(o)) {
            return null;
        }
        if (o instanceof JSONObject) {
            return toMap((JSONObject) o);
        }
        if (o instanceof JSONArray) {
            return toList((JSONArray) o);
        }
        return o; // String / Integer / Long / Double / Boolean
    }

    private static Map<String, Object> toMap(JSONObject json) {
        Map<String, Object> map = new HashMap<>();
        for (Iterator<String> it = json.keys(); it.hasNext(); ) {
            String key = it.next();
            map.put(key, jsonToJava(json.opt(key)));
        }
        return map;
    }

    private static List<Object> toList(JSONArray array) {
        List<Object> list = new ArrayList<>(array.length());
        for (int i = 0; i < array.length(); i++) {
            list.add(jsonToJava(array.opt(i)));
        }
        return list;
    }
}
