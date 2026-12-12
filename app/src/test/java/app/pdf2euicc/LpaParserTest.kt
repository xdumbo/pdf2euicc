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

    @Test
    fun joinsLineWrappedMatchingId() {
        assertEquals(
            listOf("LPA:1\$smdp.example.com\$ABC-123456"),
            LpaParser.findAll("LPA:1\$smdp.example.com\$ABC-123\n456")
        )
    }

    @Test
    fun joinsLineWrappedServerAddressAndSeparator() {
        assertEquals(
            listOf("LPA:1\$smdp.example.com\$ABC-123"),
            LpaParser.findAll("LPA:1\$smdp.exam\nple.com\n\$ABC-123")
        )
    }

    @Test
    fun prefersCompleteCodeOverMatchingPrefix() {
        assertEquals(
            listOf("LPA:1\$smdp.example.com\$ABC-123456"),
            LpaParser.findAll(
                "LPA:1\$smdp.example.com\$ABC-123 LPA:1\$smdp.example.com\$ABC-123456"
            )
        )
    }

    @Test
    fun prefersCompleteCodeAcrossTextAndQrResults() {
        assertEquals(
            listOf("LPA:1\$smdp.example.com\$ABC-123456"),
            LpaParser.preferComplete(
                listOf(
                    "LPA:1\$smdp.example.com\$ABC-123",
                    "LPA:1\$smdp.example.com\$ABC-123456"
                )
            )
        )
    }

    @Test
    fun prefersActivationCodeOverServerOnlyCandidate() {
        assertEquals(
            listOf("LPA:1\$smdp.example.com\$ABC-123"),
            LpaParser.preferComplete(
                listOf("LPA:1\$smdp.example.com", "LPA:1\$smdp.example.com\$ABC-123")
            )
        )
    }
}
