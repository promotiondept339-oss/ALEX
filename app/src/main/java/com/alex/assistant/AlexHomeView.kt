package com.alex.assistant

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.view.Gravity
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/**
 * Alex's redesigned home: dark studio UI, animated blue core, slide-in navigation,
 * and clear module entry points. Actions are delegated to MainActivity.
 */
class AlexHomeView(
    context: Context,
    private val onAction: (String) -> Unit
) : FrameLayout(context) {
    private val panel: LinearLayout
    private val menu: LinearLayout
    lateinit var statusView: TextView
        private set
    lateinit var outputView: TextView
        private set
    private var menuOpen = false

    init {
        setBackgroundColor(0xFF070D1A.toInt())
        val content = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(18), dp(20), dp(24))
        }
        val top = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val menuButton = makeButton("☰", true)
        menuButton.setOnClickListener { toggleMenu() }
        top.addView(menuButton, LinearLayout.LayoutParams(dp(52), dp(48)))
        val brand = TextView(context).apply {
            text = "A L E X"
            textSize = 20f
            letterSpacing = 0.18f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setTextColor(0xFFEAF4FF.toInt())
            gravity = Gravity.CENTER
        }
        top.addView(brand, LinearLayout.LayoutParams(0, dp(48), 1f))
        val profile = makeButton("◉", true)
        profile.setOnClickListener { onAction("privacy") }
        top.addView(profile, LinearLayout.LayoutParams(dp(52), dp(48)))
        content.addView(top)

        content.addView(TextView(context).apply {
            text = "YOUR PERSONAL AI COMPANION"
            textSize = 10f
            letterSpacing = 0.20f
            gravity = Gravity.CENTER
            setTextColor(0xFF7895B8.toInt())
            setPadding(0, dp(24), 0, 0)
        })

        val core = LivingCore(context)
        content.addView(core, LinearLayout.LayoutParams(-1, dp(218)))

        content.addView(TextView(context).apply {
            text = "I'm Alex."
            textSize = 28f
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
            setTextColor(0xFFF4F8FF.toInt())
        })
        content.addView(TextView(context).apply {
            text = "Ready when you are  ·  প্রস্তুত আছি"
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(0xFF91A7C4.toInt())
            setPadding(0, dp(5), 0, dp(18))
        })

        statusView = TextView(context).apply {
            text = "● VOICE STARTING…"
            textSize = 10f
            gravity = Gravity.CENTER
            setTextColor(0xFF72CFFF.toInt())
            setPadding(0, 0, 0, dp(10))
        }
        content.addView(statusView)
        outputView = TextView(context).apply {
            text = "হ্যালো! আমি Alex. আপনার নির্দেশের অপেক্ষায় আছি।"
            textSize = 14f
            setTextColor(0xFFD7E6F8.toInt())
            setPadding(dp(14), dp(14), dp(14), dp(14))
            background = rounded(0xFF101C2D.toInt(), 14)
        }
        content.addView(outputView, LinearLayout.LayoutParams(-1, dp(78)))

        val speak = makeButton("🎙   TAP TO SPEAK / আবার চেষ্টা করুন", false)
        speak.setOnClickListener { onAction("speak") }
        content.addView(speak, LinearLayout.LayoutParams(-1, dp(50)))
        content.addView(TextView(context).apply {
            text = "HANDS-FREE VOICE • অ্যাপ খোলা থাকলে স্বয়ংক্রিয়ভাবে শুনবে"
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(0xFF72CFFF.toInt())
            setPadding(dp(8), dp(8), dp(8), dp(8))
        }, LinearLayout.LayoutParams(-1, dp(36)))
        val voiceTest = makeButton("🔊   TEST ALEX VOICE", true)
        voiceTest.setOnClickListener { onAction("testvoice") }
        content.addView(voiceTest, LinearLayout.LayoutParams(-1, dp(44)))
        val stop = makeButton("■   EMERGENCY STOP", true)
        stop.setOnClickListener { onAction("stop") }
        val stopParams = LinearLayout.LayoutParams(-1, dp(46))
        stopParams.topMargin = dp(8)
        content.addView(stop, stopParams)

        content.addView(sectionTitle("ALEX MODULES"))
        val modules = listOf(
            listOf("🌐", "Browser & Research", "research"),
            listOf("🎧", "Music Player", "music"),
            listOf("🎸", "Guitar Studio", "guitar"),
            listOf("🎚", "Tube Amp", "amp"),
            listOf("🎧", "Stem Studio", "stems"),
            listOf("📱", "Phone Assistant", "phone"),
            listOf("🧠", "Private Memory", "memory"),
            listOf("🛡", "Privacy & Security", "privacy"),
            listOf("⚙", "Settings", "settings")
        )
        modules.chunked(2).forEach { pair ->
            val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEach { item ->
                val tile = TextView(context).apply {
                    text = "${item[0]}   ${item[1]}"
                    textSize = 13f
                    typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                    setTextColor(0xFFE2ECFA.toInt())
                    gravity = Gravity.CENTER_VERTICAL
                    setPadding(dp(13), dp(12), dp(8), dp(12))
                    background = rounded(0xFF111E32.toInt(), 16)
                    setOnClickListener { onAction(item[2]) }
                }
                val lp = LinearLayout.LayoutParams(0, dp(58), 1f)
                lp.setMargins(dp(3), dp(4), dp(3), dp(4))
                row.addView(tile, lp)
            }
            if (pair.size == 1) row.addView(View(context), LinearLayout.LayoutParams(0, dp(58), 1f))
            content.addView(row)
        }

        content.addView(TextView(context).apply {
            text = "ALEX  •  PRIVATE BY DESIGN\\nHands-free voice while app is open. External actions require your approval."
            textSize = 10f
            gravity = Gravity.CENTER
            setTextColor(0xFF647A98.toInt())
            setPadding(0, dp(20), 0, 0)
        })

        val scroll = ScrollView(context).apply {
            isFillViewport = true
            addView(content)
        }
        addView(scroll, LayoutParams(-1, -1))

        menu = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(26), dp(18), dp(18))
            background = rounded(0xFF101D31.toInt(), 0)
            elevation = dp(16).toFloat()
            visibility = View.GONE
        }
        menu.addView(TextView(context).apply {
            text = "ALEX MENU"
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(0xFFECF5FF.toInt())
            setPadding(0, 0, 0, dp(18))
        })
        listOf(
            "Home" to "home", "Browser & Research" to "research",
            "Music Player" to "music", "Guitar Studio" to "guitar", "Tube Amp" to "amp",
            "Stem Studio" to "stems", "Phone Assistant" to "phone",
            "Memory" to "memory", "Privacy" to "privacy",
            "Settings" to "settings", "Close menu" to "close"
        ).forEach { entry ->
            val b = makeButton(entry.first, true)
            val lp = LinearLayout.LayoutParams(-1, dp(48))
            lp.bottomMargin = dp(6)
            menu.addView(b, lp)
            b.setOnClickListener {
                toggleMenu()
                if (entry.second != "close" && entry.second != "home") onAction(entry.second)
            }
        }
        addView(menu, LayoutParams(dp(292), -1, Gravity.START))
        menu.translationX = -dp(300).toFloat()
        panel = content
    }

    private fun toggleMenu() {
        menuOpen = !menuOpen
        if (menuOpen) {
            menu.visibility = View.VISIBLE
            menu.animate().translationX(0f).setDuration(220).start()
        } else {
            menu.animate().translationX(-dp(300).toFloat()).setDuration(200)
                .withEndAction { menu.visibility = View.GONE }.start()
        }
    }

    private fun sectionTitle(value: String) = TextView(context).apply {
        text = value
        textSize = 10f
        letterSpacing = 0.18f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(0xFF7895B8.toInt())
        setPadding(dp(3), dp(24), 0, dp(7))
    }

    private fun makeButton(value: String, secondary: Boolean): Button = Button(context).apply {
        text = value
        textSize = if (secondary) 12f else 14f
        isAllCaps = false
        setTextColor(if (secondary) 0xFFBFD7F5.toInt() else 0xFF061426.toInt())
        background = rounded(if (secondary) 0xFF172943.toInt() else 0xFF66C9FF.toInt(), 16)
        stateListAnimator = null
    }

    private fun rounded(color: Int, radius: Int) = android.graphics.drawable.GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        setStroke(dp(1), 0xFF294566.toInt())
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private class LivingCore(context: Context) : View(context) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        private var phase = 0f
        private val animator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 2400
            repeatCount = ValueAnimator.INFINITE
            interpolator = AccelerateDecelerateInterpolator()
            addUpdateListener {
                phase = it.animatedValue as Float
                invalidate()
            }
        }

        init { animator.start() }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            val cx = width / 2f
            val cy = height / 2f
            val pulse = 0.5f + 0.5f * kotlin.math.sin(phase * Math.PI * 2).toFloat()
            val maxR = minOf(width, height) * 0.38f
            for (i in 5 downTo 1) {
                paint.style = Paint.Style.STROKE
                paint.strokeWidth = dp(1).toFloat()
                paint.color = when (i) {
                    5 -> 0x183CB8FF
                    4 -> 0x244CCBFF
                    3 -> 0x3658CFFF
                    2 -> 0x5268DFFF
                    else -> 0x8878E8FF.toInt()
                }
                val r = maxR * (i / 5f) * (0.92f + pulse * 0.08f)
                canvas.drawCircle(cx, cy, r, paint)
            }
            paint.style = Paint.Style.FILL
            paint.color = 0x243ABFFF
            canvas.drawCircle(cx, cy, maxR * (0.66f + pulse * 0.08f), paint)
            paint.color = 0xFF2C8DFF.toInt()
            paint.setShadowLayer(dp(24).toFloat(), 0f, 0f, 0xFF168DFF.toInt())
            canvas.drawCircle(cx, cy, maxR * 0.42f, paint)
            paint.clearShadowLayer()
            paint.color = 0xFFBCEBFF.toInt()
            canvas.drawCircle(cx, cy, maxR * 0.22f, paint)
            paint.color = 0xFFFFFFFF.toInt()
            canvas.drawCircle(cx - maxR * 0.07f, cy - maxR * 0.08f, maxR * 0.07f, paint)
        }

        private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

        override fun onDetachedFromWindow() {
            animator.cancel()
            super.onDetachedFromWindow()
        }
    }
}
