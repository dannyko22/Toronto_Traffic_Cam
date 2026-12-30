package com.torontotraffic.app.data

enum class CameraSource(val displayName: String) {
    TORONTO_OPEN_DATA("City of Toronto"),
    ONTARIO_511("511 Ontario"),
}

data class DirectionalView(
    val label: String,
    val imageUrl: String,
)

data class TrafficCamera(
    val id: String,
    val number: String,
    val name: String,
    val corridor: String,
    val group: String,
    val latitude: Double,
    val longitude: Double,
    val imageUrl: String,
    val directionalViews: List<DirectionalView>,
    val source: CameraSource,
) {
    fun imageUrlWithCacheBust(epochMillis: Long): String {
        val separator = if (imageUrl.contains("?")) "&" else "?"
        return "$imageUrl${separator}t=$epochMillis"
    }
}

data class CameraLoadResult(
    val cameras: List<TrafficCamera>,
    val isOfflineFallback: Boolean,
    val hasProvincialHighways: Boolean,
    val warningMessage: String? = null,
)
