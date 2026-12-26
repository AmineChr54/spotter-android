package com.amine.anvil.ui.session

import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import com.amine.anvil.resumeIntent
import com.amine.anvil.ui.theme.Fire
import com.amine.anvil.ui.theme.Ink

/** A small pill over the other app. Tap it to come back, or leave it and it goes away. Main thread only. */
internal object RestBubble {
    private const val SHOWN_MS = 20_000L
    private val main = Handler(Looper.getMainLooper())
    private var view: LinearLayout? = null

    fun show(context: Context, text: String) {
        hide(context)
        val dp = context.resources.displayMetrics.density
        fun label(value: String, start: Int, end: Int) = TextView(context).apply {
            this.text = value
            textSize = 16f
            setTextColor(Ink.toArgb())
            setPadding((start * dp).toInt(), (14 * dp).toInt(), (end * dp).toInt(), (14 * dp).toInt())
        }
        val pill = LinearLayout(context).apply {
            background = GradientDrawable().apply { setColor(Fire.toArgb()); cornerRadius = 30 * dp }
            addView(label(text, 20, 8).apply {
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setOnClickListener {
                    hide(context)
                    context.startActivity(context.resumeIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                }
            })
            addView(label("✕", 10, 18).apply {
                contentDescription = "Dismiss"
                setOnClickListener { hide(context) }
            })
        }
        val place = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL; y = (90 * dp).toInt() }
        context.getSystemService(WindowManager::class.java).addView(pill, place)
        view = pill
        main.postDelayed({ hide(context) }, SHOWN_MS)
    }

    fun hide(context: Context) {
        main.removeCallbacksAndMessages(null)
        view?.let { context.getSystemService(WindowManager::class.java).removeView(it) }
        view = null
    }
}
