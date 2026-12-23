package com.dmonlab.channeler.data.remote

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FourChanClientFactoryTest {

    @Test
    fun mediaClientDisablesCrossSchemeSslRedirects() {
        val client = FourChanClientFactory.createMediaClient()

        assertTrue(client.followRedirects)
        assertFalse(client.followSslRedirects)
    }

    @Test
    fun postClientDisablesCrossSchemeSslRedirectsAndCache() {
        val client = FourChanClientFactory.createPostClient()

        assertTrue(client.followRedirects)
        assertFalse(client.followSslRedirects)
        assertNull(client.cache)
    }
}
