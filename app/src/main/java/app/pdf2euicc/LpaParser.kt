package app.pdf2euicc

import java.net.URI
import java.net.URISyntaxException
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

object LpaParser {
    private val pattern = Regex(
        """(?i)(?<![A-Za-z0-9])LPA[ \t]*:[ \t]*1[ \t]*\$[ \t]*([A-Za-z0-9](?:[A-Za-z0-9.-]|\r?\n[ \t]*)*[A-Za-z0-9]|[A-Za-z0-9])(?:[ \t]*(?:\r?\n[ \t]*)*\$[ \t]*([A-Za-z0-9._~%=-]+(?:\r?\n[ \t]*[A-Za-z0-9._~%=-]+)*))?(?=$|[\s,;.!?)}\]])"""
    )

    fun findAll(text: String): List<String> {
        val candidates = pattern.findAll(text)
            .map { match ->
                buildString {
                    append("LPA:1$")
                    append(match.groupValues[1].replace(Regex("""\s+"""), ""))
                    val matchingId = match.groupValues[2].replace(Regex("""\s+"""), "")
                    if (matchingId.isNotEmpty()) {
                        append('$')
                        append(matchingId.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}'))
                    }
                }
            }
            .filter { it.substringAfter('$').isNotBlank() }
            .distinct()
            .toList()

        return preferComplete(candidates)
    }

    fun fromActivationUrl(url: String): List<String> {
        val uri = try {
            URI(url)
        } catch (_: URISyntaxException) {
            return emptyList()
        }

        val host = uri.host?.lowercase() ?: return emptyList()
        if (uri.scheme?.equals("https", ignoreCase = true) != true ||
            host !in setOf("esimsetup.apple.com", "esimsetup.android.com") ||
            uri.userInfo != null ||
            uri.port !in setOf(-1, 443) ||
            uri.path !in setOf("/esim_qrcode_provisioning", "/esim_qrcode_provisioning/")
        ) {
            return emptyList()
        }

        val cardData = uri.rawQuery
            ?.split('&')
            ?.firstNotNullOfOrNull { parameter ->
                val parts = parameter.split('=', limit = 2)
                val name = decodeQueryComponent(parts[0]) ?: return@firstNotNullOfOrNull null
                if (name != "carddata" || parts.size != 2) {
                    null
                } else {
                    decodeQueryComponent(parts[1])
                }
            }
            ?: return emptyList()

        val compactCardData = cardData.replace(Regex("""\s+"""), "")
        val match = pattern.matchEntire(compactCardData) ?: return emptyList()
        val activation = buildString {
            append("LPA:1$")
            append(match.groupValues[1])
            match.groupValues[2].takeIf(String::isNotEmpty)?.let {
                append('$')
                append(it)
            }
        }

        return listOf(activation)
    }

    fun preferComplete(candidates: Iterable<String>): List<String> {
        val uniqueCandidates = candidates.distinct()
        return uniqueCandidates.filterNot { candidate ->
            val fields = candidate.removePrefix("LPA:1$").split('$')
            val candidateServer = fields[0]
            val matchingId = fields.getOrNull(1).orEmpty()
            uniqueCandidates.any { other ->
                val otherFields = other.removePrefix("LPA:1$").split('$')
                val otherId = otherFields.getOrNull(1)
                other != candidate &&
                    otherFields[0] == candidateServer &&
                    otherId != null &&
                    otherId.length > matchingId.length &&
                    otherId.startsWith(matchingId)
            }
        }
    }

    private fun decodeQueryComponent(value: String): String? =
        try {
            URLDecoder.decode(value, StandardCharsets.UTF_8.name())
        } catch (_: IllegalArgumentException) {
            null
        }
    }
