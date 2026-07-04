package com.bhashasetu.app

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class AudioRecorder(context: Context) {

    private val outputFile = File(context.cacheDir, "bhashasetu_recording.wav")
    private var audioRecord: AudioRecord? = null
    private var recordingThread: Thread? = null
    @Volatile private var isRecording = false

    companion object {
        private const val SAMPLE_RATE = 16_000   // 16 kHz – ideal for ASR
        private const val CHANNEL_CONFIG = AudioFormat.CHANNEL_IN_MONO
        private const val AUDIO_FORMAT = AudioFormat.ENCODING_PCM_16BIT
        private const val BITS_PER_SAMPLE: Short = 16
        private const val NUM_CHANNELS: Short = 1
    }

    fun startRecording() {
        val minBuffer = AudioRecord.getMinBufferSize(SAMPLE_RATE, CHANNEL_CONFIG, AUDIO_FORMAT)
        val bufferSize = maxOf(minBuffer, 8192)

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            CHANNEL_CONFIG,
            AUDIO_FORMAT,
            bufferSize
        )

        isRecording = true

        recordingThread = Thread {
            val pcm = ByteArrayOutputStream()
            val chunk = ByteArray(bufferSize)
            audioRecord?.startRecording()
            while (isRecording) {
                val read = audioRecord?.read(chunk, 0, bufferSize) ?: break
                if (read > 0) pcm.write(chunk, 0, read)
            }
            writeWav(pcm.toByteArray())
        }.also { it.start() }
    }

    fun stopRecording(): File {
        isRecording = false
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
        recordingThread?.join(5_000)
        recordingThread = null
        return outputFile
    }

    // ── WAV helpers ──────────────────────────────────────────────────────────

    private fun writeWav(pcm: ByteArray) {
        val dataSize   = pcm.size
        val byteRate   = SAMPLE_RATE * NUM_CHANNELS * BITS_PER_SAMPLE / 8

        FileOutputStream(outputFile).use { out ->
            // RIFF chunk descriptor
            out.write("RIFF".ascii())
            out.write(int32LE(36 + dataSize))
            out.write("WAVE".ascii())
            // fmt sub-chunk
            out.write("fmt ".ascii())
            out.write(int32LE(16))
            out.write(int16LE(1))                                // PCM = 1
            out.write(int16LE(NUM_CHANNELS.toInt()))
            out.write(int32LE(SAMPLE_RATE))
            out.write(int32LE(byteRate))
            out.write(int16LE(NUM_CHANNELS * BITS_PER_SAMPLE / 8))
            out.write(int16LE(BITS_PER_SAMPLE.toInt()))
            // data sub-chunk
            out.write("data".ascii())
            out.write(int32LE(dataSize))
            out.write(pcm)
        }
    }

    private fun String.ascii() = toByteArray(Charsets.US_ASCII)

    private fun int32LE(v: Int): ByteArray =
        ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array()

    private fun int16LE(v: Int): ByteArray =
        ByteBuffer.allocate(2).order(ByteOrder.LITTLE_ENDIAN).putShort(v.toShort()).array()
}
