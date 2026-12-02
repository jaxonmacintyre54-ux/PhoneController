package com.example.phonecontroller

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 48, 32, 32)
        }

        layout.addView(TextView(this).apply {
            text = "PhoneController"
            textSize = 26f
        })

        layout.addView(TextView(this).apply {
            text = "Starter app installed successfully."
            textSize = 18f
        })

        layout.addView(Button(this).apply {
            text = "Test"
            setOnClickListener {
                text = "App is working!"
            }
        })

        setContentView(layout)
    }
}
