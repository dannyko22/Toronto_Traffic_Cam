package com.torontotraffic.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedParsersTest {

    @Test
    fun `parse Toronto JSONP payload extracts HTTPS URLs and directional views`() {
        val sampleJsonp = """
            jsonTMCEarthCamerasCallback({"Data":[
              {"Number":"9220","Name":"GARDINER EXPY & HWY 427","Latitude":"43.614609","Longitude":"-79.546945","D1":"e","D2":"w","D3":"","D4":"","Group":"Gardiner"},
              {"Number":"8053","Name":"BLOOR ST W & ISLINGTON AVE","Latitude":"43.6451","Longitude":"-79.5245","D1":"n","D2":"e","D3":"s","D4":"w","Group":"Arterial"}
            ]});
        """.trimIndent()

        val cameras = TorontoFeedParser.parse(sampleJsonp)

        assertEquals(2, cameras.size)

        val gardiner = cameras[0]
        assertEquals("toronto_9220", gardiner.id)
        assertEquals("Gardiner Expy", gardiner.corridor)
        assertEquals(
            "https://opendata.toronto.ca/transportation/tmc/rescucameraimages/CameraImages/loc9220.jpg",
            gardiner.imageUrl,
        )
        assertEquals(2, gardiner.directionalViews.size)
        assertEquals("Looking East", gardiner.directionalViews[0].label)
        assertEquals(
            "https://opendata.toronto.ca/transportation/tmc/rescucameraimages/ComparisonImages/loc9220e.jpg",
            gardiner.directionalViews[0].imageUrl,
        )

        val bloor = cameras[1]
        assertEquals("Bloor St", bloor.corridor)
        assertEquals("Bloor St W & Islington Ave", bloor.name)
        assertEquals(4, bloor.directionalViews.size)
    }

    @Test
    fun `parse 511 Ontario payload filters to GTA cameras and enabled views`() {
        val sampleJson = """
            [
              {
                "Id": 101,
                "Source": "COMPASS - Central",
                "SourceId": "401-12",
                "Roadway": "HWY 401",
                "Location": "Hwy 401 at Yonge St",
                "Latitude": 43.758,
                "Longitude": -79.409,
                "Views": [
                  {"Url": "https://511on.ca/map/Cctv/101-1", "Status": "Enabled", "Description": "Looking East"},
                  {"Url": "https://511on.ca/map/Cctv/101-2", "Status": "Enabled", "Description": "Looking West"}
                ]
              },
              {
                "Id": 202,
                "Source": "City of Toronto",
                "SourceId": "loc9220",
                "Roadway": "Gardiner Expressway",
                "Location": "Gardiner at 427",
                "Latitude": 43.614,
                "Longitude": -79.546,
                "Views": [
                  {"Url": "https://511on.ca/map/Cctv/202-1", "Status": "Enabled", "Description": "Live"}
                ]
              },
              {
                "Id": 999,
                "SourceId": "17-99",
                "Roadway": "HWY 17",
                "Location": "Thunder Bay",
                "Latitude": 48.3809,
                "Longitude": -89.2477,
                "Url": "https://511on.ca/map/Cctv/999"
              }
            ]
        """.trimIndent()

        val cameras = Ontario511Parser.parseGtaCameras(sampleJson)

        assertEquals(1, cameras.size)
        val cam = cameras.first()
        assertEquals("on511_101", cam.id)
        assertEquals("Highway 401", cam.corridor)
        assertEquals("https://511on.ca/map/Cctv/101-1", cam.imageUrl)
        assertEquals(1, cam.directionalViews.size)
        assertTrue(cam.imageUrlWithCacheBust(12345L).endsWith("?t=12345"))
    }
}
