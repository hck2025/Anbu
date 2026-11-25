package com.kghc4232.anbu.notify

import org.junit.Assert.*
import org.junit.Test

class SmsComposeRequestTest {
    @Test fun normalizedRecipientAndBodyAreKeptSeparate() {
        val body = "테스트 본문 & ? # +"
        val request = smsComposeRequest("010-0000-0001", body)
        assertEquals("smsto:01000000001", request.uri)
        assertEquals(body, request.body)
        assertFalse(request.uri.contains(body))
    }
    @Test fun recipientsHaveDifferentPendingIntentData() {
        assertNotEquals(smsComposeRequest("01000000001", "a").uri, smsComposeRequest("01000000002", "a").uri)
    }
    @Test(expected = IllegalArgumentException::class) fun invalidRecipientIsRejected() {
        smsComposeRequest("", "test")
    }
}
