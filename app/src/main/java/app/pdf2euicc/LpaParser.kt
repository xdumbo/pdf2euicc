package app.pdf2euicc

object LpaParser {
    private val pattern = Regex(
        """(?i)(?<![A-Za-z0-9])LPA\s*:\s*1\s*\$\s*([A-Za-z0-9](?:[A-Za-z0-9.-]*[A-Za-z0-9])?)(?:\s*\$\s*([A-Za-z0-9._~%=-]+))?(?=$|[\s,;.!?)}\]])"""
    )

    fun findAll(text: String): List<String> =
        pattern.findAll(text)
            .map { match ->
                buildString {
                    append("LPA:1$")
                    append(match.groupValues[1])
                    val matchingId = match.groupValues[2]
                    if (matchingId.isNotEmpty()) {
                        append('$')
                        append(matchingId.trimEnd('.', ',', ';', ':', '!', '?', ')', ']', '}'))
                    }
                }
            }
            .filter { it.substringAfter('$').isNotBlank() }
            .distinct()
            .toList()
}
