package app.pdf2euicc

import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.interactive.action.PDActionURI
import com.tom_roush.pdfbox.pdmodel.interactive.annotation.PDAnnotationLink
import java.io.InputStream

class PdfLpaExtractor {
    fun extract(input: InputStream): List<String> {
        val found = linkedSetOf<String>()
        PDDocument.load(input).use { document ->
            for (page in document.pages) {
                for (annotation in page.annotations) {
                    val link = annotation as? PDAnnotationLink ?: continue
                    val uri = (link.action as? PDActionURI)?.uri ?: continue
                    found += LpaParser.fromActivationUrl(uri)
                }
            }
        }
        return LpaParser.preferComplete(found)
    }
}
