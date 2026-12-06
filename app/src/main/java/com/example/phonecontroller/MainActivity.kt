
package com.example.phonecontroller

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.graphics.Bitmap
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {

    companion object {
        private const val SCREEN_PERMISSION_REQUEST = 1001
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var preview: ImageView

    private val networkExecutor = Executors.newSingleThreadExecutor()

    private val updatePreview = object : Runnable {
        override fun run() {
            if (::preview.isInitialized) {
                val frame = ScreenCaptureService.latestFrame

                if (frame != null && !frame.isRecycled) {
                    preview.setImageBitmap(frame)
                }
            }

            handler.postDelayed(this, 300)
        }
    }

    private fun numberBox(hintText: String): EditText {
        return EditText(this).apply {
            hint = hintText
            inputType = InputType.TYPE_CLASS_NUMBER
        }
    }

    private fun checkServerConnection() {
        networkExecutor.execute {
            var connection: HttpURLConnection? = null

            val message = try {
                connection = URL(
                    "https://phonecontroller-1.onrender.com/"
                ).openConnection() as HttpURLConnection

                connection.connectTimeout = 30000
                connection.readTimeout = 30000

                if (connection.responseCode == 200) {
                    "Server connected!"
                } else {
                    "Server error: ${connection.responseCode}"
                }
            } catch (e: Exception) {
                "Connection failed: ${e.message}"
            } finally {
                connection?.disconnect()
            }

            runOnUiThread {
                Toast.makeText(
                    this@MainActivity,
                    message,
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun recognizeScreen(output: TextView) {
        val frame = ScreenCaptureService.latestFrame

        if (frame == null || frame.isRecycled) {
            output.text = "No screen available"
            return
        }

        val bitmap = frame.copy(
            Bitmap.Config.ARGB_8888,
            false
        )

        if (bitmap == null) {
            output.text = "Could not copy screen"
            return
        }

        val recognizer = TextRecognition.getClient(
            TextRecognizerOptions.DEFAULT_OPTIONS
        )

        recognizer.process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { result ->
                output.text = result.text.ifBlank {
                    "No text detected"
                }

                bitmap.recycle()
                recognizer.close()
            }
            .addOnFailureListener {
                output.text = "Text recognition failed"

                bitmap.recycle()
                recognizer.close()
            }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24, 24, 24, 24)
        }

        layout.addView(TextView(this).apply {
            text = "PhoneController"
            textSize = 28f
        })

        layout.addView(Button(this).apply {
            text = "Check Server Connection"
            setOnClickListener {
                checkServerConnection()
            }
        })

        layout.addView(TextView(this).apply {
            text = "LIVE SCREEN PREVIEW"
            textSize = 18f
        })

        preview = ImageView(this).apply {
            setBackgroundColor(android.graphics.Color.DKGRAY)
            scaleType = ImageView.ScaleType.FIT_CENTER
            contentDescription = "Live phone screen preview"
        }

        layout.addView(
            preview,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                260
            )
        )

        // Screen text recognition
        val recognizedText = TextView(this).apply {
            text = "Detected screen text will appear here"
            textSize = 14f
        }

        layout.addView(recognizedText)

        layout.addView(Button(this).apply {
            text = "Read Screen Text"
            setOnClickListener {
                recognizeScreen(recognizedText)
            }
        })

        layout.addView(Button(this).apply {
            text = "Start Live Screen Sharing"

            setOnClickListener {
                val manager = getSystemService(
                    Context.MEDIA_PROJECTION_SERVICE
                ) as MediaProjectionManager

                startActivityForResult(
                    manager.createScreenCaptureIntent(),
                    SCREEN_PERMISSION_REQUEST
                )
            }
        })

        layout.addView(Button(this).apply {
            text = "Stop Screen Sharing"

            setOnClickListener {
                stopService(
                    Intent(
                        this@MainActivity,
                        ScreenCaptureService::class.java
                    )
                )

                preview.setImageBitmap(null)

                Toast.makeText(
                    this@MainActivity,
                    "Screen sharing stopped",
                    Toast.LENGTH_SHORT
                ).show()
            }
        })

        layout.addView(Button(this).apply {
            text = "Accessibility Settings"

            setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                )
            }
        })

        layout.addView(TextView(this).apply {
            text = "CUSTOM TAP"
            textSize = 18f
        })

        val tapX = numberBox("Tap X")
        val tapY = numberBox("Tap Y")

        layout.addView(tapX)
        layout.addView(tapY)

        layout.addView(Button(this).apply {
            text = "Tap at Coordinates"

            setOnClickListener {
                val x = tapX.text.toString().toFloatOrNull()
                val y = tapY.text.toString().toFloatOrNull()

                if (x == null || y == null) {
                    Toast.makeText(
                        this@MainActivity,
                        "Enter X and Y",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    val success =
                        PhoneControlService.instance?.tapAt(x, y)
                            ?: false

                    Toast.makeText(
                        this@MainActivity,
                        if (success) "Tap sent!" else "Tap failed",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        })

        layout.addView(TextView(this).apply {
            text = "SWIPE"
            textSize = 18f
        })

        val startX = numberBox("Start X")
        val startY = numberBox("Start Y")
        val endX = numberBox("End X")
        val endY = numberBox("End Y")

        layout.addView(startX)
        layout.addView(startY)
        layout.addView(endX)
        layout.addView(endY)

        layout.addView(Button(this).apply {
            text = "Swipe"

            setOnClickListener {
                val sx = startX.text.toString().toFloatOrNull()
                val sy = startY.text.toString().toFloatOrNull()
                val ex = endX.text.toString().toFloatOrNull()
                val ey = endY.text.toString().toFloatOrNull()

                if (sx == null || sy == null ||
                    ex == null || ey == null
                ) {
                    Toast.makeText(
                        this@MainActivity,
                        "Fill in all four coordinates",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    val success =
                        PhoneControlService.instance?.swipe(
                            sx, sy, ex, ey
                        ) ?: false

                    Toast.makeText(
                        this@MainActivity,
                        if (success) "Swipe sent!" else "Swipe failed",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        })

        val scroll = ScrollView(this)
        scroll.addView(layout)
        setContentView(scroll)
    }

    override fun onResume() {
        super.onResume()
        handler.post(updatePreview)
    }

    override fun onPause() {
        handler.removeCallbacks(updatePreview)
        super.onPause()
    }

    @Deprecated("Deprecated in Android API, retained for compatibility")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == SCREEN_PERMISSION_REQUEST) {
            if (resultCode == RESULT_OK && data != null) {

                val serviceIntent = Intent(
                    this,
                    ScreenCaptureService::class.java
                ).apply {
                    putExtra(
                        ScreenCaptureService.EXTRA_RESULT_CODE,
                        resultCode
                    )

                    putExtra(
                        ScreenCaptureService.EXTRA_DATA,
                        data
                    )
                }

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(serviceIntent)
                } else {
                    startService(serviceIntent)
                }

                Toast.makeText(
                    this,
                    "Screen sharing started",
                    Toast.LENGTH_SHORT
                ).show()

            } else {
                Toast.makeText(
                    this,
                    "Screen sharing permission denied",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}
