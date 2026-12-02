package com.example.phonecontroller

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent

class PhoneControlService : AccessibilityService() {

    companion object {
        var instance: PhoneControlService? = null
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    fun tapAt(x: Float, y: Float): Boolean {
        val width = resources.displayMetrics.widthPixels
        val height = resources.displayMetrics.heightPixels

        if (x < 0 || y < 0 || x >= width || y >= height) return false

        val path = Path().apply {
            moveTo(x, y)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 100))
            .build()

        return dispatchGesture(gesture, null, null)
    }

    fun swipe(
        startX: Float,
        startY: Float,
        endX: Float,
        endY: Float,
        duration: Long = 400
    ): Boolean {
        val width = resources.displayMetrics.widthPixels
        val height = resources.displayMetrics.heightPixels

        if (startX !in 0f until width.toFloat() ||
            endX !in 0f until width.toFloat() ||
            startY !in 0f until height.toFloat() ||
            endY !in 0f until height.toFloat()
        ) return false

        if (duration !in 100L..2000L) return false

        val path = Path().apply {
            moveTo(startX, startY)
            lineTo(endX, endY)
        }

        val gesture = GestureDescription.Builder()
            .addStroke(
                GestureDescription.StrokeDescription(path, 0, duration)
            )
            .build()

        return dispatchGesture(gesture, null, null)
    }

    fun testTapCenter(): Boolean {
        return tapAt(
            resources.displayMetrics.widthPixels / 2f,
            resources.displayMetrics.heightPixels / 2f
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }
}
