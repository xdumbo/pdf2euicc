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
    fun prefersCompleteCodeAcrossExtractedLinks() {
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

    @Test
    fun extractsAppleActivationUrlCardDataOnly() {
        assertEquals(
            listOf("LPA:1\$global.toprsp.com\$5B43D24E6BC84467B741EA6A8852C430"),
            LpaParser.fromActivationUrl(
                "https://esimsetup.apple.com/esim_qrcode_provisioning?carddata=" +
                    "LPA:1\$global.toprsp.com\$5B43D24E6BC84467B741EA6A8852C430"
            )
        )
    }

    @Test
    fun extractsAndroidActivationUrlCardDataOnly() {
        assertEquals(
            listOf("LPA:1\$global.toprsp.com\$5B43D24E6BC84467B741EA6A8852C430"),
            LpaParser.fromActivationUrl(
                "https://esimsetup.android.com/esim_qrcode_provisioning/?carddata=" +
                    "LPA:1\$global.toprsp.com\$5B43D24E6BC84467B741EA6A8852C430"
            )
        )
    }

    @Test
    fun extractsUrlEncodedCardData() {
        assertEquals(
            listOf("LPA:1\$global.toprsp.com\$CODE-123"),
            LpaParser.fromActivationUrl(
                "https://esimsetup.android.com/esim_qrcode_provisioning/" +
                    "?carddata=LPA%3A1%24global.toprsp.com%24CODE-123"
            )
        )
    }

    @Test
    fun rejectsNonEsimUrlsAndExtraTextAroundCardData() {
        assertEquals(
            emptyList<String>(),
            LpaParser.fromActivationUrl(
                "https://example.com/esim_qrcode_provisioning?carddata=" +
                    "LPA:1\$global.toprsp.com\$CODE-123"
            )
        )
        assertEquals(
            emptyList<String>(),
            LpaParser.fromActivationUrl(
                "https://esimsetup.apple.com/esim_qrcode_provisioning?carddata=" +
                    "Here is LPA:1\$global.toprsp.com\$CODE-123"
            )
        )
    }

    @Test
    fun rejectsNonHttpsAndUnexpectedProvisioningPath() {
        assertEquals(
            emptyList<String>(),
            LpaParser.fromActivationUrl(
                "http://esimsetup.apple.com/esim_qrcode_provisioning?carddata=" +
                    "LPA:1\$global.toprsp.com\$CODE-123"
            )
        )
        assertEquals(
            emptyList<String>(),
            LpaParser.fromActivationUrl(
                "https://esimsetup.apple.com/other?carddata=" +
                    "LPA:1\$global.toprsp.com\$CODE-123"
            )
        )
    }
}
