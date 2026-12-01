package com.rajatxo.icho.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

/**
 * Declared so the accessibility permission can be granted during onboarding.
 * App detection and focus blocking land here later.
 */
class IchoAccessibilityService : AccessibilityService() {
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit
}
