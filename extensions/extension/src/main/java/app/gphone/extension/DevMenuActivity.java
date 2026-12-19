package app.gphone.extension;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CompoundButton;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Map;
import java.util.Set;

/**
 * "Phone Dev Menu". Built entirely in code (no resources), so it can be merged into any version of
 * the app as a precompiled extension.
 *
 * Sections: app info, shortcuts, feature flag editor.
 */
@SuppressWarnings("unused")
public class DevMenuActivity extends Activity {

    private static final int MAX_ROWS = 300;

    private LinearLayout flagList;
    private String filter = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setTitle(getLabel());

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        root.setPadding(pad, pad, pad, pad);
        scroll.addView(root, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        setContentView(scroll);

        root.addView(header("App"));
        root.addView(text(appInfo()));

        root.addView(header("Shortcuts"));
        root.addView(button("Android developer options", new Runnable() {
            @Override
            public void run() {
                open(new Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS));
            }
        }));
        root.addView(button("App info / force stop", new Runnable() {
            @Override
            public void run() {
                open(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:" + getPackageName())));
            }
        }));
        root.addView(button("Default phone app settings", new Runnable() {
            @Override
            public void run() {
                open(new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS));
            }
        }));

        root.addView(header("Feature flags"));
        root.addView(text("Flags are listed once the phone app has read them (use the app, then come "
                + "back). Changes apply after you swipe the phone app away and reopen it. "
                + "Requires the 'Feature flag overrides' patch."));

        EditText search = new EditText(this);
        search.setHint("Filter flags (name contains...)");
        search.setSingleLine(true);
        search.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void onTextChanged(CharSequence s, int a, int b, int c) {
            }

            @Override
            public void afterTextChanged(Editable s) {
                filter = s.toString().trim().toLowerCase();
                refreshFlags();
            }
        });
        root.addView(search);

        root.addView(button("Clear all overrides", new Runnable() {
            @Override
            public void run() {
                FlagOverrides.clearAll(DevMenuActivity.this);
                refreshFlags();
                toast("All overrides cleared");
            }
        }));

        flagList = new LinearLayout(this);
        flagList.setOrientation(LinearLayout.VERTICAL);
        root.addView(flagList);

        refreshFlags();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (flagList != null) refreshFlags();
    }

    private void refreshFlags() {
        flagList.removeAllViews();

        Map<String, Object> observed = FlagOverrides.getObserved(this);
        Set<String> overridden = FlagOverrides.getOverriddenNames(this);

        // Overridden flags first, so they are never lost behind the filter.
        int rows = 0;
        for (String name : overridden) {
            if (matches(name) && rows < MAX_ROWS) {
                flagList.addView(flagRow(name, observed.get(name)));
                rows++;
            }
        }
        for (Map.Entry<String, Object> e : observed.entrySet()) {
            if (overridden.contains(e.getKey()) || !matches(e.getKey())) continue;
            if (rows >= MAX_ROWS) break;
            flagList.addView(flagRow(e.getKey(), e.getValue()));
            rows++;
        }

        if (rows == 0) flagList.addView(text("No flag to show yet."));
    }

    private boolean matches(String name) {
        return filter.isEmpty() || name.toLowerCase().contains(filter);
    }

    private View flagRow(final String name, Object serverValue) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.VERTICAL);
        row.setPadding(0, dp(8), 0, dp(8));

        String override = FlagOverrides.getOverride(this, name);

        TextView title = new TextView(this);
        title.setText(name);
        title.setTextSize(14);
        row.addView(title);

        TextView sub = new TextView(this);
        sub.setText("server: " + serverValue + (override != null ? "   override: " + override : ""));
        sub.setTextSize(12);
        sub.setTextColor(Color.GRAY);
        row.addView(sub);

        boolean isBoolean = serverValue instanceof Boolean
                || "true".equals(String.valueOf(serverValue))
                || "false".equals(String.valueOf(serverValue));

        if (isBoolean) {
            Switch toggle = new Switch(this);
            toggle.setText(override == null ? "use server value" : "forced");
            boolean current = override != null
                    ? Boolean.parseBoolean(override) : Boolean.parseBoolean(String.valueOf(serverValue));
            toggle.setChecked(current);
            toggle.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
                @Override
                public void onCheckedChanged(CompoundButton b, boolean checked) {
                    FlagOverrides.setOverride(DevMenuActivity.this, name, String.valueOf(checked));
                    toast(name + " = " + checked);
                }
            });
            row.addView(toggle);
        }

        if (override != null) {
            row.addView(button("Reset to server value", new Runnable() {
                @Override
                public void run() {
                    FlagOverrides.clearOverride(DevMenuActivity.this, name);
                    refreshFlags();
                }
            }));
        }
        return row;
    }

    // ---------- small UI helpers ----------

    private String appInfo() {
        try {
            PackageInfo p = getPackageManager().getPackageInfo(getPackageName(), 0);
            long code = Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
            return getPackageName() + "\nversion " + p.versionName + " (" + code + ")"
                    + "\nAndroid " + Build.VERSION.RELEASE + " / API " + Build.VERSION.SDK_INT
                    + "\n" + Build.MANUFACTURER + " " + Build.MODEL;
        } catch (Throwable t) {
            return getPackageName();
        }
    }

    private CharSequence getLabel() {
        try {
            return getPackageManager().getActivityInfo(getComponentName(), 0).loadLabel(getPackageManager());
        } catch (Throwable t) {
            return "Phone Dev Menu";
        }
    }

    private void open(Intent intent) {
        try {
            startActivity(intent);
        } catch (Throwable t) {
            toast("Cannot open: " + t.getClass().getSimpleName());
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private TextView header(String title) {
        TextView t = new TextView(this);
        t.setText(title.toUpperCase());
        t.setTextSize(13);
        t.setPadding(0, dp(20), 0, dp(6));
        t.setTextColor(Color.parseColor("#00B8A9"));
        return t;
    }

    private TextView text(String message) {
        TextView t = new TextView(this);
        t.setText(message);
        t.setTextSize(14);
        t.setPadding(0, dp(4), 0, dp(4));
        return t;
    }

    private Button button(String label, final Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setGravity(Gravity.CENTER);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                action.run();
            }
        });
        return b;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
