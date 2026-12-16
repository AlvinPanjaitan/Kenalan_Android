package com.kenalan.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SocialNetworkTest {

    @Test
    fun normalizesIndonesianWhatsappNumber() {
        assertEquals(
            "https://wa.me/628123456789",
            SocialNetwork.WHATSAPP.toExternalUrl("0812-3456-789")
        )
        assertEquals(
            "https://wa.me/628123456789",
            SocialNetwork.WHATSAPP.toExternalUrl("+62 812 3456 789")
        )
    }

    @Test
    fun formatsInstagramHandleAndPreservesFullUrl() {
        assertEquals(
            "https://instagram.com/kenalan.id",
            SocialNetwork.INSTAGRAM.toExternalUrl("@kenalan.id")
        )
        assertEquals(
            "https://instagram.com/kenalan.id",
            SocialNetwork.INSTAGRAM.toExternalUrl("https://instagram.com/kenalan.id")
        )
        assertNull(SocialNetwork.INSTAGRAM.toExternalUrl("   "))
    }
}
