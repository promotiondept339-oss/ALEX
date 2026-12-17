package com.alex.assistant

/** Teaching topics Alex can turn into guided lessons and practice sessions. */
enum class GuitarLessonTopic {
    TUNING,
    RHYTHM,
    CHORDS,
    FRETBOARD,
    SCALES,
    ARPEGGIOS,
    LEGATO,
    ALTERNATE_PICKING,
    BENDING_AND_VIBRATO,
    PALM_MUTING,
    EAR_TRAINING,
    TONE_AND_EFFECTS
}

enum class GuitarSkillLevel { BEGINNER, DEVELOPING, INTERMEDIATE, ADVANCED }

data class GuitarPracticeStep(
    val title: String,
    val instruction: String,
    val suggestedBpm: Int? = null,
    val repetitions: Int? = null,
    val restSeconds: Int = 20
)

data class GuitarLessonPlan(
    val topic: GuitarLessonTopic,
    val level: GuitarSkillLevel,
    val steps: List<GuitarPracticeStep>,
    val reminder: String = "Keep your hands relaxed. Stop and rest if you feel pain."
)

/**
 * Generates a safe starter exercise plan. This is a teaching-plan model,
 * not an audio analyser, tuner, metronome, or hardware controller.
 */
object AlexGuitarLessonPlanner {
    fun starter(topic: GuitarLessonTopic, level: GuitarSkillLevel): GuitarLessonPlan {
        val steps = when (topic) {
            GuitarLessonTopic.LEGATO -> listOf(
                GuitarPracticeStep("Warm up", "Play slowly on one string with relaxed fretting.", 55, 2),
                GuitarPracticeStep("Hammer-ons", "Pick the first note, then sound the next note with a fretting-hand hammer-on.", 50, 4),
                GuitarPracticeStep("Pull-offs", "Sound two fretted notes, then release the higher finger cleanly to the lower note.", 50, 4),
                GuitarPracticeStep("Connect notes", "Alternate picked notes and legato pairs while keeping every note even.", 45, 3)
            )
            GuitarLessonTopic.ARPEGGIOS -> listOf(
                GuitarPracticeStep("Chord tones", "Learn the root, third and fifth of a simple major or minor triad.", null, 2),
                GuitarPracticeStep("Slow picking", "Play one chord tone at a time with alternate picking and clear separation.", 50, 4),
                GuitarPracticeStep("Ascending and descending", "Play the same arpeggio up and down without rushing.", 45, 4)
            )
            GuitarLessonTopic.ALTERNATE_PICKING -> listOf(
                GuitarPracticeStep("Down-up motion", "Play one note with down-up strokes, using a small relaxed wrist movement.", 55, 3),
                GuitarPracticeStep("One-string pulse", "Keep the pick strokes even and stay with the metronome.", 60, 4),
                GuitarPracticeStep("Two-string change", "Cross strings slowly without changing the rhythm.", 50, 3)
            )
            GuitarLessonTopic.TUNING -> listOf(
                GuitarPracticeStep("Reference notes", "Learn the standard tuning notes from lowest to highest: E A D G B E.", null, 2),
                GuitarPracticeStep("Tune one string", "Use a trusted tuner and adjust one string at a time.", null, 2),
                GuitarPracticeStep("Recheck", "Recheck each string after the others are tuned.", null, 2)
            )
            else -> listOf(
                GuitarPracticeStep("Warm up", "Play a comfortable, easy pattern with relaxed hands.", 55, 2),
                GuitarPracticeStep("Slow practice", "Play a short phrase accurately before increasing speed.", 50, 4),
                GuitarPracticeStep("Review", "Record a short sample and note one thing to improve next time.", null, 1)
            )
        }
        val adjusted = if (level == GuitarSkillLevel.BEGINNER) {
            steps.map { it.copy(suggestedBpm = it.suggestedBpm?.coerceAtMost(55)) }
        } else steps
        return GuitarLessonPlan(topic, level, adjusted)
    }
}
