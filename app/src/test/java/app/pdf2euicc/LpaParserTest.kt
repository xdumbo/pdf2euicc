package app.pdf2euicc

import org.junit.Assert.assertEquals
import org.junit.Test

class LpaParserTest {
    @Test
    fun extractsActivationCodeAndMatchingId() {
        assertEquals(
            listOf("LPA:1\$smdp.example.com\$ABC-123"),
            LpaParser.findAll("Install eSIM: LPA:1\$smdp.example.com\$ABC-123")
        )
    }

    @Test
    fun extractsWithoutMatchingIdAndNormalizesScheme() {
        assertEquals(
            listOf("LPA:1\$smdp.example.com"),
            LpaParser.findAll("lpa:1\$smdp.example.com")
        )
    }

    @Test
    fun ignoresInvalidVersionAndRemovesDuplicates() {
        assertEquals(
            listOf("LPA:1\$smdp.example.com"),
            LpaParser.findAll("LPA:2\$wrong.example LPA:1\$smdp.example.com LPA:1\$smdp.example.com")
        )
    }

    @Test
    fun normalizesSpacingAndStripsSentencePunctuation() {
        assertEquals(
            listOf("LPA:1\$smdp.example.com\$ABC-123"),
            LpaParser.findAll("Activation: LPA : 1 \$ smdp.example.com \$ ABC-123.")
        )
    }

    @Test
    fun doesNotAcceptPartialUrlOrEmbeddedToken() {
        assertEquals(
            emptyList<String>(),
            LpaParser.findAll("XLPA:1\$host.example/path")
        )
    }
}
