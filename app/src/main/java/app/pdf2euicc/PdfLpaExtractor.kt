package app.pdf2euicc

import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.rendering.ImageType
import com.tom_roush.pdfbox.rendering.PDFRenderer
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.InputStream
import kotlin.math.min
import kotlin.math.sqrt

class PdfLpaExtractor {
    fun extract(input: InputStream): List<String> {
        val found = linkedSetOf<String>()
        PDDocument.load(input).use { document ->
            val text = PDFTextStripper().getText(document)
            found += LpaParser.findAll(text)

            val renderer = PDFRenderer(document)
            val scanner = BarcodeScanning.getClient()
            try {
                for (pageIndex in 0 until document.numberOfPages) {
                    val page = document.getPage(pageIndex)
                    val box = page.cropBox
                    val pageArea = box.width.toDouble() * box.height.toDouble()
                    val scale = min(4f, sqrt(MAX_RENDERED_PIXELS / pageArea).toFloat())
                    val bitmap = renderer.renderImage(pageIndex, scale, ImageType.RGB)
                    try {
                        val barcodes = Tasks.await(
                            scanner.process(InputImage.fromBitmap(bitmap, 0))
                        )
                        barcodes.forEach { barcode ->
                            barcode.rawValue?.let(LpaParser::findAll)?.forEach(found::add)
                        }
                    } finally {
                        bitmap.recycle()
                    }
                }
            } finally {
                scanner.close()
            }
        }
        return LpaParser.preferComplete(found)
    }

    companion object {
        private const val MAX_RENDERED_PIXELS = 8_000_000.0
    }
}
