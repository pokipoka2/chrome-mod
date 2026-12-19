package app.gphone.extension;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Runtime side of the "Feature flag overrides" patch.
 *
 * {@link #intercept(Object, Object)} is called with every value returned by the Phenotype flag
 * getter. It records the flag name and swaps the value when the user set an override.
 *
 * Overrides live in the app's SharedPreferences ("gphone_flags"), edited by {@link DevMenuActivity}.
 */
@SuppressWarnings("unused")
public final class FlagOverrides {

    private static final String PREFS = "gphone_flags";
    private static final String PREFS_SEEN = "gphone_flags_seen";
    private static volatile boolean saveScheduled;
    private static final String KEY_PREFIX = "o:";
    private static final int MAX_OBSERVED = 4000;

    private static final Pattern FLAG_NAME = Pattern.compile("[A-Za-z0-9_.:\\-]{3,160}");

    /** Flags seen since the process started, with the value the server gave. */
    private static final Map<String, Object> OBSERVED =
            Collections.synchronizedMap(new TreeMap<String, Object>());

    private static volatile Map<String, ?> overrides; // lazy cache of the prefs
    private static volatile boolean loading;

    private FlagOverrides() {
    }

    /** Called from patched bytecode. Must never throw. */
    public static Object intercept(Object flagObject, Object value) {
        try {
            if (flagObject == null || value == null) return value;

            String name = findFlagName(flagObject);
            if (name == null) return value;

            if (OBSERVED.size() < MAX_OBSERVED && OBSERVED.put(name, value) == null) scheduleSave();

            Map<String, ?> current = loadOverrides();
            if (current == null) return value;

            Object override = current.get(KEY_PREFIX + name);
            if (override instanceof Boolean && value instanceof Boolean) return override;
            if (override instanceof String) return castString((String) override, value);
        } catch (Throwable ignored) {
            // A broken override must never crash the phone app.
        }
        return value;
    }

    // ---------- API for the dev menu ----------

    /**
     * Flags seen in this process, merged with the ones saved by previous runs (so the dev menu is
     * useful even when it is the first thing started after the phone app was killed).
     */
    public static Map<String, Object> getObserved(Context context) {
        Map<String, Object> result = new TreeMap<String, Object>();
        try {
            result.putAll(context.getApplicationContext()
                    .getSharedPreferences(PREFS_SEEN, Context.MODE_PRIVATE).getAll());
        } catch (Throwable ignored) {
            // ignore, live data below is still useful
        }
        synchronized (OBSERVED) {
            result.putAll(OBSERVED);
        }
        return result;
    }

    private static void scheduleSave() {
        if (saveScheduled) return;
        saveScheduled = true;
        try {
            new Handler(Looper.getMainLooper()).postDelayed(new Runnable() {
                @Override
                public void run() {
                    saveScheduled = false;
                    try {
                        Application app = currentApplication();
                        if (app == null) return;
                        SharedPreferences.Editor edit = app
                                .getSharedPreferences(PREFS_SEEN, Context.MODE_PRIVATE).edit();
                        synchronized (OBSERVED) {
                            for (Map.Entry<String, Object> e : OBSERVED.entrySet()) {
                                edit.putString(e.getKey(), String.valueOf(e.getValue()));
                            }
                        }
                        edit.apply();
                    } catch (Throwable ignored) {
                        // best effort
                    }
                }
            }, 8000);
        } catch (Throwable t) {
            saveScheduled = false;
        }
    }

    public static Set<String> getOverriddenNames(Context context) {
        Set<String> names = new TreeSet<String>();
        for (String key : prefs(context).getAll().keySet()) {
            if (key.startsWith(KEY_PREFIX)) names.add(key.substring(KEY_PREFIX.length()));
        }
        return names;
    }

    /** Returns "true", "false", another string, or null when there is no override. */
    public static String getOverride(Context context, String name) {
        Object value = prefs(context).getAll().get(KEY_PREFIX + name);
        if (value instanceof Boolean || value instanceof String) return String.valueOf(value);
        return null;
    }

    public static void setOverride(Context context, String name, String value) {
        SharedPreferences.Editor edit = prefs(context).edit();
        if ("true".equals(value) || "false".equals(value)) {
            edit.putBoolean(KEY_PREFIX + name, Boolean.parseBoolean(value));
        } else {
            edit.putString(KEY_PREFIX + name, value);
        }
        edit.apply();
        overrides = null;
    }

    public static void clearOverride(Context context, String name) {
        prefs(context).edit().remove(KEY_PREFIX + name).apply();
        overrides = null;
    }

    public static void clearAll(Context context) {
        prefs(context).edit().clear().apply();
        overrides = null;
    }

    // ---------- internals ----------

    private static SharedPreferences prefs(Context context) {
        return context.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private static Map<String, ?> loadOverrides() {
        Map<String, ?> cached = overrides;
        if (cached != null) return cached;
        if (loading) return null; // avoid recursion if the prefs read triggers a flag read
        loading = true;
        try {
            Application app = currentApplication();
            if (app == null) return null;
            cached = prefs(app).getAll();
            overrides = cached;
            return cached;
        } finally {
            loading = false;
        }
    }

    private static Application currentApplication() {
        try {
            Class<?> at = Class.forName("android.app.ActivityThread");
            return (Application) at.getMethod("currentApplication").invoke(null);
        } catch (Throwable t) {
            return null;
        }
    }

    /**
     * The flag object is obfuscated, so its name field is found by shape: Phenotype flag names look
     * like "Feature__flag_name". Prefer a String field containing "__", else the first plausible one.
     */
    private static String findFlagName(Object flagObject) {
        String fallback = null;
        for (Class<?> c = flagObject.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (f.getType() != String.class || Modifier.isStatic(f.getModifiers())) continue;
                try {
                    f.setAccessible(true);
                    String s = (String) f.get(flagObject);
                    if (s == null || !FLAG_NAME.matcher(s).matches()) continue;
                    if (s.contains("__")) return s;
                    if (fallback == null) fallback = s;
                } catch (Throwable ignored) {
                    // try next field
                }
            }
        }
        return fallback;
    }

    private static Object castString(String override, Object original) {
        try {
            if (original instanceof Long) return Long.parseLong(override);
            if (original instanceof Integer) return Integer.parseInt(override);
            if (original instanceof Double) return Double.parseDouble(override);
            if (original instanceof Float) return Float.parseFloat(override);
            if (original instanceof String) return override;
        } catch (NumberFormatException ignored) {
            // keep the original
        }
        return original;
    }
}
