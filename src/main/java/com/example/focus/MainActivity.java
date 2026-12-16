package com.example.focus;

import android.app.Activity;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ResolveInfo;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class MainActivity extends Activity {
    private SharedPreferences prefs;
    private final Map<String, CheckBox> boxes = new LinkedHashMap<>();
    private EditText minutes;
    private Button start;
    private TextView status;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        prefs = getSharedPreferences("focus", MODE_PRIVATE);

        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(40, 40, 40, 40);
        scroll.addView(root);

        status = new TextView(this);
        status.setTextSize(18);
        root.addView(status);

        Button access = new Button(this);
        access.setText("1. Turn on Accessibility");
        access.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        root.addView(access);

        TextView hint = new TextView(this);
        hint.setText("Open Focus Blocker and switch it on. On Android 13 or newer, first go to Settings > Apps > Focus > menu (3 dots) > Allow restricted settings.");
        root.addView(hint);

        TextView label = new TextView(this);
        label.setText("\n2. Minutes to block (1 to 720)");
        root.addView(label);

        minutes = new EditText(this);
        minutes.setInputType(InputType.TYPE_CLASS_NUMBER);
        minutes.setText("60");
        root.addView(minutes);

        start = new Button(this);
        start.setText("3. Start");
        start.setOnClickListener(v -> begin());
        root.addView(start);

        TextView listLabel = new TextView(this);
        listLabel.setText("\nApps to block");
        root.addView(listLabel);

        Set<String> saved = prefs.getStringSet("apps", Collections.<String>emptySet());
        Intent launcher = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        List<ResolveInfo> found = getPackageManager().queryIntentActivities(launcher, 0);
        Map<String, String> names = new LinkedHashMap<>();
        Map<String, Drawable> icons = new LinkedHashMap<>();
        for (ResolveInfo info : found) {
            String pkg = info.activityInfo.packageName;
            if (!pkg.equals(getPackageName())) {
                names.put(pkg, info.loadLabel(getPackageManager()).toString());
                icons.put(pkg, info.loadIcon(getPackageManager()));
            }
        }
        List<Map.Entry<String, String>> sorted = new ArrayList<>(names.entrySet());
        Collections.sort(sorted, (a, b) -> a.getValue().compareToIgnoreCase(b.getValue()));
        for (Map.Entry<String, String> e : sorted) {
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setPadding(0, 12, 0, 12);

            ImageView icon = new ImageView(this);
            icon.setImageDrawable(icons.get(e.getKey()));
            row.addView(icon, new LinearLayout.LayoutParams(110, 110));

            CheckBox box = new CheckBox(this);
            box.setText(e.getValue());
            box.setTextSize(17);
            box.setPadding(24, 0, 0, 0);
            box.setChecked(saved.contains(e.getKey()));
            row.addView(box, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

            root.addView(row);
            boxes.put(e.getKey(), box);
        }

        setContentView(scroll);
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void begin() {
        int m;
        try {
            m = Integer.parseInt(minutes.getText().toString().trim());
        } catch (Exception e) {
            m = 0;
        }
        if (m < 1 || m > 720) {
            Toast.makeText(this, "Enter minutes from 1 to 720", Toast.LENGTH_SHORT).show();
            return;
        }
        Set<String> chosen = new HashSet<>();
        for (Map.Entry<String, CheckBox> e : boxes.entrySet()) {
            if (e.getValue().isChecked()) chosen.add(e.getKey());
        }
        if (chosen.isEmpty()) {
            Toast.makeText(this, "Pick at least one app", Toast.LENGTH_SHORT).show();
            return;
        }
        prefs.edit()
                .putStringSet("apps", chosen)
                .putLong("end", System.currentTimeMillis() + m * 60000L)
                .apply();
        refresh();
    }

    private void refresh() {
        long left = prefs.getLong("end", 0) - System.currentTimeMillis();
        boolean active = left > 0;
        start.setEnabled(!active);
        minutes.setEnabled(!active);
        for (CheckBox box : boxes.values()) box.setEnabled(!active);

        String enabled = Settings.Secure.getString(getContentResolver(),
                Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        boolean serviceOn = enabled != null && enabled.contains(getPackageName());

        String text = active
                ? "Blocking. " + (left / 60000 + 1) + " min left."
                : "Not blocking right now.";
        text += serviceOn ? "\nAccessibility: ON" : "\nAccessibility: OFF (do step 1)";
        status.setText(text);
    }
}
