package com.bitchat.android.util

import android.content.Context
import android.util.Log
import com.bitchat.android.net.OkHttpProvider
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import com.google.ai.edge.aicore.DownloadCallback
import com.google.ai.edge.aicore.DownloadConfig
import com.google.ai.edge.aicore.GenerativeAIException
import com.google.ai.edge.aicore.GenerativeModel
import com.google.ai.edge.aicore.generationConfig

object GeminiEmergencyService {
    private const val TAG = "GeminiEmergencyService"
    private const val CLOUD_MODEL = "gemini-2.5-flash"
    private val gson = Gson()
    private val mediaType = "application/json; charset=utf-8".toMediaType()

    data class GeminiResponse(
        val isEmergency: Boolean,
        val disasterType: String?,
        val severity: String?,
        val summary: String?
    )

    suspend fun analyzeMessage(message: String, apiKey: String?, context: Context?): GeminiResponse? = withContext(Dispatchers.IO) {
        if (context != null && isOnDeviceSupported()) {
            Log.d(TAG, "Trying on-device Gemini Nano first")
            val onDeviceResult = analyzeMessageOnDevice(message, context)
            if (onDeviceResult != null) {
                Log.d(TAG, "On-device Gemini Nano analysis succeeded")
                return@withContext onDeviceResult
            }
            Log.w(TAG, "On-device Gemini Nano analysis unavailable/failed; falling back to cloud API")
        }

        if (apiKey.isNullOrBlank()) {
            Log.w(TAG, "No API key configured and on-device analysis unavailable")
            return@withContext null
        }

        val url = "https://generativelanguage.googleapis.com/v1beta/models/$CLOUD_MODEL:generateContent?key=$apiKey"

        val prompt = """
            Analyze the following chat message and determine if it indicates an active emergency or natural disaster (e.g. fire, earthquake, flood, hurricane, tornado, active threat, medical emergency, rescue request, etc.).
            
            Respond ONLY with a JSON object matching this schema:
            {
              "isEmergency": boolean,
              "disasterType": "fire" | "earthquake" | "flood" | "hurricane" | "tornado" | "medical" | "other" | null,
              "severity": "low" | "moderate" | "critical" | null,
              "summary": "a short, 1-sentence summary of the situation" | null
            }
            
            Do not include any markdown formatting, backticks, or explanation. Output raw JSON.
            
            Message: "$message"
        """.trimIndent()

        val jsonRequest = mapOf(
            "contents" to listOf(
                mapOf(
                    "parts" to listOf(
                        mapOf("text" to prompt)
                    )
                )
            ),
            "generationConfig" to mapOf(
                "responseMimeType" to "application/json"
            )
        )

        val requestBody = gson.toJson(jsonRequest).toRequestBody(mediaType)
        val request = Request.Builder()
            .url(url)
            .post(requestBody)
            .build()

        try {
            val client = OkHttpProvider.httpClient()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val errorBody = response.body?.string()
                    Log.e(TAG, "Gemini API call failed with code ${response.code}: $errorBody")
                    return@withContext null
                }

                val responseBody = response.body?.string() ?: return@withContext null
                Log.d(TAG, "Gemini Response: $responseBody")

                val rawResponse = gson.fromJson(responseBody, GeminiRawResponse::class.java)
                val text = rawResponse.candidates?.firstOrNull()?.content?.parts?.firstOrNull()?.text
                    ?: return@withContext null

                // Parse the structured JSON response
                return@withContext gson.fromJson(text, GeminiResponse::class.java)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error calling Gemini API: ${e.message}", e)
            null
        }
    }

    private data class GeminiRawResponse(
        val candidates: List<GeminiCandidate>?
    )

    private data class GeminiCandidate(
        val content: GeminiContent?
    )

    private data class GeminiContent(
        val parts: List<GeminiPart>?
    )

    private data class GeminiPart(
        val text: String?
    )

    /**
     * Cheap capability check. AICore (Gemini Nano) requires API level 31+.
     * Actual model readiness is determined when we attempt inference and
     * prepare the engine, which throws on unsupported devices.
     */
    fun isOnDeviceSupported(): Boolean {
        return android.os.Build.VERSION.SDK_INT >= 31
    }

    private suspend fun analyzeMessageOnDevice(message: String, context: Context): GeminiResponse? {
        var model: GenerativeModel? = null
        return try {
            val config = generationConfig {
                this.context = context.applicationContext
                temperature = 0.0f // Keep it deterministic
            }

            // Empty callbacks satisfy the DownloadConfig contract
            val downloadConfig = DownloadConfig(object : DownloadCallback {
                override fun onDownloadStarted(bytesToDownload: Long) {}
                override fun onDownloadProgress(totalBytesDownloaded: Long) {}
                override fun onDownloadCompleted() {}
                override fun onDownloadFailed(failureStatus: String, e: GenerativeAIException) {}
                override fun onDownloadDidNotStart(e: GenerativeAIException) {}
            })

            val generativeModel = GenerativeModel(config, downloadConfig)
            model = generativeModel

            // Throws on devices where Gemini Nano isn't available/ready
            generativeModel.prepareInferenceEngine()

            val prompt = """
                Analyze the following chat message and determine if it indicates an active emergency or natural disaster (e.g. fire, earthquake, flood, hurricane, tornado, active threat, medical emergency, rescue request, etc.).
                
                Respond ONLY with a JSON object matching this schema:
                {
                  "isEmergency": boolean,
                  "disasterType": "fire" | "earthquake" | "flood" | "hurricane" | "tornado" | "medical" | "other" | null,
                  "severity": "low" | "moderate" | "critical" | null,
                  "summary": "a short, 1-sentence summary of the situation" | null
                }
                
                Do not include any markdown formatting, backticks, or explanation. Output raw JSON.
                
                Message: "$message"
            """.trimIndent()

            val response = generativeModel.generateContent(prompt)
            val responseText = response.text ?: return null
            Log.d(TAG, "Gemini Nano Response: $responseText")

            val cleanedJson = cleanJson(responseText)
            gson.fromJson(cleanedJson, GeminiResponse::class.java)
        } catch (e: Throwable) {
            Log.e(TAG, "Error executing Gemini Nano on-device: ${e.message}", e)
            null
        } finally {
            try { model?.close() } catch (_: Throwable) {}
        }
    }

    private fun cleanJson(text: String): String {
        var cleaned = text.trim()
        if (cleaned.startsWith("```")) {
            cleaned = cleaned.removePrefix("```json").removePrefix("```").trim()
        }
        if (cleaned.endsWith("```")) {
            cleaned = cleaned.removeSuffix("```").trim()
        }
        return cleaned
    }
}
