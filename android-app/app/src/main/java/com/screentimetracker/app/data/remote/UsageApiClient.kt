package com.screentimetracker.app.data.remote

import com.screentimetracker.app.config.AppConfig
import com.screentimetracker.app.data.model.DailyUsagePayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

class UsageApiClient(
    private val client: OkHttpClient = defaultClient()
) {
    suspend fun syncDailyUsage(payload: DailyUsagePayload): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val requestBody = payload.toJsonString().toRequestBody(JSON_MEDIA_TYPE)
                val request = Request.Builder()
                    .url(AppConfig.SYNC_URL)
                    .post(requestBody)
                    .addHeader("Accept", "application/json")
                    .build()

                client.newCall(request).execute().use { response ->
                    val responseBody = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        val serverError = extractErrorMessage(responseBody)
                            ?: "HTTP ${response.code}: ${response.message}"
                        return@withContext Result.failure(IOException(serverError))
                    }
                    Result.success(Unit)
                }
            } catch (e: IOException) {
                Result.failure(
                    IOException(
                        e.message ?: "Unable to reach backend at ${AppConfig.BASE_URL}",
                        e
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun extractErrorMessage(rawBody: String): String? {
        if (rawBody.isBlank()) return null
        return try {
            val json = JSONObject(rawBody)
            json.optString("error").takeIf { it.isNotBlank() }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

        private fun defaultClient(): OkHttpClient {
            return OkHttpClient.Builder()
                .connectTimeout(AppConfig.NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(AppConfig.NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(AppConfig.NETWORK_TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .build()
        }
    }
}
