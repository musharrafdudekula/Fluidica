package com.example

import android.os.Build
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

/** Sends ideas to a small Google script, which emails them to the developer. */
object FeatureRequests {
    enum class Result { SENT, TOO_MANY, FAILED }

    const val MAX_LENGTH = 2000

    private const val TAG = "FeatureRequests"
    private const val SCRIPT_URL =
        "https://script.google.com/macros/s/AKfycbwm29Jywrxz4vZzkksYOOcYERt70KsPP_c4sThHeZkW2SDL5WJHu-4mvZNnOXXEA9lW/exec"

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    suspend fun send(idea: String): Result = withContext(Dispatchers.IO) {
        val details = "Fluidica ${BuildConfig.VERSION_NAME}, Android ${Build.VERSION.RELEASE}, " +
            "${Build.MANUFACTURER} ${Build.MODEL}"
        val form = FormBody.Builder().add("idea", idea).add("details", details).build()
        try {
            client.newCall(Request.Builder().url(SCRIPT_URL).post(form).build()).execute().use { response ->
                when (response.body?.string()?.trim()) {
                    "sent" -> Result.SENT
                    "busy" -> Result.TOO_MANY
                    else -> Result.FAILED
                }
            }
        } catch (e: IOException) {
            Log.w(TAG, "Feature request was not sent", e)
            Result.FAILED
        }
    }
}
