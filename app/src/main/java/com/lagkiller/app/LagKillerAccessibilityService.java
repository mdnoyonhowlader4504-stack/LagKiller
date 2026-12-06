package com.lagkiller.app;

import android.accessibilityservice.AccessibilityService;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.Arrays;
import java.util.List;

public class LagKillerAccessibilityService extends AccessibilityService {
    public static volatile boolean isAutoForceStopping = false;

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (!isAutoForceStopping) return;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null) return;

        List<String> stopTexts = Arrays.asList("Force stop", "FORCE STOP", "জোরপূর্বক বন্ধ করুন", "বন্ধ করুন");
        List<String> okTexts = Arrays.asList("OK", "Ok", "Force stop", "FORCE STOP", "ঠিক আছে");

        for (String text : stopTexts) {
            List<AccessibilityNodeInfo> nodes = root.findAccessibilityNodeInfosByText(text);
            if (nodes != null) {
                for (AccessibilityNodeInfo node : nodes) {
                    if (node.isEnabled() && node.isClickable()) {
                        node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                        return;
                    } else if (node.getParent() != null && node.getParent().isEnabled() && node.getParent().isClickable()) {
                        node.getParent().performAction(AccessibilityNodeInfo.ACTION_CLICK);
                        return;
                    }
                }
            }
        }

        for (String ok : okTexts) {
            List<AccessibilityNodeInfo> okNodes = root.findAccessibilityNodeInfosByText(ok);
            if (okNodes != null) {
                for (AccessibilityNodeInfo node : okNodes) {
                    if (node.isEnabled() && node.isClickable()) {
                        node.performAction(AccessibilityNodeInfo.ACTION_CLICK);
                        isAutoForceStopping = false;
                        performGlobalAction(GLOBAL_ACTION_BACK);
                        return;
                    }
                }
            }
        }
    }

    @Override
    public void onInterrupt() {
        isAutoForceStopping = false;
    }
}
