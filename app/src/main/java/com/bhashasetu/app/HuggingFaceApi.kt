package com.bhashasetu.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

object HuggingFaceApi {

    private const val BASE_URL        = "https://api-inference.huggingface.co/models/"
    private const val API_TOKEN       = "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"
    private const val CONNECT_TIMEOUT = 30_000   // ms
    private const val READ_TIMEOUT    = 120_000  // ms
    private const val MAX_RETRIES     = 4

    /**
     * Upload [audioFile] (WAV) to the HuggingFace Inference API for [modelId].
     * Handles model warm-up (HTTP 503) with automatic retry.
     * [onStatus] is called on the Main thread to report progress messages.
     */
    suspend fun transcribe(
        modelId: String,
        audioFile: File,
        onStatus: suspend (String) -> Unit = {}
    ): Result<String> = withContext(Dispatchers.IO) {

        var attempt = 0
        while (attempt < MAX_RETRIES) {
            val (code, body) = post(modelId, audioFile)

            when (code) {
                200 -> return@withContext parseTranscription(body)

                503 -> {
                    // Model is loading on HuggingFace servers
                    val waitSec = try {
                        JSONObject(body).optDouble("estimated_time", 20.0)
                    } catch (_: Exception) { 20.0 }
                    val waitMs = (waitSec * 1000).toLong().coerceIn(5_000, 35_000)

                    withContext(Dispatchers.Main) {
                        onStatus("Model warming up… retrying in ${waitMs / 1000}s (${attempt + 1}/$MAX_RETRIES)")
                    }
                    delay(waitMs)
                    attempt++
                }

                else -> return@withContext Result.failure(
                    Exception("Server returned HTTP $code.\n\n$body")
                )
            }
        }

        Result.failure(Exception("Model did not become ready after $MAX_RETRIES attempts."))
    }

    // ── HTTP helper ───────────────────────────────────────────────────────────

    private fun post(modelId: String, audioFile: File): Pair<Int, String> {
        val conn = (URL("$BASE_URL$modelId").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            setRequestProperty("Authorization", "Bearer $API_TOKEN")
            setRequestProperty("Content-Type", "audio/wav")
            setRequestProperty("Accept", "application/json")
            doOutput = true
            connectTimeout = CONNECT_TIMEOUT
            readTimeout    = READ_TIMEOUT
        }
        return try {
            audioFile.inputStream().use { it.copyTo(conn.outputStream) }
            val code = conn.responseCode
            val body = (if (code < 400) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.readText() ?: ""
            code to body
        } finally {
            conn.disconnect()
        }
    }

    // ── Response parsing ──────────────────────────────────────────────────────

    private fun parseTranscription(json: String): Result<String> = try {
        val trimmed = json.trim()
        val text = when {
            trimmed.startsWith("[") -> {
                // Some models return a list
                val arr = JSONArray(trimmed)
                if (arr.length() > 0) {
                    val obj = arr.getJSONObject(0)
                    obj.optString("text").ifEmpty { obj.optString("transcription") }
                } else ""
            }
            else -> {
                val obj = JSONObject(trimmed)
                obj.optString("text").ifEmpty { obj.optString("transcription") }
            }
        }
        if (text.isNotBlank()) Result.success(text.trim())
        else Result.failure(Exception("Model returned an empty transcription."))
    } catch (e: Exception) {
        Result.failure(Exception("Could not parse response: ${e.message}\n\nRaw: $json"))
    }
}
