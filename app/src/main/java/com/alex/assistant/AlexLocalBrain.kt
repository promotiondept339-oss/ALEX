package com.alex.assistant

import android.content.Context
import android.content.Intent
import android.net.Uri
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Small on-device command router for Alex.
 *
 * This is a deterministic Android command layer, not a generative AI model.
 * It never executes shell commands or reads other apps' private data.
 */
object AlexLocalBrain {
    fun handle(context: Context, phrase: String): String? {
        val text = phrase.trim()
        val lower = text.lowercase(Locale.ROOT)

        return when {
            lower in listOf("what time is it", "time now", "current time") ||
                text.contains("এখন কয়টা", true) ||
                text.contains("সময় বলো", true) -> {
                val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
                "এখন সময় $time।"
            }

            lower == "open google" || text.contains("গুগল খোলো", true) -> {
                open(context, "https://www.google.com/")
                "Google খুলছি।"
            }

            lower == "open youtube" || text.contains("ইউটিউব খোলো", true) -> {
                open(context, "https://www.youtube.com/")
                "YouTube খুলছি।"
            }

            lower == "open gmail" || text.contains("জিমেইল খোলো", true) -> {
                open(context, "https://mail.google.com/")
                "Gmail খুলছি।"
            }

            lower.startsWith("search for ") -> {
                val query = text.substringAfter("search for ").trim()
                if (query.isBlank()) "কী খুঁজব তা বলুন।"
                else {
                    open(context, "https://www.google.com/search?q=${Uri.encode(query)}")
                    "Google-এ খুঁজছি: $query"
                }
            }

            lower.startsWith("search youtube for ") -> {
                val query = text.substringAfter("search youtube for ").trim()
                if (query.isBlank()) "YouTube-এ কী খুঁজব তা বলুন।"
                else {
                    open(context, "https://www.youtube.com/results?search_query=${Uri.encode(query)}")
                    "YouTube-এ খুঁজছি: $query"
                }
            }

            text.startsWith("গুগলে খোঁজো ") -> {
                val query = text.removePrefix("গুগলে খোঁজো ").trim()
                if (query.isBlank()) "কী খুঁজব তা বলুন।"
                else {
                    open(context, "https://www.google.com/search?q=${Uri.encode(query)}")
                    "Google-এ খুঁজছি: $query"
                }
            }

            text.startsWith("ইউটিউবে খোঁজো ") -> {
                val query = text.removePrefix("ইউটিউবে খোঁজো ").trim()
                if (query.isBlank()) "YouTube-এ কী খুঁজব তা বলুন।"
                else {
                    open(context, "https://www.youtube.com/results?search_query=${Uri.encode(query)}")
                    "YouTube-এ খুঁজছি: $query"
                }
            }

            else -> null
        }
    }

    private fun open(context: Context, url: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
