package dev.astra.siri.animation

import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Shared by both drawing paths. Dimensions are pixels. [stem] is the distance
 * from the center to the center of a rounded end. For the sphere it stays zero.
 */
internal class LensMotion(private val island: Boolean) {
    var radius = 0f
        private set
    var stem = 0f
        private set
    var rise = 0f
        private set
    var glass = 1f
        private set
    var beads = 0f
        private set
    var span = 0f
        private set
    var height = 0f
        private set
    var phase = 0f
        private set
    var amplitude = 0f
        private set

    fun update(f: SiriFrame, width: Float, height: Float) {
        if (island) {
            val thinking = ease((f.thinking - .025f) / .935f)
            val entering = 1f - ease((f.reveal - .03f) / .53f)
            val settle = .024f * sin(6.283185f * ease((f.reveal - .39f) / .58f))
            val unit = min(width * .232f, height * .40f)
            rise = unit * (maxOf(.55f * thinking, .66f * entering) - settle * (1f - thinking))
            radius = unit - rise
            stem = unit * (.37f + maxOf(1.11f * thinking, .43f * entering))
            glass = 1f - ease((maxOf(thinking, entering) - .03f) / .72f)
            beads = ease((thinking - .56f) / .42f)
            span = stem + radius
            this.height = radius
            phase = 4.63f * f.seconds + .23f * sin(3.4f * f.seconds)
        } else {
            val t = f.seconds
            val e = sqrt(f.level)
            val k = f.expansion
            val base = min(width * .165f, height * .31f) * (1f + .053f * sin(t * 2.54f) + .016f * e)
            // The shell rushes past the viewer. The ribbon opens more slowly
            // and settles at its own width, independently of the disappearing rim.
            radius = base * (1f + 4.86f * k)
            glass = 1f - ease((k - .24f) / .71f)
            val open = k * (2f - k)
            span = base + (width * .502f - base) * open
            this.height = base + (min(width * .50f, height * .81f) - base) * open
            phase = 1.51f + 4.22f * (t - 1.92f) + 2.31f * (t - 2.86f).coerceAtLeast(0f)
            val launch = (t - 1.86f) * 8.8f
            amplitude = .098f + .086f * e + .093f * exp(-launch * launch)
        }
    }
}
