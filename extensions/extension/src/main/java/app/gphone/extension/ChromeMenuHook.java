package app.gphone.extension;

import android.app.Application;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

import java.lang.ref.WeakReference;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * Called from the hooks of the "Dev menu in Chrome menu" patch. Everything that touches Chrome's
 * obfuscated classes is done here with reflection, so the smali hooks stay tiny.
 *
 * Written for Chrome 159.0.8154.109: tds (menu delegate), xyf (menu list), wyf (menu line),
 * px0 (builds a line's PropertyModel). Every step is guarded: if Chrome changed, the menu simply
 * keeps its normal lines and the cause is written to logcat (tag GPhoneMenu).
 */
public final class ChromeMenuHook {
    private static final String TAG = "GPhoneMenu";

    /** Menu id of our line. Not a resource id, only compared in the click handler. */
    private static final int MENU_ID = 0x00DE0001;
    private static final String TITLE_NAME = "gphone_dev_menu_title";
    /** The "Settings" title string of Chrome 159, used if our own string is missing. */
    private static final int SETTINGS_TITLE_FALLBACK = 0x7f140cc2;

    private static WeakReference<Object> settingsItem = new WeakReference<>(null);
    private static WeakReference<Object> delegate = new WeakReference<>(null);
    private static boolean adding;

    private ChromeMenuHook() {
    }

    /** End of tds.S(): remembers the Settings line and the object that built it. */
    public static void markSettingsItem(Object tds, Object item) {
        settingsItem = new WeakReference<>(item);
        delegate = new WeakReference<>(tds);
    }

    /** Start of xyf.u(item): when the Settings line is about to be added, add ours first. */
    public static void onItemAdded(Object list, Object item) {
        if (adding || item == null || item != settingsItem.get()) {
            return;
        }
        Object tds = delegate.get();
        if (tds == null) {
            return;
        }
        adding = true;
        try {
            Object mine = buildItem(tds);
            addToList(list, mine);
        } catch (Throwable t) {
            Log.e(TAG, "Could not add the dev menu line", t);
        } finally {
            adding = false;
        }
    }

    /** Start of vh4.T2(id): returns true when the click was ours. */
    public static boolean handleAction(Object activity, int id) {
        if (id != MENU_ID) {
            return false;
        }
        try {
            Context context = activity instanceof Context ? (Context) activity : currentApplication();
            Intent intent = new Intent()
                    .setClassName(context.getPackageName(), "app.gphone.extension.DevMenuActivity")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (Throwable t) {
            Log.e(TAG, "Could not open the dev menu", t);
        }
        return true;
    }

    private static Application currentApplication() throws Exception {
        Class<?> thread = Class.forName("android.app.ActivityThread");
        return (Application) thread.getMethod("currentApplication").invoke(null);
    }

    private static Object buildItem(Object tds) throws Exception {
        ClassLoader loader = tds.getClass().getClassLoader();

        Context context = null;
        Object extra = null;
        // tds.a is the Context and tds.q is passed unchanged as the 2nd argument of the line factory.
        Field q = findField(tds.getClass(), "q");
        if (q != null) {
            extra = q.get(tds);
        }
        Field a = findField(tds.getClass(), "a");
        if (a != null && a.get(tds) instanceof Context) {
            context = (Context) a.get(tds);
        }
        if (context == null) {
            for (Class<?> c = tds.getClass(); c != null && context == null; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    f.setAccessible(true);
                    if (!Modifier.isStatic(f.getModifiers()) && Context.class.isAssignableFrom(f.getType())
                            && f.get(tds) != null) {
                        context = (Context) f.get(tds);
                        break;
                    }
                }
            }
        }
        if (context == null) {
            throw new IllegalStateException("no Context in " + tds.getClass().getName());
        }

        int title = context.getResources().getIdentifier(TITLE_NAME, "string", context.getPackageName());
        if (title == 0) {
            title = context.getResources().getIdentifier(TITLE_NAME, "string", "com.android.chrome");
        }
        if (title == 0) {
            Log.w(TAG, "String " + TITLE_NAME + " not found, using the Settings title");
            title = SETTINGS_TITLE_FALLBACK;
        }

        // px0.l(Context, extra, int id, int title, int icon, boolean) -> PropertyModel
        Class<?> factory = Class.forName("px0", false, loader);
        Method make = null;
        for (Method m : factory.getDeclaredMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (!Modifier.isStatic(m.getModifiers()) || p.length != 6
                    || !m.getReturnType().getName().equals("org.chromium.ui.modelutil.PropertyModel")
                    || !p[0].isAssignableFrom(Context.class)
                    || p[2] != int.class || p[3] != int.class || p[4] != int.class
                    || p[5] != boolean.class) {
                continue;
            }
            if (extra == null ? !p[1].isPrimitive() : p[1].isInstance(extra)) {
                make = m;
                break;
            }
        }
        if (make == null) {
            throw new NoSuchMethodException("px0 line factory not found");
        }
        make.setAccessible(true);
        Object model = make.invoke(null, context, extra, MENU_ID, title, 0, false);

        // new wyf(PropertyModel, int)
        Class<?> lineClass = Class.forName("wyf", false, loader);
        for (Constructor<?> c : lineClass.getDeclaredConstructors()) {
            Class<?>[] p = c.getParameterTypes();
            if (p.length == 2 && p[1] == int.class && p[0].isInstance(model)) {
                c.setAccessible(true);
                return c.newInstance(model, 0);
            }
        }
        throw new NoSuchMethodException("wyf constructor not found");
    }

    private static void addToList(Object list, Object item) throws Exception {
        for (Class<?> c = list.getClass(); c != null; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (m.getName().equals("u") && m.getParameterTypes().length == 1
                        && m.getParameterTypes()[0].isInstance(item)) {
                    m.setAccessible(true);
                    m.invoke(list, item);
                    return;
                }
            }
        }
        throw new NoSuchMethodException("xyf.u not found");
    }

    private static Field findField(Class<?> type, String name) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
            }
        }
        return null;
    }
}
