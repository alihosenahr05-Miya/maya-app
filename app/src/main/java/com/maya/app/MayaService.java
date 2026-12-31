package com.maya.app;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.GestureDescription;
import android.content.Intent;
import android.graphics.Path;
import android.graphics.Rect;
import android.os.Bundle;
import android.util.DisplayMetrics;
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

    public String readScreen() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return "স্ক্রিন পড়তে পারিনি";
        StringBuilder sb = new StringBuilder();
        collect(root, sb);
        String s = sb.toString();
        if (s.length() > 600) s = s.substring(0, 600);
        if (s.length() == 0) s = "কিছুই দেখতে পাইনি";
        return s;
    }

    public boolean hasText(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        List<AccessibilityNodeInfo> list = root.findAccessibilityNodeInfosByText(text);
        return list != null && !list.isEmpty();
    }

    boolean tapNode(AccessibilityNodeInfo n) {
        Rect r = new Rect();
        n.getBoundsInScreen(r);
        if (r.isEmpty()) return false;
        Path p = new Path();
        p.moveTo(r.centerX(), r.centerY());
        GestureDescription.StrokeDescription s =
            new GestureDescription.StrokeDescription(p, 0, 80);
        GestureDescription g = new GestureDescription.Builder().addStroke(s).build();
        return dispatchGesture(g, null, null);
    }

    public boolean tapFraction(float fx, float fy) {
        DisplayMetrics m = getResources().getDisplayMetrics();
        Path p = new Path();
        p.moveTo(m.widthPixels * fx, m.heightPixels * fy);
        GestureDescription.StrokeDescription s =
            new GestureDescription.StrokeDescription(p, 0, 80);
        GestureDescription g = new GestureDescription.Builder().addStroke(s).build();
        return dispatchGesture(g, null, null);
    }

    public boolean swipeLeftAt(float fy) {
        DisplayMetrics m = getResources().getDisplayMetrics();
        float y = m.heightPixels * fy;
        Path p = new Path();
        p.moveTo(m.widthPixels * 0.9f, y);
        p.lineTo(m.widthPixels * 0.2f, y);
        GestureDescription.StrokeDescription s =
            new GestureDescription.StrokeDescription(p, 0, 300);
        GestureDescription g = new GestureDescription.Builder().addStroke(s).build();
        return dispatchGesture(g, null, null);
    }

    public boolean clickText(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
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
        if (!list.isEmpty() && tapNode(list.get(0))) return true;
        return false;
    }

    public boolean goBack() {
        return performGlobalAction(GLOBAL_ACTION_BACK);
    }

    public boolean goHome() {
        return performGlobalAction(GLOBAL_ACTION_HOME);
    }

    public boolean swipe(boolean down) {
        DisplayMetrics m = getResources().getDisplayMetrics();
        int x = m.widthPixels / 2;
        int a = (int) (m.heightPixels * 0.7);
        int b = (int) (m.heightPixels * 0.3);
        Path p = new Path();
        if (down) {
            p.moveTo(x, a);
            p.lineTo(x, b);
        } else {
            p.moveTo(x, b);
            p.lineTo(x, a);
        }
        GestureDescription.StrokeDescription s =
            new GestureDescription.StrokeDescription(p, 0, 300);
        GestureDescription g = new GestureDescription.Builder().addStroke(s).build();
        return dispatchGesture(g, null, null);
    }

    public boolean typeText(String text) {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return false;
        AccessibilityNodeInfo f = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT);
        if (f == null) return false;
        Bundle args = new Bundle();
        args.putCharSequence(
            AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text);
        return f.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args);
    }
}
