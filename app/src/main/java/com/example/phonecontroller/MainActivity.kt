
package com.example.phonecontroller

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Color
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {

    companion object {
        private const val SCREEN_PERMISSION_REQUEST = 1001
        private const val OVERLAY_REQUEST = 1002
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var preview: ImageView
    private val networkExecutor = Executors.newSingleThreadExecutor()

    private var windowManager: WindowManager? = null
    private var floatingPanel: View? = null
    private var floatingText: TextView? = null

    private val updatePreview = object : Runnable {
        override fun run() {
            if (::preview.isInitialized) {
                ScreenCaptureService.latestFrame?.let {
                    if (!it.isRecycled) preview.setImageBitmap(it)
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
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun readScreen(onResult: (String) -> Unit) {
        val frame = ScreenCaptureService.latestFrame

        if (frame == null || frame.isRecycled) {
            onResult("No screen available. Start screen sharing first.")
            return
        }

        val bitmap = try {
            frame.copy(Bitmap.Config.ARGB_8888, false)
        } catch (e: Exception) {
            null
        }

        if (bitmap == null) {
            onResult("Could not copy screen.")
            return
        }

        val recognizer = TextRecognition.getClient(
            TextRecognizerOptions.DEFAULT_OPTIONS
        )

        recognizer.process(InputImage.fromBitmap(bitmap, 0))
            .addOnSuccessListener { result ->
                onResult(result.text.ifBlank { "No text detected." })
                bitmap.recycle()
                recognizer.close()
            }
            .addOnFailureListener {
                onResult("Text recognition failed.")
                bitmap.recycle()
                recognizer.close()
            }
    }

    private fun enableFloatingReader() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            )
            startActivityForResult(intent, OVERLAY_REQUEST)
        } else {
            showFloatingReader()
        }
    }

    private fun showFloatingReader() {
        if (!Settings.canDrawOverlays(this)) return
        if (floatingPanel != null) return

        windowManager = getSystemService(
            Context.WINDOW_SERVICE
        ) as WindowManager

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16, 12, 16, 12)
            setBackgroundColor(Color.rgb(35, 35, 35))
        }

        val heading = TextView(this).apply {
            text = "PhoneController"
            textSize = 16f
            setTextColor(Color.WHITE)
        }

        floatingText = TextView(this).apply {
            text = "Ready. Start screen sharing first."
            textSize = 13f
            setTextColor(Color.WHITE)
            setPadding(0, 8, 0, 8)
        }

        val readButton = Button(this).apply {
            text = "Read current screen"
            setOnClickListener {
                floatingText?.text = "Reading screen..."
                readScreen { result ->
                    floatingText?.text = result
                }
            }
        }

        val closeButton = Button(this).apply {
            text = "Close floating panel"
            setOnClickListener {
                removeFloatingReader()
            }
        }

        panel.addView(heading)
        panel.addView(floatingText)
        panel.addView(readButton)
        panel.addView(closeButton)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            },
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            android.graphics.PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.END
            x = 20
            y = 150
        }

        try {
            windowManager?.addView(panel, params)
            floatingPanel = panel
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Could not show floating panel: ${e.message}",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun removeFloatingReader() {
        try {
            floatingPanel?.let {
                windowManager?.removeView(it)
            }
        } catch (_: Exception) {
        }

        floatingPanel = null
        floatingText = null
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
            setOnClickListener { checkServerConnection() }
        })

        layout.addView(Button(this).apply {
            text = "Enable Floating Screen Reader"
            setOnClickListener { enableFloatingReader() }
        })

        layout.addView(TextView(this).apply {
            text = "LIVE SCREEN PREVIEW"
            textSize = 18f
        })

        preview = ImageView(this).apply {
            setBackgroundColor(Color.DKGRAY)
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

        val recognizedText = TextView(this).apply {
            text = "Detected screen text will appear here"
            textSize = 14f
        }
        layout.addView(recognizedText)

        layout.addView(Button(this).apply {
            text = "Read Screen Text"
            setOnClickListener {
                readScreen { recognizedText.text = it }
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
                    Intent(this@MainActivity, ScreenCaptureService::class.java)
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
                        PhoneControlService.instance?.tapAt(x, y) ?: false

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

                if (sx == null || sy == null || ex == null || ey == null) {
                    Toast.makeText(
                        this@MainActivity,
                        "Fill in all four coordinates",
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    val success = PhoneControlService.instance?.swipe(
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

        if (Settings.canDrawOverlays(this)) {
            showFloatingReader()
        }
    }

    override fun onPause() {
        handler.removeCallbacks(updatePreview)
        super.onPause()
    }

    override fun onDestroy() {
        removeFloatingReader()
        networkExecutor.shutdown()
        super.onDestroy()
    }

    @Deprecated("Deprecated in Android API, retained for compatibility")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == OVERLAY_REQUEST) {
            if (Settings.canDrawOverlays(this)) {
                showFloatingReader()
            } else {
                Toast.makeText(
                    this,
                    "Overlay permission was not enabled",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        if (requestCode == SCREEN_PERMISSION_REQUEST) {
            if (resultCode == RESULT_OK && data != null) {
                val serviceIntent = Intent(
                    this,
                    ScreenCaptureService::class.java
                ).apply {
                    putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, resultCode)
                    putExtra(ScreenCaptureService.EXTRA_DATA, data)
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
