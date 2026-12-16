package com.example.util

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import com.example.data.local.SoundPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

enum class CanteenSoundEvent {
    PAYMENT_SUCCESS,
    NEW_ORDER,
    ORDER_ACCEPTED,
    PREPARING_STARTED,
    ORDER_READY,
    ORDER_CANCELLED,
    DISH_ADDED,
    REFUND_COMPLETED,
}

private data class ToneNote(
    val frequencyHz: Double,
    val durationMs: Int,
    val gapMs: Int = 18,
    val relativeGain: Float = 0.72f,
)

/**
 * Prevents duplicate sound triggers for the same logical entity & event
 * using a thread-safe bounded LRU history set.
 */
class SoundEventDeduplicator(private val maxHistory: Int = 256) {
    private val seenKeys = LinkedHashSet<String>()

    @Synchronized
    fun shouldPlay(eventKey: String): Boolean {
        if (seenKeys.contains(eventKey)) {
            return false
        }
        seenKeys.add(eventKey)
        if (seenKeys.size > maxHistory) {
            val oldest = seenKeys.firstOrNull()
            if (oldest != null) {
                seenKeys.remove(oldest)
            }
        }
        return true
    }

    @Synchronized
    fun clear() {
        seenKeys.clear()
    }
}

/**
 * Pure Kotlin 16-bit mono PCM synthesizer producing distinct, pleasant notification tones
 * for each of the 8 CampusBite canteen lifecycle events. Unit-testable on JVM.
 */
object SoundToneSynthesizer {
    const val SAMPLE_RATE = 22_050

    private fun patternFor(event: CanteenSoundEvent): List<ToneNote> = when (event) {
        // Pleasant bright rising major triad + octave chime
        CanteenSoundEvent.PAYMENT_SUCCESS -> listOf(
            ToneNote(523.25, 85, 16, 0.72f),   // C5
            ToneNote(659.25, 85, 16, 0.76f),   // E5
            ToneNote(783.99, 95, 18, 0.80f),   // G5
            ToneNote(1046.50, 180, 0, 0.85f),  // C6
        )
        // Crisp two-strike service bell for incoming order
        CanteenSoundEvent.NEW_ORDER -> listOf(
            ToneNote(1318.51, 130, 45, 0.85f), // E6
            ToneNote(1567.98, 220, 0, 0.88f),  // G6
        )
        // Warm 2-note confirmation
        CanteenSoundEvent.ORDER_ACCEPTED -> listOf(
            ToneNote(587.33, 95, 22, 0.72f),   // D5
            ToneNote(880.00, 145, 0, 0.78f),   // A5
        )
        // Subtle gentle kitchen prep tone
        CanteenSoundEvent.PREPARING_STARTED -> listOf(
            ToneNote(440.00, 120, 20, 0.45f),  // A4 soft
            ToneNote(493.88, 130, 0, 0.42f),   // B4 soft
        )
        // Distinctive pickup alert cadence
        CanteenSoundEvent.ORDER_READY -> listOf(
            ToneNote(783.99, 100, 20, 0.85f),  // G5
            ToneNote(987.77, 100, 20, 0.88f),  // B5
            ToneNote(1174.66, 105, 30, 0.90f), // D6
            ToneNote(1567.98, 240, 0, 0.92f),  // G6
        )
        // Descending warning tone for order cancellation
        CanteenSoundEvent.ORDER_CANCELLED -> listOf(
            ToneNote(493.88, 135, 30, 0.78f),  // B4
            ToneNote(369.99, 210, 0, 0.80f),   // F#4
        )
        // Upbeat menu item creation chime
        CanteenSoundEvent.DISH_ADDED -> listOf(
            ToneNote(587.33, 85, 18, 0.70f),   // D5
            ToneNote(739.99, 85, 18, 0.74f),   // F#5
            ToneNote(880.00, 140, 0, 0.78f),   // A5
        )
        // Smooth completion chime for refunded order
        CanteenSoundEvent.REFUND_COMPLETED -> listOf(
            ToneNote(659.25, 95, 20, 0.72f),   // E5
            ToneNote(830.61, 95, 20, 0.76f),   // G#5
            ToneNote(987.77, 175, 0, 0.82f),   // B5
        )
    }

    fun synthesizePcm(event: CanteenSoundEvent, volume: Float): ShortArray {
        val safeVol = volume.coerceIn(0f, 1f)
        val notes = patternFor(event)
        val totalSamples = notes.sumOf { note ->
            val toneSamples = (SAMPLE_RATE * note.durationMs) / 1000
            val gapSamples = (SAMPLE_RATE * note.gapMs) / 1000
            toneSamples + gapSamples
        }.coerceAtLeast(1)

        val pcm = ShortArray(totalSamples)
        var cursor = 0
        for (note in notes) {
            val toneSamples = ((SAMPLE_RATE * note.durationMs) / 1000).coerceAtLeast(1)
            val gapSamples = (SAMPLE_RATE * note.gapMs) / 1000
            val attackSamples = (SAMPLE_RATE * 0.012).toInt().coerceAtLeast(1)
            val decaySamples = (toneSamples * 0.45f).toInt().coerceAtLeast(1)
            val amplitude = Short.MAX_VALUE * safeVol * note.relativeGain

            for (i in 0 until toneSamples) {
                val envelope = when {
                    i < attackSamples -> i.toFloat() / attackSamples
                    i > toneSamples - decaySamples ->
                        ((toneSamples - i).toFloat() / decaySamples).coerceIn(0f, 1f)
                    else -> 1f
                }
                val t = i.toDouble() / SAMPLE_RATE
                // Fundamental + subtle second harmonic for warm chime timbre
                val wave = 0.84 * sin(2.0 * PI * note.frequencyHz * t) +
                    0.16 * sin(2.0 * PI * (note.frequencyHz * 2.0) * t)
                val sample = (wave * amplitude * envelope)
                    .roundToInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
                if (cursor < pcm.size) {
                    pcm[cursor++] = sample
                }
            }
            cursor += gapSamples
        }
        return pcm
    }
}

/**
 * Interface for playing canteen event sounds so ViewModel stays clean and testable.
 */
interface CanteenSoundNotifier {
    fun playEvent(event: CanteenSoundEvent, entityKey: String)
    fun playTestTone()
}

/**
 * Non-blocking AudioTrack player honoring persisted SoundPreferences & event deduplication.
 */
class CanteenSoundPlayer(
    private val preferencesProvider: () -> SoundPreferences,
) : CanteenSoundNotifier {
    private val deduplicator = SoundEventDeduplicator()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val playMutex = Mutex()

    override fun playEvent(event: CanteenSoundEvent, entityKey: String) {
        val dedupKey = "${event.name}:$entityKey"
        if (!deduplicator.shouldPlay(dedupKey)) return
        playInternal(event)
    }

    override fun playTestTone() {
        playInternal(CanteenSoundEvent.NEW_ORDER)
    }

    private fun playInternal(event: CanteenSoundEvent) {
        val prefs = preferencesProvider()
        if (!prefs.enabled || prefs.volume <= 0.01f) return
        val clampedVolume = prefs.volume.coerceIn(0f, 1f)

        scope.launch {
            playMutex.withLock {
                runCatching {
                    val pcm = SoundToneSynthesizer.synthesizePcm(event, clampedVolume)
                    val bufferSizeBytes = pcm.size * 2
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(SoundToneSynthesizer.SAMPLE_RATE)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(bufferSizeBytes)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()

                    try {
                        track.write(pcm, 0, pcm.size)
                        track.play()
                        val durationMs = ((pcm.size.toLong() * 1000L) / SoundToneSynthesizer.SAMPLE_RATE) + 45L
                        delay(durationMs)
                    } finally {
                        runCatching { track.stop() }
                        runCatching { track.release() }
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Audio notification playback skipped: ${err.message}")
                }
            }
        }
    }

    private companion object {
        const val TAG = "CanteenSoundPlayer"
    }
}
