package com.kenalan.app.data.repository

import org.junit.Assert.assertEquals
import org.junit.Test

class AuthErrorMappingTest {

    @Test
    fun translatesKnownSupabaseErrors() {
        assertEquals(
            "Email atau password salah.",
            AuthRepository.translateAuthError("Invalid login credentials")
        )
        assertEquals(
            "Username ini sudah dipakai.",
            AuthRepository.translateAuthError("USERNAME_TAKEN: already exists")
        )
    }

    @Test
    fun stripsMachinePrefixFromRpcError() {
        assertEquals(
            "token tidak ditemukan",
            AuthRepository.stripRpcCode("TOKEN_UNAVAILABLE: token tidak ditemukan", "fallback")
        )
    }
}
