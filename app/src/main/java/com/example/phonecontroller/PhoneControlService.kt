package com.example.phonecontroller

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class PhoneControlService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No automatic actions yet.
    }

    override fun onInterrupt() {
        // Nothing to interrupt yet.
    }
}
