package com.example

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import java.util.concurrent.TimeUnit

object OnlineMetadataService {
    private const val TAG = "OnlineMetadataService"

    private val okHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .writeTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun fetchLyrics(title: String, artist: String): String {
        val urlBuilder = "https://lrclib.net/api/get".toHttpUrlOrNull()?.newBuilder()
            ?: return "Lyrics not available for this track"
        urlBuilder.addQueryParameter("artist_name", artist)
        urlBuilder.addQueryParameter("track_name", title)
        val request = Request.Builder().url(urlBuilder.build()).build()

        return withContext(Dispatchers.IO) {
            try {
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext "Lyrics not available for this track"
                    }
                    val body = response.body?.string() ?: return@withContext "Lyrics not available for this track"
                    val json = JSONObject(body)
                    val synced = json.optString("syncedLyrics", "")
                    val plain = json.optString("plainLyrics", "")
                    val isInstrumental = json.optBoolean("instrumental", false)

                    when {
                        isInstrumental -> "[Instrumental]"
                        synced.isNotBlank() -> synced.trim()
                        plain.isNotBlank() -> plain.trim()
                        else -> "Lyrics not available for this track"
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching lyrics from LRCLIB", e)
                "Lyrics not available for this track"
            }
        }
    }

    suspend fun fetchArtistImageUrl(context: Context, artistName: String): String? {
        val prefs = context.getSharedPreferences("artist_images_cache", Context.MODE_PRIVATE)
        val cached = prefs.getString(artistName, null)
        if (cached != null) {
            return if (cached == "none") null else cached
        }

        val url = "https://api.deezer.com/search/artist".toHttpUrlOrNull()?.newBuilder()
            ?.addQueryParameter("q", artistName)
            ?.build() ?: return null

        val request = Request.Builder().url(url).build()

        return withContext(Dispatchers.IO) {
            try {
                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        return@withContext null
                    }
                    val body = response.body?.string() ?: return@withContext null
                    val json = JSONObject(body)
                    val data = json.optJSONArray("data")
                    if (data != null && data.length() > 0) {
                        val artistObj = data.getJSONObject(0)
                        val pictureUrl = artistObj.optString("picture_medium", "")
                        if (pictureUrl.isNotBlank()) {
                            prefs.edit().putString(artistName, pictureUrl).apply()
                            return@withContext pictureUrl
                        }
                    }
                    prefs.edit().putString(artistName, "none").apply()
                    null
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error fetching artist image from Deezer", e)
                null
            }
        }
    }
}
