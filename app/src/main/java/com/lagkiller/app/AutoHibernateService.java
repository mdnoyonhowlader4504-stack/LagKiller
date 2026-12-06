package com.lagkiller.app;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;

public class AutoHibernateService extends AccessibilityService {
    public static volatile boolean isHibernating = false;
    public static final List<String> targetQueue = new ArrayList<>();
    public static volatile int killedCount = 0;
    private static long lastActionTime = 0;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (!isHibernating) return;
        long now = System.currentTimeMillis();
        if (now - lastActionTime < 220) return;

        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        String[] stopTexts = {"Force stop", "FORCE STOP", "Force Stop", "জোর করে থামান"};
        String[] okTexts = {"OK", "Force stop", "FORCE STOP", "ঠিক আছে"};

        if (clickNodeByText(root, okTexts, true)) {
            lastActionTime = now;
            killedCount++;
            performGlobalAction(GLOBAL_ACTION_BACK);
            return;
        }

        if (clickNodeByText(root, stopTexts, false)) {
            lastActionTime = now;
        } else {
            lastActionTime = now;
            performGlobalAction(GLOBAL_ACTION_BACK);
        }
    }

    private boolean clickNodeByText(AccessibilityNodeInfo root, String[] labels, boolean dialogOnly) {
        for (String text : labels) {
            List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(text);
            if (nodes != null) {
                for (AccessibilityNodeInfo node : nodes) {
                    if (node == null) continue;
                    AccessibilityNodeInfo clickable = node;
                    while (clickable != null && !clickable.isClickable()) {
                        clickable = clickable.getParent();
                    }
                    if (clickable != null && clickable.isEnabled()) {
                        String cls = clickable.getClassName() != null ? clickable.getClassName().toString() : "";
                        if (!dialogOnly || cls.contains("Button")) {
                            clickable.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    @Override
    public void onInterrupt() {
        isHibernating = false;
    }
}
