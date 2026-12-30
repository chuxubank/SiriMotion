package dev.astra.siri.animation

import kotlin.math.exp
import kotlin.math.sin

/** Major iPhone visual changes. The same design can ship on multiple iOS releases. */
enum class SiriStyle {
    Microphone, Monochrome, Spectrum, Ribbon, Orb, Edge, Island, Pearl
}

/**
 * A deterministic drawing sample. [seconds] is animation time, [level] is normalized
 * speech energy and [thinking] blends from the listening state (0) to processing (1).
 * [expansion] unfolds the pearl. [reveal] runs the side-key and island entrances.
 */
data class SiriFrame(
    val seconds: Float,
    val level: Float,
    val thinking: Float = 0f,
    val expansion: Float = ease(level * 2.5f),
    val reveal: Float = 1f,
)

/** Keep externally supplied samples safe for both shading and Canvas path math. */
internal fun SiriFrame.bounded(): SiriFrame {
    if (seconds.isFinite() && level in 0f..1f && thinking in 0f..1f &&
        expansion in 0f..1f && reveal in 0f..1f
    ) return this
    return SiriFrame(
        if (seconds.isFinite()) seconds else 0f,
        level.normalized(), thinking.normalized(), expansion.normalized(), reveal.normalized(),
    )
}

internal fun Float.normalized(): Float = if (isFinite()) coerceIn(0f, 1f) else 0f

internal fun ease(x: Float): Float {
    val t = x.normalized()
    return t * t * (3f - 2f * t)
}

/** One question, a short processing pause and a response. No bundled audio. */
internal object DemoSpeech {
    const val PERIOD = 8.4f

    // Peak time, half duration, energy. Staggered syllables keep pauses distinct.
    private val syllables = floatArrayOf(
        0.31f, .21f, .63f,  0.61f, .19f, .82f,  0.85f, .16f, .52f,
        1.24f, .20f, .78f,  1.47f, .16f, .58f,  1.69f, .21f, .95f,
        2.01f, .21f, .46f,  2.26f, .17f, .65f,  2.54f, .23f, .91f,
        2.81f, .20f, .54f,  3.08f, .24f, .79f,
        4.62f, .18f, .56f,  4.86f, .19f, .87f,  5.08f, .17f, .66f,
        5.36f, .23f, .91f,  5.68f, .18f, .56f,  6.09f, .24f, .62f,
        6.38f, .18f, .93f,  6.62f, .16f, .61f,  6.92f, .22f, .76f,
        7.24f, .24f, .91f,  7.51f, .19f, .65f,  7.82f, .20f, .48f,
    )

    fun level(seconds: Float): Float {
        val t = seconds % PERIOD
        var value = 0f
        var i = 0
        while (i < syllables.size) {
            val distance = (t - syllables[i]) / syllables[i + 1]
            val peak = (1f - distance * distance).coerceAtLeast(0f)
            value += peak * peak * syllables[i + 2]
            i += 3
        }
        return (value * (.95f + .05f * sin(57f * t))).normalized()
    }

    fun thinking(seconds: Float): Float {
        val t = seconds % PERIOD
        return ease((t - 3.34f) / .34f) * (1f - ease((t - 4.09f) / .34f))
    }
}

/** Frame-rate independent attack/release filter, shared by real and synthesized input. */
internal class VoiceMotion(
    private var time: Double = 0.0,
    private var energy: Float = 0f,
    private var processing: Float = 0f,
    private var open: Float = 0f,
) {
    // Keep the unattenuated energy, so a restore during processing is lossless.
    fun snapshot() = doubleArrayOf(time, energy.toDouble(), processing.toDouble(), open.toDouble())

    fun current() = SiriFrame(
        time.toFloat(), energy * (1f - processing), processing, open, (time.toFloat() / .54f).normalized(),
    )

    fun step(
        dt: Float,
        speed: Float,
        input: Float?,
        thinking: Boolean?,
        gain: Float,
    ): SiriFrame {
        val elapsed = if (dt.isFinite()) dt.coerceIn(0f, .1f) else 0f
        val delta = elapsed * if (speed.isFinite()) speed.coerceIn(.1f, 3f) else 1f
        time += delta
        val seconds = time.toFloat()
        val target = ((input ?: DemoSpeech.level(seconds)) * gain).normalized()
        val tau = if (target > energy) .035f else .125f
        // A live signal should stay responsive even in slow motion.
        energy += (target - energy) * (1f - exp(-(if (input == null) delta else elapsed) / tau))
        val desired = when {
            thinking == true -> 1f
            thinking == false || input != null -> 0f
            else -> DemoSpeech.thinking(seconds)
        }
        processing += (desired - processing) * (1f - exp(-delta / .065f))
        if (input == null) {
            val cycle = seconds % DemoSpeech.PERIOD
            open = ease((cycle - 1.70f) / .20f) * (1f - ease((cycle - 7.72f) / .54f))
        } else {
            val targetOpen = if (energy > .06f) 1f else 0f
            open += (targetOpen - open) * (1f - exp(-elapsed / .17f))
        }
        return current()
    }

    companion object {
        fun restore(values: DoubleArray) = VoiceMotion(
            values[0], values[1].toFloat(), values[2].toFloat(), values[3].toFloat(),
        )
    }
}
