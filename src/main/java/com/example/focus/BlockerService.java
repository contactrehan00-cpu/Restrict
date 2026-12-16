package com.example.focus;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

import java.util.Collections;

public class BlockerService extends AccessibilityService {

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getPackageName() == null) return;
        SharedPreferences prefs = getSharedPreferences("focus", MODE_PRIVATE);
        if (System.currentTimeMillis() >= prefs.getLong("end", 0)) return;
        String pkg = event.getPackageName().toString();
        if (prefs.getStringSet("apps", Collections.<String>emptySet()).contains(pkg)) {
            performGlobalAction(GLOBAL_ACTION_HOME);
            Toast.makeText(this, "Blocked by Focus", Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onInterrupt() {}
}
