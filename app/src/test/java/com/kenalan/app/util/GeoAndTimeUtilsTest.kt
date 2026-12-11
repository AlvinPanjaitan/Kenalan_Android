package com.kenalan.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoAndTimeUtilsTest {

    @Test
    fun haversineReturnsZeroForSamePoint() {
        val distance = GeoUtils.haversineMeters(GeoUtils.CAMPUS_CENTER, GeoUtils.CAMPUS_CENTER)
        assertNotNull(distance)
        assertEquals(0.0, distance!!, 0.001)
        assertEquals("tepat di sekitarmu", GeoUtils.distanceLabel(distance))
    }

    @Test
    fun compassLabelMapsNorthAndEast() {
        assertEquals("Utara", GeoUtils.compassLabel(0.0))
        assertEquals("Timur", GeoUtils.compassLabel(90.0))
        assertEquals("Selatan", GeoUtils.compassLabel(180.0))
        assertEquals("Barat", GeoUtils.compassLabel(270.0))
    }

    @Test
    fun freshTimestampIsWithin24Hours() {
        val recentIso = TimeUtils.isoSince(60_000L)
        assertTrue(TimeUtils.isFresh(recentIso))
        assertTrue(TimeUtils.isWithin(recentIso))
    }
}
