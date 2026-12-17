package com.alex.assistant

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Offline intermediate electric-guitar lesson hub. Progress is stored locally. */
class GuitarCoachActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("alex_guitar_progress", MODE_PRIVATE) }
    private lateinit var progressText: TextView
    private lateinit var lessonTitle: TextView
    private lateinit var lessonBody: TextView
    private lateinit var completeButton: Button
    private var selectedId = "alternate_picking"

    private data class Lesson(
        val id: String,
        val title: String,
        val topic: GuitarLessonTopic?,
        val objective: String
    )

    private val lessons = listOf(
        Lesson("alternate_picking", "Alternate Picking", GuitarLessonTopic.ALTERNATE_PICKING,
            "Build even down-up strokes, controlled string crossing, and clean accents."),
        Lesson("legato", "Legato Control", GuitarLessonTopic.LEGATO,
            "Develop even hammer-ons and pull-offs without unnecessary tension."),
        Lesson("arpeggios", "Arpeggios & Chord Tones", GuitarLessonTopic.ARPEGGIOS,
            "Connect root, third, and fifth across the fretboard."),
        Lesson("bends", "Bends & Vibrato", GuitarLessonTopic.BENDING_AND_VIBRATO,
            "Aim bends accurately and keep vibrato controlled and musical."),
        Lesson("rhythm", "Rhythm & Timing", GuitarLessonTopic.RHYTHM,
            "Practise subdivisions, accents, rests, and steady time."),
        Lesson("tone", "Tone Lab", GuitarLessonTopic.TONE_AND_EFFECTS,
            "Compare clean, crunch, rhythm, and lead sounds; change one setting at a time.")
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        title = "Alex Guitar Coach"
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(20), dp(18), dp(24))
            setBackgroundColor(0xFFF5F7FB.toInt())
        }
        root.addView(TextView(this).apply {
            text = "ALEX • GUITAR COACH"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(0xFF172554.toInt())
        })
        root.addView(TextView(this).apply {
            text = "INTERMEDIATE • ELECTRIC GUITAR"
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(0, dp(6), 0, dp(14))
            setTextColor(0xFF526078.toInt())
        })
        progressText = TextView(this).apply {
            textSize = 15f
            setTextColor(0xFF172033.toInt())
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        root.addView(progressText)
        root.addView(TextView(this).apply {
            text = "Choose today's lesson"
            textSize = 18f
            setTextColor(0xFF172554.toInt())
            setPadding(0, dp(18), 0, dp(8))
        })
        lessons.forEach { lesson ->
            root.addView(Button(this).apply {
                text = lesson.title
                isAllCaps = false
                setOnClickListener { showLesson(lesson.id) }
            })
        }
        lessonTitle = TextView(this).apply {
            textSize = 21f
            setTextColor(0xFF172554.toInt())
            setPadding(0, dp(18), 0, dp(8))
        }
        lessonBody = TextView(this).apply {
            textSize = 15f
            setTextColor(0xFF263449.toInt())
            setPadding(dp(14), dp(14), dp(14), dp(14))
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        root.addView(lessonTitle)
        root.addView(lessonBody)
        completeButton = Button(this).apply {
            text = "Mark lesson complete"
            isAllCaps = false
            setOnClickListener { markComplete() }
        }
        root.addView(completeButton)
        root.addView(TextView(this).apply {
            text = "TUNER & HARDWARE STATUS\nA microphone tuner, live playing analysis, metronome, Cube Baby control, and GNX 3000 preset transfer are not available in this build. No device connection is assumed.\n\nPRACTICE NOTE\nUse a comfortable tempo, keep your hands relaxed, and stop if anything hurts. Save a clean preset backup before experimenting on external gear."
            textSize = 13f
            setTextColor(0xFF596579.toInt())
            setPadding(0, dp(18), 0, 0)
        })
        setContentView(ScrollView(this).apply { addView(root) })
        refreshProgress()
        showLesson(selectedId)
    }

    private fun showLesson(id: String) {
        selectedId = id
        val lesson = lessons.firstOrNull { it.id == id } ?: lessons.first()
        lessonTitle.text = lesson.title
        val plan = lesson.topic?.let {
            AlexGuitarLessonPlanner.starter(it, GuitarSkillLevel.INTERMEDIATE)
        }
        val details = buildString {
            append(lesson.objective)
            append("\n\n")
            if (plan != null) {
                plan.steps.forEachIndexed { index, step ->
                    append("${index + 1}. ${step.title}\n")
                    append(step.instruction)
                    step.suggestedBpm?.let { append("\nSuggested starting tempo: $it BPM") }
                    step.repetitions?.let { append("\nRounds: $it") }
                    append("\n\n")
                }
            } else {
                append("1. Start with a clean reference tone.\n")
                append("2. Build four sounds: clean, crunch, rhythm, and lead.\n")
                append("3. Adjust gain, EQ, delay, and reverb one at a time.\n")
                append("4. Save each version with a clear name and keep the original preset unchanged.")
            }
            append("Take a short rest between rounds. Accuracy and relaxed technique come before speed.")
        }
        lessonBody.text = details
        completeButton.text = if (isComplete(id)) "Completed ✓ • Mark again" else "Mark lesson complete"
    }

    private fun markComplete() {
        val done = prefs.getStringSet("completed_lessons", emptySet())?.toMutableSet() ?: mutableSetOf()
        if (done.contains(selectedId)) done.remove(selectedId) else done.add(selectedId)
        prefs.edit().putStringSet("completed_lessons", done).apply()
        refreshProgress()
        showLesson(selectedId)
    }

    private fun isComplete(id: String): Boolean =
        prefs.getStringSet("completed_lessons", emptySet())?.contains(id) == true

    private fun refreshProgress() {
        val count = prefs.getStringSet("completed_lessons", emptySet())?.size ?: 0
        progressText.text = "YOUR PROGRESS\n$count of ${lessons.size} core lessons completed"
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
