package com.torontotraffic.app.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object TorontoFeedParser {

    const val CATALOG_URL =
        "https://opendata.toronto.ca/transportation/tmc/rescucameraimages/Data/tmcearthcameras.json"

    private const val CAMERA_IMAGE_BASE =
        "https://opendata.toronto.ca/transportation/tmc/rescucameraimages/CameraImages"

    private const val COMPARISON_IMAGE_BASE =
        "https://opendata.toronto.ca/transportation/tmc/rescucameraimages/ComparisonImages"

    private val json = Json { ignoreUnknownKeys = true }

    private val majorArterials = listOf(
        "Steeles" to "Steeles Ave",
        "Finch" to "Finch Ave",
        "Sheppard" to "Sheppard Ave",
        "Eglinton" to "Eglinton Ave",
        "Bloor" to "Bloor St",
        "Danforth" to "Bloor St",
        "College" to "College / Carlton",
        "Carlton" to "College / Carlton",
        "Dundas" to "Dundas St",
        "Queen" to "Queen St",
        "Richmond" to "Richmond St",
        "Adelaide" to "Adelaide St",
        "Front" to "Front St",
        "Yonge" to "Yonge St",
        "King" to "King St",
        "Spadina" to "Spadina Ave",
        "University" to "University Ave",
        "Bathurst" to "Bathurst St",
        "Bay St" to "Bay St",
        "Jarvis" to "Jarvis St",
    )

    private val keepUppercase = setOf("DVP", "QEW", "HWY", "N", "S", "E", "W", "NE", "NW", "SE", "SW")

    fun parse(rawPayload: String): List<TrafficCamera> {
        val cleaned = stripJsonpWrapper(rawPayload)
        val response = json.decodeFromString<TorontoCatalogDto>(cleaned)

        return response.data.mapNotNull { dto ->
            val lat = dto.latitude?.toDoubleOrNull() ?: return@mapNotNull null
            val lon = dto.longitude?.toDoubleOrNull() ?: return@mapNotNull null
            val num = dto.number?.trim()?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
            val rawName = dto.name?.trim()?.takeIf { it.isNotEmpty() } ?: "Camera $num"
            val group = dto.group?.trim().orEmpty()

            val directions = listOfNotNull(dto.d1, dto.d2, dto.d3, dto.d4)
                .map { it.trim().lowercase() }
                .filter { it in setOf("n", "e", "s", "w") }
                .distinct()
                .map { dir ->
                    DirectionalView(
                        label = directionLabel(dir),
                        imageUrl = "$COMPARISON_IMAGE_BASE/loc$num$dir.jpg",
                    )
                }

            TrafficCamera(
                id = "toronto_$num",
                number = num,
                name = formatStreetName(rawName),
                corridor = classifyCorridor(group, rawName),
                group = group.ifEmpty { "Arterial" },
                latitude = lat,
                longitude = lon,
                imageUrl = "$CAMERA_IMAGE_BASE/loc$num.jpg",
                directionalViews = directions,
                source = CameraSource.TORONTO_OPEN_DATA,
            )
        }
    }

    internal fun stripJsonpWrapper(raw: String): String {
        val trimmed = raw.trim()
        val start = trimmed.indexOf('{')
        val end = trimmed.lastIndexOf('}')
        return if (start >= 0 && end > start) {
            trimmed.substring(start, end + 1)
        } else {
            trimmed
        }
    }

    internal fun classifyCorridor(group: String, rawName: String): String {
        when (group.lowercase()) {
            "gardiner" -> return "Gardiner Expy"
            "dvp" -> return "Don Valley Pkwy"
            "lake shore", "lakeshore" -> return "Lake Shore Blvd"
            "allen" -> return "Allen Rd"
        }
        val upper = rawName.uppercase()
        for ((keyword, corridorName) in majorArterials) {
            if (upper.contains(keyword.uppercase())) {
                return corridorName
            }
        }
        return "Other Arterials"
    }

    internal fun formatStreetName(raw: String): String {
        return raw.split(Regex("\\s+")).joinToString(" ") { token ->
            val upper = token.uppercase()
            when {
                token == "&" || token == "/" || token == "-" -> token
                upper in keepUppercase -> upper
                else -> token.lowercase().replaceFirstChar { it.uppercaseChar() }
            }
        }
    }

    private fun directionLabel(code: String): String = when (code) {
        "n" -> "Looking North"
        "e" -> "Looking East"
        "s" -> "Looking South"
        "w" -> "Looking West"
        else -> code.uppercase()
    }

    @Serializable
    private data class TorontoCatalogDto(
        @SerialName("Data") val data: List<TorontoCameraDto> = emptyList(),
    )

    @Serializable
    private data class TorontoCameraDto(
        @SerialName("Number") val number: String? = null,
        @SerialName("Name") val name: String? = null,
        @SerialName("Latitude") val latitude: String? = null,
        @SerialName("Longitude") val longitude: String? = null,
        @SerialName("D1") val d1: String? = null,
        @SerialName("D2") val d2: String? = null,
        @SerialName("D3") val d3: String? = null,
        @SerialName("D4") val d4: String? = null,
        @SerialName("Group") val group: String? = null,
    )
}
