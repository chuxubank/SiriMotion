package dev.astra.siri.audio

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.log10
import kotlin.math.max

/** Samples never leave the read buffer. Only the most recent energy crosses threads. */
internal class AudioMeter {
    @Volatile var level = 0f
        private set

    suspend fun listen(context: Context) = withContext(Dispatchers.IO) {
        check(context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED)
        val input = openInput()
        try {
            val chunk = ShortArray(input.sampleRate / 50) // 20 ms of mono PCM
            input.startRecording()
            check(input.recordingState == AudioRecord.RECORDSTATE_RECORDING)
            while (currentCoroutineContext().isActive) {
                val read = input.read(chunk, 0, chunk.size)
                check(read > 0) { "AudioRecord read failed ($read)" }
                level = pcmLevel(chunk, read)
            }
        } finally {
            level = 0f
            try {
                if (input.recordingState == AudioRecord.RECORDSTATE_RECORDING) input.stop()
            } finally {
                input.release()
            }
        }
    }

    @androidx.annotation.RequiresPermission(Manifest.permission.RECORD_AUDIO)
    private fun openInput(): AudioRecord {
        val mono = AudioFormat.CHANNEL_IN_MONO
        val pcm = AudioFormat.ENCODING_PCM_16BIT
        for (rate in intArrayOf(16_000, 44_100, 48_000)) {
            val minBuffer = AudioRecord.getMinBufferSize(rate, mono, pcm)
            if (minBuffer <= 0) continue
            val input = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION,
                rate, mono, pcm, max(minBuffer, rate / 5))
            if (input.state == AudioRecord.STATE_INITIALIZED) return input
            input.release()
        }
        error("No mono PCM audio input")
    }
}

/** A soft speech meter in dBFS. Suppress the room noise floor below -54 dB. */
internal fun pcmLevel(samples: ShortArray, count: Int): Float {
    if (count == 0) return 0f
    var power = 0L
    for (i in 0 until count) {
        val v = samples[i].toInt()
        power += v * v
    }
    if (power == 0L) return 0f
    val decibels = 10.0 * log10(power.toDouble() / count / (32768.0 * 32768.0))
    return ((decibels + 54.0) / 42.0).toFloat().coerceIn(0f, 1f)
}
