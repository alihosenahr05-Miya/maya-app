package com.maya.app;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.List;

public class MayaService extends AccessibilityService {
    public static MayaService instance;
    public static String lastResult = "";

    @Override
    protected void onServiceConnected() {
        instance = this;
    }

    @Override
    public void onAccessibilityEvent(AccessibilityEvent e) {}

    @Override
    public void onInterrupt() {}

    @Override
    public boolean onUnbind(Intent i) {
        instance = null;
        return super.onUnbind(i);
    }

    void collect(AccessibilityNodeInfo n, StringBuilder sb) {
        if (n == null) return;
        CharSequence t = n.getText();
        CharSequence d = n.getContentDescription();
        if (t != null) sb.append(t).append(" | ");
        if (d != null) sb.append(d).append(" | ");
        for (int i = 0; i < n.getChildCount(); i++) collect(n.getChild(i), sb);
    }

    public boolean clickText(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) {
            lastResult = "স্ক্রিন পড়তে পারিনি (ক্যাপকাট পড়তে দিচ্ছে না)";
            return false;
        }
        List<AccessibilityNodeInfo> list = root.findAccessibilityNodeInfosByText(text);
        for (AccessibilityNodeInfo n : list) {
            AccessibilityNodeInfo c = n;
            while (c != null) {
                if (c.isClickable()) {
                    c.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                    return true;
                }
                c = c.getParent();
            }
        }
        StringBuilder sb = new StringBuilder();
        collect(root, sb);
        String s = sb.toString();
        if (s.length() > 300) s = s.substring(0, 300);
        if (s.length() == 0) s = "কিছুই দেখতে পাইনি";
        lastResult = "স্ক্রিনে পেলাম: " + s;
        return false;
    }
}
