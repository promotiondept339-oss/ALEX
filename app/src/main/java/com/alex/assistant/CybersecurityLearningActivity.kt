package com.alex.assistant

import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.fragment.app.FragmentActivity

/** Defensive, beginner-friendly cybersecurity lessons. No network scanning or credential collection. */
class CybersecurityLearningActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(16), dp(18), dp(20))
            setBackgroundColor(0xFF07111F.toInt())
        }
        root.addView(TextView(this).apply {
            text = "ALEX • CYBER SAFETY LAB"
            textSize = 19f
            setTextColor(0xFFEAF4FF.toInt())
            gravity = Gravity.CENTER_VERTICAL
        })
        root.addView(TextView(this).apply {
            text = "Learn to protect your own accounts and devices. This module is educational and does not scan or access other systems."
            textSize = 13f
            setTextColor(0xFF9CB2CE.toInt())
            setPadding(0, dp(8), 0, dp(14))
        })
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val lessons = listOf(
            "1. Account protection" to "Use a unique passphrase for every important account. Turn on multi-factor authentication. Never share passwords, PINs or one-time codes.",
            "2. Phishing awareness" to "Pause before opening unexpected links or attachments. Check the sender and domain carefully. Contact the organisation through its official app or website.",
            "3. Phone privacy" to "Review app permissions in Android Settings. Remove permissions an app does not need. Keep Android and apps updated; install apps from trusted sources.",
            "4. Safe Wi-Fi habits" to "Avoid entering sensitive information on unknown networks. Use HTTPS websites and turn off automatic joining of networks you do not recognise.",
            "5. Backups and recovery" to "Keep a second copy of important files in a trusted backup location. Protect recovery codes and store them separately from your phone.",
            "6. Ethical testing" to "Only test systems you own or have explicit written permission to assess. Practise in intentionally designed training labs, never on public networks or someone else's device."
        )
        lessons.forEach { (heading, body) ->
            content.addView(TextView(this).apply {
                text = "$heading\n$body"
                textSize = 14f
                setTextColor(0xFFDCE9F8.toInt())
                setPadding(dp(14), dp(12), dp(14), dp(12))
                background = android.graphics.drawable.GradientDrawable().apply {
                    setColor(0xFF142943.toInt())
                    cornerRadius = dp(14).toFloat()
                }
            }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(9) })
        }
        val quiz = Button(this).apply {
            text = "Quick safety check"
            isAllCaps = false
            setOnClickListener {
                AlertDialog.Builder(this@CybersecurityLearningActivity)
                    .setTitle("A safe testing rule")
                    .setMessage("You find an unfamiliar Wi-Fi network. Should you scan it to learn more?\n\nCorrect answer: No. Only test networks and devices you own or have clear permission to assess.")
                    .setPositiveButton("Understood", null)
                    .show()
            }
        }
        content.addView(quiz)
        root.addView(ScrollView(this).apply { addView(content) }, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply {
            text = "Close"
            isAllCaps = false
            setOnClickListener { finish() }
        })
        setContentView(root)
    }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}