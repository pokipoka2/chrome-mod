package app.gphone.extension;

import android.content.ComponentName;
import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;

import java.lang.reflect.Field;

/**
 * Runs before Application.onCreate (providers are created first) in every process of the app and
 * overwrites android.os.Build fields with the values the patch stored as <meta-data>.
 * No bytecode patch and no fingerprint needed.
 */
@SuppressWarnings("unused")
public final class DeviceSpoofProvider extends ContentProvider {

    private static final String PREFIX = "gphone.spoof.";
    private static final String[] FIELDS = {
            "MANUFACTURER", "BRAND", "MODEL", "DEVICE", "PRODUCT", "HARDWARE", "FINGERPRINT"
    };

    @Override
    public boolean onCreate() {
        try {
            Context context = getContext();
            if (context == null) return true;

            ProviderInfo info = context.getPackageManager().getProviderInfo(
                    new ComponentName(context, DeviceSpoofProvider.class),
                    PackageManager.GET_META_DATA);
            Bundle meta = info.metaData;
            if (meta == null) return true;

            for (String field : FIELDS) {
                Object value = meta.get(PREFIX + field.toLowerCase());
                if (value != null) set(field, String.valueOf(value));
            }
        } catch (Throwable ignored) {
            // Spoofing is best effort, never crash the phone app.
        }
        return true;
    }

    private static void set(String name, String value) {
        try {
            Field f = Build.class.getDeclaredField(name);
            f.setAccessible(true);
            f.set(null, value);
        } catch (Throwable ignored) {
            // Field not present or blocked on this Android version.
        }
    }

    @Override
    public Cursor query(Uri uri, String[] p, String s, String[] a, String o) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String s, String[] a) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues v, String s, String[] a) {
        return 0;
    }
}
