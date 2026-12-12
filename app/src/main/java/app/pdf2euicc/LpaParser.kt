package app.pdf2euicc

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
}
