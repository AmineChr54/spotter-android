package com.amine.anvil.ui.session

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.text.TextUtils
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.animation.DecelerateInterpolator
import android.view.animation.LinearInterpolator
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.graphics.toArgb
import com.amine.anvil.R
import com.amine.anvil.resumeIntent
import com.amine.anvil.ui.theme.Ink
import com.amine.anvil.ui.theme.Paper
import kotlin.math.abs
import kotlin.math.min

/**
 * A banner across the top of the other app. Tap it to come back, swipe it up or leave
 * it and it goes away. Plain views, because Compose needs an activity. Main thread only.
 */
internal object RestBanner {
    private const val SHOWN_MS = 20_000L
    private val main = Handler(Looper.getMainLooper())
    private var view: View? = null

    @SuppressLint("ClickableViewAccessibility") // The card also has a normal click listener.
    fun show(context: Context, title: String, detail: String) {
        hide(context)
        val density = context.resources.displayMetrics.density
        fun dp(value: Number) = (value.toFloat() * density).toInt()
        val font = Typeface.create(context.resources.getFont(R.font.dm), Typeface.NORMAL)
        fun line(value: String, size: Float, color: Int, bold: Boolean = false) = TextView(context).apply {
            text = value
            textSize = size
            setTextColor(color)
            typeface = font
            if (bold) fontVariationSettings = "'wght' 720"
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
            includeFontPadding = false
        }
        val lavender = 0xFFD9C8FF.toInt()

        val icon = ImageView(context).apply {
            background = GradientDrawable().apply { setColor(Ink.toArgb()); cornerRadius = dp(18).toFloat() }
            setImageResource(R.drawable.mark)
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        val words = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(line("REST IS UP", 12f, lavender, bold = true).apply { letterSpacing = .08f })
            addView(line(title, 21f, Paper.toArgb(), bold = true).apply { setPadding(0, dp(5), 0, dp(5)) })
            addView(line(detail, 16f, lavender))
        }
        val close = line("✕", 18f, Paper.toArgb()).apply {
            gravity = Gravity.CENTER
            contentDescription = "Dismiss"
            setOnClickListener { hide(context) }
        }
        val time = View(context).apply {
            background = GradientDrawable().apply { setColor(lavender); cornerRadius = dp(2).toFloat() }
            pivotX = 0f
        }
        val card = FrameLayout(context).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF7650D8.toInt(), 0xFF4A2F9C.toInt(), 0xFF2A1D57.toInt())).apply {
                cornerRadius = dp(28).toFloat()
                setStroke(dp(1), Color.argb(70, 255, 255, 255))
            }
            elevation = dp(8).toFloat()
            clipToOutline = true
            addView(LinearLayout(context).apply {
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(16), dp(20), dp(6), dp(22))
                addView(icon, LinearLayout.LayoutParams(dp(56), dp(56)))
                addView(words, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = dp(14) })
                addView(close, LinearLayout.LayoutParams(dp(48), dp(48)))
            })
            addView(time, FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, dp(4), Gravity.BOTTOM).apply {
                setMargins(dp(24), 0, dp(24), dp(9))
            })
            contentDescription = "Rest is up. $title, $detail. Open Spotter"
            setOnClickListener {
                hide(context)
                context.startActivity(context.resumeIntent().addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
            var from = 0f
            setOnTouchListener { card, event ->
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> from = event.rawY
                    MotionEvent.ACTION_MOVE -> card.translationY = min(0f, event.rawY - from)
                    MotionEvent.ACTION_UP -> when {
                        event.rawY - from < -dp(28) -> leave(context)
                        abs(event.rawY - from) < dp(12) -> { card.translationY = 0f; card.performClick() }
                        else -> card.animate().translationY(0f)
                    }
                    MotionEvent.ACTION_CANCEL -> card.animate().translationY(0f)
                }
                true
            }
        }
        // The window is a little larger than the card, so the shadow is not cut off.
        val frame = FrameLayout(context).apply {
            setPadding(dp(8), dp(6), dp(8), dp(18))
            clipToPadding = false
            addView(card)
        }
        val place = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT,
        ).apply { gravity = Gravity.TOP }
        context.getSystemService(WindowManager::class.java).addView(frame, place)
        view = frame
        card.translationY = -dp(150).toFloat()
        card.animate().translationY(0f).setDuration(380).setInterpolator(DecelerateInterpolator(2f))
        time.animate().scaleX(0f).setDuration(SHOWN_MS).setInterpolator(LinearInterpolator())
        main.postDelayed({ leave(context) }, SHOWN_MS)
    }

    /** Slides out, then goes. */
    private fun leave(context: Context) {
        val card = (view as? FrameLayout)?.getChildAt(0) ?: return
        card.animate().translationY(-card.height * 1.3f).setDuration(220)
        main.removeCallbacksAndMessages(null)
        main.postDelayed({ hide(context) }, 230)
    }

    fun hide(context: Context) {
        main.removeCallbacksAndMessages(null)
        view?.let { context.getSystemService(WindowManager::class.java).removeView(it) }
        view = null
    }
}
