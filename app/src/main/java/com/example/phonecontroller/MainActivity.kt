package com.example.phonecontroller

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
        }

        layout.addView(TextView(this).apply {
            text = "PhoneController"
            textSize = 28f
        })

        layout.addView(TextView(this).apply {
            text = "Phone control setup"
            textSize = 18f
        })

        layout.addView(Button(this).apply {
            text = "Open Accessibility Settings"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        })

        layout.addView(Button(this).apply {
            text = "Test Tap Center"
            setOnClickListener {
                val service = PhoneControlService.instance

                if (service == null) {
                    Toast.makeText(
                        this@MainActivity,
                        "Accessibility service is not connected",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    val success = service.testTapCenter()
                    Toast.makeText(
                        this@MainActivity,
                        if (success) "Tap sent!" else "Tap failed",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        })

        setContentView(layout)
    }
}
