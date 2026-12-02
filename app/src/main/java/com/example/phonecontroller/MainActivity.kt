package com.example.phonecontroller

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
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

        layout.addView(Button(this).apply {
            text = "Open Accessibility Settings"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        })

        val xInput = EditText(this).apply {
            hint = "X coordinate"
            inputType = 2
        }
        layout.addView(xInput)

        val yInput = EditText(this).apply {
            hint = "Y coordinate"
            inputType = 2
        }
        layout.addView(yInput)

        layout.addView(Button(this).apply {
            text = "Tap at Coordinates"
            setOnClickListener {
                val x = xInput.text.toString().toFloatOrNull()
                val y = yInput.text.toString().toFloatOrNull()

                if (x == null || y == null) {
                    Toast.makeText(
                        this@MainActivity,
                        "Enter valid X and Y numbers",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    val service = PhoneControlService.instance
                    val success = service?.tapAt(x, y) ?: false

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
