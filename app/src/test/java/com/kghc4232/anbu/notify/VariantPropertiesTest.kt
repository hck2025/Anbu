package com.kghc4232.anbu.notify

import anbu.build.VariantProperties
import java.io.StringReader
import org.junit.Assert.*
import org.junit.Test

class VariantPropertiesTest {
    private fun parse(text: String) = VariantProperties.read(StringReader(text))
    @Test fun allApprovedVariantsParse() {
        listOf("common" to 1, "send-sms" to 1, "sendto" to 2).forEach { (variant, code) ->
            val parsed = parse("variant=$variant\nversionCode=$code\nversionName=1.0.0\n")
            assertEquals(variant, parsed.variant)
            assertEquals(code, parsed.versionCode)
            assertEquals("1.0.0", parsed.versionName)
        }
    }
    @Test fun commentsAndWhitespaceParse() {
        assertEquals("common", parse("# sample\nvariant= common \nversionCode= 1\nversionName=1.0.0").variant)
    }
    @Test fun missingPrivacyPolicyUrlIsEmpty() {
        assertEquals("", parse("variant=common\nversionCode=1\nversionName=1.0.0").privacyPolicyUrl)
    }
    @Test fun httpsPrivacyPolicyUrlIsTrimmedAndKeepsMetadata() {
        val url = "https://example.org/privacy?lang=ko&version=1#policy"
        listOf("common" to 1, "send-sms" to 1, "sendto" to 2).forEach { (variant, code) ->
            val parsed = parse("variant=$variant\nversionCode=$code\nversionName=1.0.0\nprivacyPolicyUrl= $url  ")
            assertEquals(url, parsed.privacyPolicyUrl)
            assertEquals(variant, parsed.variant)
            assertEquals(code, parsed.versionCode)
            assertEquals("1.0.0", parsed.versionName)
        }
    }
    @Test fun blankOrNonHttpsPrivacyPolicyUrlIsEmpty() {
        listOf("", "  ", "http://example.org/privacy", "file:///privacy", "javascript:alert(1)",
            "example.org/privacy", "HTTPS://example.org/privacy").forEach { url ->
            assertEquals("", parse("variant=common\nversionCode=1\nversionName=1.0.0\nprivacyPolicyUrl=$url").privacyPolicyUrl)
        }
    }
    @Test fun optionalPrivacyPolicyUrlKeepsStrictMetadataValidation() {
        listOf("variant=common\nversionCode=1", "variant=common\nversionCode=0\nversionName=1.0.0",
            "variant=common\nversionCode=1\nversionName=1.0.0\nextra=yes").forEach { metadata ->
            assertThrows(IllegalArgumentException::class.java) {
                parse("$metadata\nprivacyPolicyUrl=https://example.org/privacy")
            }
        }
    }
    @Test fun invalidMetadataFailsClosed() {
        listOf("variant=other\nversionCode=1\nversionName=1.0.0", "variant=common\nversionCode=0\nversionName=1.0.0",
            "variant=common\nversionCode=x\nversionName=1.0.0", "variant=common\nversionCode=1\nversionName=bad",
            "variant=common\nversionCode=1", "variant=common\nversionCode=1\nversionName=1.0.0\nextra=yes").forEach {
            assertThrows(IllegalArgumentException::class.java) { parse(it) }
        }
    }
}
