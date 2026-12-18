package com.example.media

import android.content.Context
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.util.Log
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class VoicePlayerState(
    val activeNoteId: String? = null,
    val isPlaying: Boolean = false,
    val progress: Float = 0f,
    val isRecording: Boolean = false,
    val recordingDurationMs: Long = 0L,
    val recordingAmplitude: Float = 0f
)

class VoiceNoteManager(private val context: Context) {
    private val appContext = context.applicationContext
    private var recorder: MediaRecorder? = null
    private var recordingFile: File? = null
    private var recordingStartedAt: Long = 0L
    private var player: MediaPlayer? = null

    private val _state = MutableStateFlow(VoicePlayerState())
    val state: StateFlow<VoicePlayerState> = _state.asStateFlow()

    private var tickerJob: Job? = null

    fun startRecording(outputFile: File, scope: CoroutineScope): Boolean {
        stopPlayback()
        stopRecordingInternal()
        return try {
            val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(appContext)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            mr.setAudioSource(MediaRecorder.AudioSource.MIC)
            mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            mr.setAudioEncodingBitRate(96_000)
            mr.setAudioSamplingRate(44_100)
            mr.setOutputFile(outputFile.absolutePath)
            mr.prepare()
            mr.start()

            recorder = mr
            recordingFile = outputFile
            recordingStartedAt = System.currentTimeMillis()
            _state.value = _state.value.copy(
                isRecording = true,
                recordingDurationMs = 0L,
                recordingAmplitude = 0f
            )

            tickerJob?.cancel()
            tickerJob = scope.launch(Dispatchers.Main) {
                while (isActive && recorder != null) {
                    val amp = runCatching { (recorder?.maxAmplitude ?: 0) / 32767f }.getOrDefault(0f)
                    _state.value = _state.value.copy(
                        recordingDurationMs = System.currentTimeMillis() - recordingStartedAt,
                        recordingAmplitude = amp.coerceIn(0f, 1f)
                    )
                    delay(80L)
                }
            }
            true
        } catch (e: Exception) {
            Log.e("VoiceNoteManager", "Failed to start recording", e)
            stopRecordingInternal()
            false
        }
    }

    fun stopRecording(): Pair<File, Long>? {
        val file = recordingFile
        val duration = (System.currentTimeMillis() - recordingStartedAt).coerceAtLeast(500L)
        stopRecordingInternal()
        return if (file != null && file.exists() && file.length() > 0L) {
            file to duration
        } else {
            file?.delete()
            null
        }
    }

    private fun stopRecordingInternal() {
        tickerJob?.cancel()
        tickerJob = null
        runCatching { recorder?.stop() }
        runCatching { recorder?.release() }
        recorder = null
        recordingFile = null
        _state.value = _state.value.copy(
            isRecording = false,
            recordingDurationMs = 0L,
            recordingAmplitude = 0f
        )
    }

    fun togglePlayback(noteId: String, filePath: String, scope: CoroutineScope) {
        val current = _state.value
        if (current.activeNoteId == noteId && player != null) {
            if (current.isPlaying) {
                runCatching { player?.pause() }
                _state.value = current.copy(isPlaying = false)
            } else {
                runCatching { player?.start() }
                _state.value = current.copy(isPlaying = true)
                startProgressLoop(scope)
            }
            return
        }

        stopPlayback()
        val file = File(filePath)
        if (!file.exists()) return

        try {
            val mp = MediaPlayer().apply {
                setDataSource(filePath)
                prepare()
                setOnCompletionListener {
                    stopPlayback()
                }
                start()
            }
            player = mp
            _state.value = _state.value.copy(
                activeNoteId = noteId,
                isPlaying = true,
                progress = 0f
            )
            startProgressLoop(scope)
        } catch (e: Exception) {
            Log.e("VoiceNoteManager", "Failed to play voice note", e)
            stopPlayback()
        }
    }

    private fun startProgressLoop(scope: CoroutineScope) {
        tickerJob?.cancel()
        tickerJob = scope.launch(Dispatchers.Main) {
            while (isActive && player != null && _state.value.isPlaying) {
                val mp = player ?: break
                val dur = mp.duration.coerceAtLeast(1)
                val pos = mp.currentPosition.coerceIn(0, dur)
                _state.value = _state.value.copy(progress = pos.toFloat() / dur.toFloat())
                delay(100L)
            }
        }
    }

    fun stopPlayback() {
        tickerJob?.cancel()
        tickerJob = null
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
        _state.value = _state.value.copy(
            activeNoteId = null,
            isPlaying = false,
            progress = 0f
        )
    }

    fun release() {
        stopRecordingInternal()
        stopPlayback()
    }
}
