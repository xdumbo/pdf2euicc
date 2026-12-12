package app.pdf2euicc

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private lateinit var status: TextView
    private lateinit var results: LinearLayout
    private lateinit var chooseButton: Button
    private var currentTask = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        PDFBoxResourceLoader.init(applicationContext)
        buildScreen()
        handleIncomingIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onDestroy() {
        currentTask++
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun buildScreen() {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(28), dp(24), dp(24))
            setBackgroundColor(0xFFF5F7F6.toInt())
        }

        content.addView(TextView(this).apply {
            text = "从 Trip.com PDF 中查找 eSIM 激活信息"
            textSize = 22f
            setTextColor(0xFF14201D.toInt())
        })
        content.addView(TextView(this).apply {
            text = "在 Trip.com 订单中分享 PDF 到本应用，或选择已下载的 PDF。文件只在本机读取。"
            textSize = 15f
            setTextColor(0xFF53615D.toInt())
            setPadding(0, dp(12), 0, dp(20))
        })
        chooseButton = Button(this).apply {
            text = "选择 PDF"
            setOnClickListener { choosePdf() }
        }
        content.addView(chooseButton)
        status = TextView(this).apply {
            text = "等待接收 PDF"
            textSize = 15f
            setTextColor(0xFF34433E.toInt())
            setPadding(0, dp(20), 0, dp(12))
        }
        content.addView(status)
        results = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val scrollView = ScrollView(this).apply {
            addView(results)
        }
        content.addView(scrollView, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        content.addView(TextView(this).apply {
            text = "本应用仅提取并转交链接。能否安装 eSIM 仍取决于设备是否具备兼容的 eUICC，以及 EasyEUICC 和系统支持。"
            textSize = 12f
            setTextColor(0xFF687570.toInt())
            setPadding(0, dp(16), 0, 0)
        })
        setContentView(content)
    }

    private fun handleIncomingIntent(incoming: Intent?) {
        val uris = when (incoming?.action) {
            Intent.ACTION_SEND -> listOfNotNull(
                incoming.getParcelableExtra(Intent.EXTRA_STREAM) as? Uri
                    ?: incoming.clipData?.getItemAt(0)?.uri
            )
            Intent.ACTION_SEND_MULTIPLE -> {
                val streams = incoming.getParcelableArrayListExtra<Uri>(Intent.EXTRA_STREAM)
                streams?.toList() ?: (0 until (incoming.clipData?.itemCount ?: 0))
                    .mapNotNull { incoming.clipData?.getItemAt(it)?.uri }
            }
            else -> emptyList()
        }
        val uri = uris.firstOrNull()
            ?: incoming?.clipData?.getItemAt(0)?.uri
            ?: incoming?.data
        if (uri != null) processPdf(uri)
    }

    private fun choosePdf() {
        val picker = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "application/pdf"
        }
        startActivityForResult(picker, REQUEST_PDF)
    }

    @Deprecated("Use the document picker result API when migrating to AndroidX")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_PDF && resultCode == RESULT_OK) {
            data?.data?.let(::processPdf)
        }
    }

    private fun processPdf(uri: Uri) {
        val task = ++currentTask
        chooseButton.isEnabled = false
        results.removeAllViews()
        status.text = "正在本机分析 PDF…"
        executor.execute {
            val outcome: Result<List<String>> = try {
                val input = contentResolver.openInputStream(uri)
                    ?: error("无法打开所选文件")
                Result.success(input.use { PdfLpaExtractor().extract(it) })
            } catch (exception: Exception) {
                Result.failure<List<String>>(exception)
            }
            mainHandler.post {
                if (isFinishing || isDestroyed || task != currentTask) return@post
                chooseButton.isEnabled = true
                outcome.fold(
                    onSuccess = { links ->
                        if (links.isEmpty()) {
                            status.text = "没有找到支持的 eSIM 超链接。请确认 PDF 中包含 Apple 或 Android eSIM 激活链接。"
                        } else {
                            status.text = "找到 ${links.size} 个激活链接。选择一个交由系统打开："
                            links.forEachIndexed { index, link -> addLink(index + 1, link) }
                        }
                    },
                    onFailure = { exception ->
                        status.text = "读取 PDF 失败：${exception.localizedMessage ?: "文件格式或权限错误"}"
                    }
                )
            }
        }
    }

    private fun addLink(index: Int, lpa: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setBackgroundColor(0xFFFFFFFF.toInt())
        }
        card.addView(TextView(this).apply {
            text = "激活链接 $index"
            textSize = 14f
            setTextColor(0xFF53615D.toInt())
        })
        card.addView(TextView(this).apply {
            text = lpa
            textSize = 14f
            setTextColor(0xFF14201D.toInt())
            setPadding(0, dp(6), 0, dp(8))
        })
        card.addView(Button(this).apply {
            text = "用 EasyEUICC 打开"
            gravity = Gravity.CENTER
            setOnClickListener { openLpa(lpa) }
        })
        val params = LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT
        ).apply {
            bottomMargin = dp(12)
        }
        results.addView(card, params)
    }

    private fun openLpa(lpa: String) {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(lpa))
        try {
            startActivity(Intent.createChooser(intent, "选择 eSIM 助手"))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(this, "未找到可以处理 LPA 链接的应用，请先安装 EasyEUICC。", Toast.LENGTH_LONG).show()
        }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        private const val REQUEST_PDF = 1001
    }
}
