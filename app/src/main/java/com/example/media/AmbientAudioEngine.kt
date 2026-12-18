package com.example.media

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.AmbientTrack
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AmbientAudioEngine {
    private var playJob: Job? = null
    private var audioTrack: AudioTrack? = null

    private val _playingTrack = MutableStateFlow(AmbientTrack.NONE)
    val playingTrack: StateFlow<AmbientTrack> = _playingTrack.asStateFlow()

    fun toggle(track: AmbientTrack, scope: CoroutineScope) {
        if (track == AmbientTrack.NONE || _playingTrack.value == track) {
            stop()
            return
        }
        start(track, scope)
    }

    fun start(track: AmbientTrack, scope: CoroutineScope) {
        stop()
        if (track == AmbientTrack.NONE) return

        _playingTrack.value = track
        playJob = scope.launch(Dispatchers.Default) {
            val sampleRate = 22050
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val trackOut = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuffer)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@launch

            audioTrack = trackOut
            runCatching { trackOut.play() }

            val chunk = ShortArray(2048)
            var lp1 = 0.0
            var lp2 = 0.0
            var phase = 0.0
            var lfoPhase = 0.0
            var crackleEnv = 0.0

            while (isActive) {
                for (i in chunk.indices) {
                    val white = Random.nextDouble(-1.0, 1.0)
                    lfoPhase += 2.0 * PI * 0.14 / sampleRate
                    val sample = when (track) {
                        AmbientTrack.RAIN -> {
                            lp1 = lp1 * 0.90 + white * 0.10
                            val swell = 0.72 + 0.28 * sin(lfoPhase)
                            lp1 * swell * 0.55
                        }
                        AmbientTrack.FIREPLACE -> {
                            lp1 = lp1 * 0.96 + white * 0.04
                            if (Random.nextDouble() < 0.00045) {
                                crackleEnv = 0.65
                            }
                            crackleEnv *= 0.988
                            val pop = white * crackleEnv
                            (lp1 * 0.75 + pop * 0.45) * 0.50
                        }
                        AmbientTrack.FOREST -> {
                            lp1 = lp1 * 0.94 + white * 0.06
                            lp2 = lp2 * 0.96 + lp1 * 0.04
                            val breeze = 0.55 + 0.45 * sin(lfoPhase * 0.8)
                            lp2 * breeze * 0.65
                        }
                        AmbientTrack.NIGHT_CRICKETS -> {
                            lp1 = lp1 * 0.95 + white * 0.05
                            phase += 2.0 * PI * 3800.0 / sampleRate
                            val pulseGate = if (sin(lfoPhase * 12.0) > 0.65 && sin(lfoPhase * 2.0) > 0.0) 1.0 else 0.0
                            val chirp = sin(phase) * pulseGate * 0.045
                            lp1 * 0.22 + chirp
                        }
                        AmbientTrack.NONE -> 0.0
                    }
                    val scaled = (sample.coerceIn(-0.9, 0.9) * Short.MAX_VALUE).toInt().toShort()
                    chunk[i] = scaled
                }
                val written = runCatching { trackOut.write(chunk, 0, chunk.size) }.getOrDefault(-1)
                if (written < 0) break
            }
        }
    }

    fun stop() {
        playJob?.cancel()
        playJob = null
        runCatching { audioTrack?.pause() }
        runCatching { audioTrack?.flush() }
        runCatching { audioTrack?.stop() }
        runCatching { audioTrack?.release() }
        audioTrack = null
        _playingTrack.value = AmbientTrack.NONE
    }
}
