package dev.astra.siri.animation

import kotlin.math.PI
import kotlin.math.abs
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
    var lightTime = 0f
        private set
    var phase = 0f
        private set
    var reply = 0f
        private set
    var discOpacity = 0f
        private set
    var sheetScale = 1f
        private set
    var shellLight = 1f
        private set
    val discs = Array(6) { Disc() }

    fun update(f: SiriFrame, reducedMotion: Boolean = false) {
        // Slow the moving reflections and the pose cycle together. The entrance,
        // speech envelope and transition clock stay in real time.
        val seconds = if (reducedMotion) 1.5f else f.seconds
        lightTime = seconds * (3.6f / PERIOD)
        val t = lightTime
        val energy = sqrt(f.level)
        val remaining = if (reducedMotion) 0f else 1f - (f.reveal / .62f).normalized()
        val enter = 1f - remaining * remaining * remaining
        val waiting = f.thinking
        reply = minOf(1f - waiting, f.responding)
        val compact = ease(waiting + reply)
        val fold = ease((waiting - .11f) / .86f)
        discOpacity = ease((waiting - .31f) / .51f)
        // When the six discs overlap they briefly light the core, even before
        // the first syllable. Derive it from state overlap so seeking is exact.
        val joining = if (reducedMotion) 0f else ease((reply - .14f) / .68f) * ease(waiting / .25f)
        sheetScale = 1f - .57f * fold - (.24f - .13f * energy) * reply + .10f * joining
        shellLight = (1f - (.75f - .38f * energy) * reply + .24f * joining).normalized()
        val listeningRadius = .298f + (if (reducedMotion) .018f else .085f) * energy + .005f * sin(3.1f * t)
        val compactRadius = .214f + .014f * energy * reply
        val pulse = if (fold > 0f) updateDiscs(seconds, fold, reducedMotion) else 0f
        scale = (listeningRadius + compact * (compactRadius - listeningRadius) + .063f * pulse * fold) * enter
        phase = ((seconds % PERIOD + PERIOD) % PERIOD) / PERIOD
        val pose = phase * poses.size
        val i = pose.toInt().coerceAtMost(poses.lastIndex)
        val u = pose - i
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
        val offset = 1f - .94f * fold - .58f * reply
        focus[0] = sample(0) * offset
        focus[1] = sample(1) * offset
        // The small speaking orb articulates syllables through the core.
        val listeningPower = sample(2) * (.75f + .22f * energy)
        val core = listeningPower + reply * (.45f + .76f * energy - listeningPower)
        focus[2] = (core + .32f * fold + .72f * joining).coerceAtMost(1.45f)
        focus[3] = scale
        facet(rose, 3, -.12f + .23f * cos(3.1f * t))
        facet(mint, 5, -.09f - .24f * cos(3.3f * t))
        facet(azure, 7, -.08f)
        for (j in lights.indices) lights[j] = sample(j + 9).normalized()
    }

    /** Project six tilted discs into the plane of the lens. Units are sphere radii. */
    class Disc {
        var x = 0f
        var y = 0f
        var angle = 0f
        var major = 0f
        var minor = 0f
    }

    private fun updateDiscs(seconds: Float, fold: Float, reducedMotion: Boolean): Float {
        // An expanding ring speeds up, then coasts as the shell contracts.
        val cycle = (seconds - 3.94f) * (2f * PI.toFloat() / (PERIOD / 4f))
        val pulse = .5f + .5f * cos(cycle)
        if (discOpacity == 0f) return pulse
        val orbit = cycle + .61f * sin(cycle)
        val spread = if (reducedMotion) 1f else ease((fold - .16f) / .84f)
        val distance = .57f * spread
        for (i in discs.indices) {
            val disc = discs[i]
            val step = i * (2f * PI.toFloat() / discs.size)
            val azimuth = orbit + step
            val tilt = cycle + step * .5f - .15f * sin(cycle + 2f * step) + .41f
            val tiltCosine = abs(cos(tilt))
            disc.x = cos(azimuth) * distance
            disc.y = sin(azimuth) * distance
            disc.angle = (step + 1.27f * sin(tilt + step) - cycle * 1.5f) * (180f / PI.toFloat())
            disc.major = .155f + .135f * (1f - spread)
            disc.minor = disc.major * (.10f + .90f * tiltCosine * tiltCosine * tiltCosine)
        }
        return pulse
    }

    companion object {
        const val PERIOD = 7.2f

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
