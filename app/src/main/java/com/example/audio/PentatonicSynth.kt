package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Collections
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

/**
 * Reliable low-latency SoundPool synthesizer for LumaLoop.
 *
 * Pre-generates 44.1 kHz 16-bit PCM WAV chimes into the app cache directory on startup
 * and mixes them through Android SoundPool for crisp, overlapping, zero-glitches game audio
 * on both physical devices and Android emulators.
 */
class PentatonicSynth(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val sampleRate = 44100

    // C-major pentatonic scale (C5, D5, E5, G5, A5, C6, D6)
    private val pentatonicFrequencies = doubleArrayOf(
        523.25,
        587.33,
        659.25,
        783.99,
        880.00,
        1046.50,
        1174.66
    )

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val loadedIds: MutableSet<Int> = Collections.synchronizedSet(mutableSetOf())
    private val tapSoundIds = IntArray(pentatonicFrequencies.size)
    @Volatile private var goodComboSoundId: Int = 0
    @Volatile private var excellentComboSoundId: Int = 0
    @Volatile private var winArpeggioSoundId: Int = 0

    // Keep PCM fallbacks in memory so even a tap in the first 100ms plays cleanly
    private val tapFallbackPcm = arrayOfNulls<ShortArray>(pentatonicFrequencies.size)
    @Volatile private var goodFallbackPcm: ShortArray? = null
    @Volatile private var excellentFallbackPcm: ShortArray? = null
    @Volatile private var winFallbackPcm: ShortArray? = null

    init {
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) {
                loadedIds.add(sampleId)
            }
        }

        scope.launch {
            prepareAllSounds()
        }
    }

    private fun prepareAllSounds() {
        try {
            val dir = File(appContext.cacheDir, "lumaloop_sfx_v2").apply { mkdirs() }

            // 1. Seven C-major pentatonic tap chimes
            for (i in pentatonicFrequencies.indices) {
                val pcm = synthesizeChimeNote(
                    frequencyHz = pentatonicFrequencies[i],
                    durationMs = 340,
                    attackMs = 8,
                    decayMs = 310,
                    amplitude = 0.78
                )
                tapFallbackPcm[i] = pcm
                val wavFile = File(dir, "tap_$i.wav")
                writeWavFile(wavFile, pcm, sampleRate)
                tapSoundIds[i] = soundPool.load(wavFile.absolutePath, 1)
            }

            // 2. "Good!" combo sound — bright uplifting 2-note major harmonic chime (E5 -> G5 -> C6)
            val goodPcm = synthesizeSequence(
                notes = listOf(
                    NoteSpec(659.25, startMs = 0, durationMs = 260, amplitude = 0.72),
                    NoteSpec(783.99, startMs = 65, durationMs = 300, amplitude = 0.78),
                    NoteSpec(1046.50, startMs = 130, durationMs = 420, amplitude = 0.84)
                ),
                useBellTimbre = true
            )
            goodFallbackPcm = goodPcm
            val goodFile = File(dir, "combo_good.wav")
            writeWavFile(goodFile, goodPcm, sampleRate)
            goodComboSoundId = soundPool.load(goodFile.absolutePath, 1)

            // 3. "Excellent!" combo sound — radiant ascending 4-note sparkle flourish (C5 -> E5 -> G5 -> C6 -> E6)
            val excellentPcm = synthesizeSequence(
                notes = listOf(
                    NoteSpec(523.25, startMs = 0, durationMs = 280, amplitude = 0.68),
                    NoteSpec(659.25, startMs = 55, durationMs = 300, amplitude = 0.74),
                    NoteSpec(783.99, startMs = 110, durationMs = 340, amplitude = 0.80),
                    NoteSpec(1046.50, startMs = 170, durationMs = 460, amplitude = 0.86),
                    NoteSpec(1318.51, startMs = 235, durationMs = 560, amplitude = 0.88)
                ),
                useBellTimbre = true
            )
            excellentFallbackPcm = excellentPcm
            val excellentFile = File(dir, "combo_excellent.wav")
            writeWavFile(excellentFile, excellentPcm, sampleRate)
            excellentComboSoundId = soundPool.load(excellentFile.absolutePath, 1)

            // 4. Win Arpeggio — lush 5-note ascending bell arpeggio spaced 75ms apart
            val winPcm = synthesizeSequence(
                notes = listOf(
                    NoteSpec(523.25, startMs = 0, durationMs = 420, amplitude = 0.72),
                    NoteSpec(659.25, startMs = 75, durationMs = 440, amplitude = 0.76),
                    NoteSpec(783.99, startMs = 150, durationMs = 460, amplitude = 0.80),
                    NoteSpec(1046.50, startMs = 225, durationMs = 540, amplitude = 0.84),
                    NoteSpec(1174.66, startMs = 300, durationMs = 680, amplitude = 0.86)
                ),
                useBellTimbre = true
            )
            winFallbackPcm = winPcm
            val winFile = File(dir, "win_arpeggio.wav")
            writeWavFile(winFile, winPcm, sampleRate)
            winArpeggioSoundId = soundPool.load(winFile.absolutePath, 1)
        } catch (_: Throwable) {
            // Gracefully ignore audio file errors on restricted test environments
        }
    }

    fun playTapChime(noteIndex: Int, soundEnabled: Boolean) {
        if (!soundEnabled) return
        val safeIndex = ((noteIndex % pentatonicFrequencies.size) + pentatonicFrequencies.size) % pentatonicFrequencies.size
        val soundId = tapSoundIds[safeIndex]
        if (soundId != 0 && loadedIds.contains(soundId)) {
            soundPool.play(soundId, 0.92f, 0.92f, 1, 0, 1.0f)
        } else {
            val pcm = tapFallbackPcm[safeIndex] ?: synthesizeChimeNote(
                frequencyHz = pentatonicFrequencies[safeIndex],
                durationMs = 320,
                attackMs = 8,
                decayMs = 290,
                amplitude = 0.75
            )
            playFallbackTrack(pcm)
        }
    }

    fun playGoodCombo(soundEnabled: Boolean) {
        if (!soundEnabled) return
        val soundId = goodComboSoundId
        if (soundId != 0 && loadedIds.contains(soundId)) {
            soundPool.play(soundId, 1.0f, 1.0f, 2, 0, 1.0f)
        } else {
            goodFallbackPcm?.let { playFallbackTrack(it) }
        }
    }

    fun playExcellentCombo(soundEnabled: Boolean) {
        if (!soundEnabled) return
        val soundId = excellentComboSoundId
        if (soundId != 0 && loadedIds.contains(soundId)) {
            soundPool.play(soundId, 1.0f, 1.0f, 3, 0, 1.0f)
        } else {
            excellentFallbackPcm?.let { playFallbackTrack(it) }
        }
    }

    fun playWinArpeggio(soundEnabled: Boolean) {
        if (!soundEnabled) return
        val soundId = winArpeggioSoundId
        if (soundId != 0 && loadedIds.contains(soundId)) {
            soundPool.play(soundId, 1.0f, 1.0f, 4, 0, 1.0f)
        } else {
            winFallbackPcm?.let { playFallbackTrack(it) }
        }
    }

    private data class NoteSpec(
        val frequencyHz: Double,
        val startMs: Int,
        val durationMs: Int,
        val amplitude: Double
    )

    private fun synthesizeChimeNote(
        frequencyHz: Double,
        durationMs: Int,
        attackMs: Int,
        decayMs: Int,
        amplitude: Double
    ): ShortArray {
        val totalSamples = (sampleRate * durationMs) / 1000
        val attackSamples = ((sampleRate * attackMs) / 1000).coerceAtLeast(1)
        val decayTauSec = (decayMs / 1000.0) / 3.4
        val buffer = ShortArray(totalSamples)

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / sampleRate
            val env = if (i < attackSamples) {
                i.toDouble() / attackSamples
            } else {
                val decayTime = (i - attackSamples).toDouble() / sampleRate
                exp(-decayTime / decayTauSec)
            }
            // Warm marimba/bell voice: crisp fundamental + gentle 2nd & 3rd harmonics
            val f1 = sin(2.0 * PI * frequencyHz * t)
            val f2 = sin(2.0 * PI * (frequencyHz * 2.0) * t) * 0.24 * exp(-t / 0.11)
            val f3 = sin(2.0 * PI * (frequencyHz * 3.0) * t) * 0.08 * exp(-t / 0.05)
            val value = ((f1 * 0.78 + f2 + f3) * env * amplitude).coerceIn(-0.98, 0.98)
            buffer[i] = (value * Short.MAX_VALUE).toInt().toShort()
        }
        return buffer
    }

    private fun synthesizeSequence(
        notes: List<NoteSpec>,
        useBellTimbre: Boolean
    ): ShortArray {
        val totalMs = notes.maxOf { it.startMs + it.durationMs }
        val totalSamples = (sampleRate * totalMs) / 1000
        val mix = DoubleArray(totalSamples)

        for (note in notes) {
            val startSample = (sampleRate * note.startMs) / 1000
            val noteSamples = (sampleRate * note.durationMs) / 1000
            val attackSamples = ((sampleRate * 8) / 1000).coerceAtLeast(1)
            val decayTauSec = (note.durationMs / 1000.0) / 3.2

            for (i in 0 until noteSamples) {
                val idx = startSample + i
                if (idx >= totalSamples) break
                val t = i.toDouble() / sampleRate
                val env = if (i < attackSamples) {
                    i.toDouble() / attackSamples
                } else {
                    val decayTime = (i - attackSamples).toDouble() / sampleRate
                    exp(-decayTime / decayTauSec)
                }
                val wave = if (useBellTimbre) {
                    val phase = note.frequencyHz * t
                    val tri = 1.0 - 4.0 * abs((phase % 1.0) - 0.5)
                    val fundamental = sin(2.0 * PI * note.frequencyHz * t)
                    val shimmer = sin(2.0 * PI * (note.frequencyHz * 2.0) * t) * 0.26 * exp(-t / 0.16)
                    fundamental * 0.62 + tri * 0.28 + shimmer
                } else {
                    sin(2.0 * PI * note.frequencyHz * t)
                }
                mix[idx] += wave * env * note.amplitude
            }
        }

        // Normalize smoothly to prevent clipping while preserving full loudness
        var peak = 0.0
        for (v in mix) {
            val a = abs(v)
            if (a > peak) peak = a
        }
        val norm = if (peak > 0.92) 0.92 / peak else 1.0
        return ShortArray(totalSamples) { i ->
            ((mix[i] * norm).coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun writeWavFile(file: File, pcm: ShortArray, sampleRateHz: Int) {
        val dataSize = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(sampleRateHz)
            putInt(sampleRateHz * 2) // Byte rate
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }
        val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (sample in pcm) {
            pcmBytes.putShort(sample)
        }
        FileOutputStream(file).use { out ->
            out.write(header.array())
            out.write(pcmBytes.array())
        }
    }

    private fun playFallbackTrack(pcm: ShortArray) {
        scope.launch {
            var track: AudioTrack? = null
            try {
                val minBuf = AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(pcm.size * 2)
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
                if (track.state == AudioTrack.STATE_INITIALIZED) {
                    track.play()
                    track.write(pcm, 0, pcm.size)
                    track.stop()
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun release() {
        scope.cancel()
        try {
            soundPool.release()
        } catch (_: Throwable) {
        }
    }
}
