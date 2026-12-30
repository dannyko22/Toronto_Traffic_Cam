package com.torontotraffic.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object Ontario511Parser {

    private val json = Json { ignoreUnknownKeys = true }

    // Greater Toronto Area bounding box
    private const val MIN_LAT = 43.30
    private const val MAX_LAT = 44.15
    private const val MIN_LON = -80.10
    private const val MAX_LON = -78.80

    fun buildUrl(apiKey: String): String =
        "https://511on.ca/api/v2/get/cameras?key=$apiKey&format=json"

    fun parseGtaCameras(rawJson: String): List<TrafficCamera> {
        val items = json.decodeFromString<List<OntarioCameraDto>>(rawJson)
        return items.mapNotNull { dto ->
            if (dto.source.equals("City of Toronto", ignoreCase = true)) return@mapNotNull null
            val lat = dto.latitude ?: return@mapNotNull null
            val lon = dto.longitude ?: return@mapNotNull null
            if (lat !in MIN_LAT..MAX_LAT || lon !in MIN_LON..MAX_LON) return@mapNotNull null

            val activeViews = dto.views
                .filter { it.status.equals("Enabled", ignoreCase = true) || it.status.isNullOrBlank() }
                .mapNotNull { view ->
                    val url = view.url?.trim()?.takeIf { it.startsWith("https://") }
                        ?: return@mapNotNull null
                    DirectionalView(
                        label = view.description?.trim()?.takeIf { it.isNotEmpty() } ?: "Live View",
                        imageUrl = url,
                    )
                }

            val primaryImageUrl = activeViews.firstOrNull()?.imageUrl
                ?: dto.url?.trim()?.takeIf { it.startsWith("https://") }
                ?: return@mapNotNull null

            val roadway = normalizeRoadway(dto.roadway)
            val location = dto.location?.trim()?.takeIf { it.isNotEmpty() } ?: roadway
            val idStr = dto.id?.toString() ?: dto.sourceId ?: "${lat}_${lon}"

            TrafficCamera(
                id = "on511_$idStr",
                number = dto.sourceId ?: idStr,
                name = location,
                corridor = roadway,
                group = "Provincial Highway",
                latitude = lat,
                longitude = lon,
                imageUrl = primaryImageUrl,
                directionalViews = if (activeViews.size > 1) activeViews.drop(1) else emptyList(),
                source = CameraSource.ONTARIO_511,
            )
        }
    }

    internal fun normalizeRoadway(roadway: String?): String {
        val raw = roadway?.trim()?.uppercase().orEmpty()
        return when {
            raw.contains("401") -> "Highway 401"
            raw.contains("400") -> "Highway 400"
            raw.contains("403") -> "Highway 403"
            raw.contains("404") -> "Highway 404"
            raw.contains("407") -> "Highway 407"
            raw.contains("409") -> "Highway 409"
            raw.contains("410") -> "Highway 410"
            raw.contains("427") -> "Highway 427"
            raw.contains("QEW") -> "QEW"
            raw.contains("HWY 7") || raw == "7" -> "Highway 7"
            raw.isNotEmpty() -> TorontoFeedParser.formatStreetName(raw)
            else -> "Ontario Highways"
        }
    }

    @Serializable
    private data class OntarioCameraDto(
        @SerialName("Id") val id: Long? = null,
        @SerialName("Source") val source: String? = null,
        @SerialName("SourceId") val sourceId: String? = null,
        @SerialName("Roadway") val roadway: String? = null,
        @SerialName("Location") val location: String? = null,
        @SerialName("Latitude") val latitude: Double? = null,
        @SerialName("Longitude") val longitude: Double? = null,
        @SerialName("Url") val url: String? = null,
        @SerialName("Views") val views: List<OntarioCameraViewDto> = emptyList(),
    )

    @Serializable
    private data class OntarioCameraViewDto(
        @SerialName("Url") val url: String? = null,
        @SerialName("Status") val status: String? = null,
        @SerialName("Description") val description: String? = null,
    )
}
