package com.torontotraffic.app.data

import android.content.Context
import com.torontotraffic.app.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class CameraRepository(
    private val context: Context,
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .build(),
) {

    suspend fun loadCameras(): CameraLoadResult = withContext(Dispatchers.IO) {
        val torontoDeferred = async { fetchTorontoCameras() }
        val ontarioKey = BuildConfig.ONTARIO_511_API_KEY.trim()
        val ontarioDeferred = async {
            if (ontarioKey.isNotEmpty()) fetchOntario511Cameras(ontarioKey) else Result.success(emptyList())
        }

        val (torontoCameras, usedFallback, torontoWarning) = torontoDeferred.await()
        val ontarioResult = ontarioDeferred.await()
        val ontarioCameras = ontarioResult.getOrDefault(emptyList())

        val warning = buildList {
            if (torontoWarning != null) add(torontoWarning)
            if (ontarioKey.isNotEmpty() && ontarioResult.isFailure) {
                add("511 Ontario feed unavailable; showing City of Toronto cameras.")
            }
        }.joinToString(" ").ifBlank { null }

        val combined = (ontarioCameras + torontoCameras)
            .sortedWith(compareBy<TrafficCamera>({ corridorPriority(it.corridor) }, { it.corridor }, { it.name }))

        CameraLoadResult(
            cameras = combined,
            isOfflineFallback = usedFallback,
            hasProvincialHighways = ontarioCameras.isNotEmpty(),
            warningMessage = warning,
        )
    }

    private fun fetchTorontoCameras(): Triple<List<TrafficCamera>, Boolean, String?> {
        return try {
            val payload = executeGet(TorontoFeedParser.CATALOG_URL)
            Triple(TorontoFeedParser.parse(payload), false, null)
        } catch (_: Exception) {
            val fallbackPayload = context.assets.open("toronto_cameras_fallback.json")
                .bufferedReader()
                .use { it.readText() }
            Triple(
                TorontoFeedParser.parse(fallbackPayload),
                true,
                "Loaded offline camera catalog. Pull to refresh when online.",
            )
        }
    }

    private fun fetchOntario511Cameras(apiKey: String): Result<List<TrafficCamera>> {
        return runCatching {
            val payload = executeGet(Ontario511Parser.buildUrl(apiKey))
            Ontario511Parser.parseGtaCameras(payload)
        }
    }

    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", "TorontoTrafficCam/${BuildConfig.VERSION_NAME}")
            .build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) {
                throw IOException("HTTP ${response.code} for $url")
            }
            return response.body?.string() ?: throw IOException("Empty response body")
        }
    }

    companion object {
        private val corridorOrder = listOf(
            "Highway 401",
            "Gardiner Expy",
            "Don Valley Pkwy",
            "QEW",
            "Highway 404",
            "Highway 400",
            "Highway 403",
            "Highway 427",
            "Allen Rd",
            "Lake Shore Blvd",
            "Highway 7",
            "Steeles Ave",
            "Finch Ave",
            "Sheppard Ave",
            "Eglinton Ave",
            "Bloor St",
            "College / Carlton",
            "Dundas St",
            "Queen St",
            "Richmond St",
            "Adelaide St",
            "Front St",
            "Yonge St",
            "King St",
            "Spadina Ave",
            "University Ave",
            "Bathurst St",
            "Bay St",
            "Jarvis St",
        )

        fun corridorPriority(corridor: String): Int {
            val index = corridorOrder.indexOf(corridor)
            return if (index >= 0) index else corridorOrder.size + 1
        }
    }
}
