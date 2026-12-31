package dev.astra.siri.animation

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The orb tumbles in place. Moving its silhouette, focal point and projected
 * facets in lockstep would make it look like a flat, spinning wheel. The poses
 * describe one orbit of the light, independently of the speech envelope.
 *
 * Interpolate once per frame. Both the runtime shader and Canvas consume the
 * same pose, including the direction that each sheet turns when seen edge on.
 */
internal class OrbMotion {
    val lights = FloatArray(12)
    val rose = FloatArray(4)
    val mint = FloatArray(4)
    val azure = FloatArray(4)
    val focus = FloatArray(4)
    var scale = 0f
        private set

    fun update(f: SiriFrame) {
        val t = f.seconds
        val energy = sqrt(f.level)
        val remaining = 1f - (f.reveal / .62f).normalized()
        val enter = 1f - remaining * remaining * remaining
        scale = (.303f + .084f * energy + .006f * sin(3.1f * t) - .014f * f.thinking) * enter
        val phase = (t % PERIOD + PERIOD) % PERIOD * (poses.size / PERIOD)
        val i = phase.toInt().coerceAtMost(poses.lastIndex)
        val u = phase - i
        val a = poses[(i + poses.lastIndex) % poses.size]
        val b = poses[i]
        val c = poses[(i + 1) % poses.size]
        val d = poses[(i + 2) % poses.size]
        fun sample(index: Int): Float {
            val p = c[index] - a[index]
            val q = d[index] - b[index]
            val delta = c[index] - b[index]
            return b[index] + .5f * u * (p + u * (6f * delta - 2f * p - q +
                u * (p + q - 4f * delta)))
        }
        fun facet(out: FloatArray, offset: Int, bow: Float) {
            val angle = sample(offset) * (PI.toFloat() / 180f) + .10f * sin(2.2f * t + offset)
            out[0] = cos(angle)
            out[1] = sin(angle)
            out[2] = sample(offset + 1).coerceIn(.055f, .75f)
            out[3] = bow + .13f * sin(3.7f * t + offset)
        }
        focus[0] = sample(0)
        focus[1] = sample(1)
        focus[2] = sample(2) * (.78f + .24f * energy) * (1f - .21f * f.thinking)
        focus[3] = scale
        facet(rose, 3, -.12f + .23f * cos(3.1f * t))
        facet(mint, 5, -.09f - .24f * cos(3.3f * t))
        facet(azure, 7, -.08f)
        for (j in lights.indices) lights[j] = sample(j + 9).normalized()
    }

    companion object {
        const val PERIOD = 3.6f

        // Focus x, y and power. Each pair is the tilt in degrees and projected
        // half-width of a sheet. The last four values light the N/E/S/W rim.
        private fun pose(
            x: Float, y: Float, power: Float,
            r: Int, rw: Float, g: Int, gw: Float, b: Int, bw: Float,
            north: Int, east: Int, south: Int, west: Int,
        ) = floatArrayOf(
            x, y, power, r.toFloat(), rw, g.toFloat(), gw, b.toFloat(), bw,
            *intArrayOf(north, east, south, west).flatMap { rgb ->
                listOf((rgb shr 16) / 255f, (rgb shr 8 and 255) / 255f, (rgb and 255) / 255f)
            }.toFloatArray(),
        )

        private val poses = arrayOf(
            pose(-.04f,   0f, .67f,  23, .58f, -82, .51f,   9, .29f, 0x404473, 0x492f50, 0x146b7b, 0x582c39),
            pose( .03f, .12f, .86f,  14, .60f, -78, .42f,  -8, .15f, 0x392649, 0x784e79, 0x64d1cf, 0x671627),
            pose( .16f, .21f, 1.1f,  17, .60f, -60, .39f,  37, .37f, 0x164777, 0x649ba8, 0xf5aea6, 0x8a273f),
            pose( .19f, .15f, .81f,  78, .35f, -67, .28f, -14, .23f, 0x052d58, 0x66ae81, 0xb65b54, 0x672d51),
            pose( .12f, .02f, .87f, 96, .38f, -45, .46f, -43, .45f, 0x03e6ee, 0x70acba, 0x612338, 0x07898e),
            pose(-.04f, .01f, .78f, 132, .32f, -26, .39f, -18, .53f, 0x3be2e9, 0x404f9b, 0x68497b, 0x4994b8),
            pose( .06f, .08f, .92f, 132, .22f,  12, .33f,  -6, .45f, 0x17daf2, 0x256ada, 0x7a94f2, 0x040112),
            pose( .22f, .05f, 1.1f, 150, .19f,  32, .30f,   7, .47f, 0x22e7ff, 0x3199ff, 0x995cc1, 0x189958),
            pose( .18f,-.15f, .96f, 157, .39f,  71, .28f, -36, .50f, 0x7496dc, 0xa15a90, 0x15222f, 0x076886),
            pose(-.17f,-.24f, 1.2f, 138, .45f,  38, .55f, -49, .17f, 0xf6d0e2, 0x9c0d34, 0x13716e, 0x67fbff),
            pose(-.11f,-.02f, .86f,  94, .37f, -30, .18f, -23, .30f, 0x095492, 0x051224, 0x03c8eb, 0xcc719d),
            pose( .02f, .05f, .70f,  54, .31f, -75, .27f,  33, .40f, 0x0d1441, 0x1b794e, 0x527abe, 0x7b2942),
        )
    }
}
