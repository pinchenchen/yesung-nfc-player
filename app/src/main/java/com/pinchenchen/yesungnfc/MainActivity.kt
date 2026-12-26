package com.pinchenchen.yesungnfc

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.View
import android.view.WindowInsets
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class MainActivity : Activity() {

    private enum class ScanMode { IDLE, WRITE, READ }

    private data class TrackOption(val key: String?, val label: String, val targetUrl: String?)

    private val albumLabels = linkedMapOf(
        "01" to "01 — Here I Am (문 열어봐)",
        "02" to "02 — Spring Falling (Paper Umbrella)",
        "03" to "03 — Pink Magic",
        "04" to "04 — Beautiful Night",
        "05" to "05 — Sensory Flows (Small Things)",
        "06" to "06 — Floral Sense (Feat. WINTER)",
        "07" to "07 — Unfading Sense (Scented Things)",
        "08" to "08 — It's Complicated",
        "09" to "09 — Where We Are (Pedazos)"
    )

    private val executor = Executors.newCachedThreadPool()
    private var nfcAdapter: NfcAdapter? = null
    private var scanMode = ScanMode.IDLE
    private var trackOptions: List<TrackOption> = emptyList()
    private var latestRelease: AppUpdater.ReleaseInfo? = null
    private var isDownloadingUpdate = false

    private lateinit var rootContainer: LinearLayout
    private lateinit var tvSubtitle: TextView
    private lateinit var tvNfcState: TextView
    private lateinit var bannerScanning: LinearLayout
    private lateinit var tvBannerMessage: TextView
    private lateinit var btnCancelScan: Button
    private lateinit var btnRefreshLinks: Button
    private lateinit var spinnerAlbum: Spinner
    private lateinit var etCustomKey: EditText
    private lateinit var tvWritePreview: TextView
    private lateinit var tvTargetUrl: TextView
    private lateinit var cbMimeMode: CheckBox
    private lateinit var btnWriteNfc: Button
    private lateinit var btnReadNfc: Button
    private lateinit var tvNfcResult: TextView
    private lateinit var tvUpdateStatus: TextView
    private lateinit var progressUpdate: ProgressBar
    private lateinit var btnCheckUpdate: Button
    private lateinit var btnInstallUpdate: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        applyEdgeToEdgeInsets()

        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        tvSubtitle.text = "v${BuildConfig.VERSION_NAME} • $packageName"

        setupTrackSpinner(albumLabels.keys.associateWith { "" })
        setupListeners()
        refreshNfcStatus()
        fetchLinksFromGitHub(showToast = false)
        checkForUpdates(silent = true)
    }

    override fun onResume() {
        super.onResume()
        refreshNfcStatus()
        if (scanMode != ScanMode.IDLE) enableNfcReader()
    }

    override fun onPause() {
        disableNfcReader()
        super.onPause()
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun bindViews() {
        rootContainer = findViewById(R.id.rootContainer)
        tvSubtitle = findViewById(R.id.tvSubtitle)
        tvNfcState = findViewById(R.id.tvNfcState)
        bannerScanning = findViewById(R.id.bannerScanning)
        tvBannerMessage = findViewById(R.id.tvBannerMessage)
        btnCancelScan = findViewById(R.id.btnCancelScan)
        btnRefreshLinks = findViewById(R.id.btnRefreshLinks)
        spinnerAlbum = findViewById(R.id.spinnerAlbum)
        etCustomKey = findViewById(R.id.etCustomKey)
        tvWritePreview = findViewById(R.id.tvWritePreview)
        tvTargetUrl = findViewById(R.id.tvTargetUrl)
        cbMimeMode = findViewById(R.id.cbMimeMode)
        btnWriteNfc = findViewById(R.id.btnWriteNfc)
        btnReadNfc = findViewById(R.id.btnReadNfc)
        tvNfcResult = findViewById(R.id.tvNfcResult)
        tvUpdateStatus = findViewById(R.id.tvUpdateStatus)
        progressUpdate = findViewById(R.id.progressUpdate)
        btnCheckUpdate = findViewById(R.id.btnCheckUpdate)
        btnInstallUpdate = findViewById(R.id.btnInstallUpdate)
    }

    private fun applyEdgeToEdgeInsets() {
        val base = (20 * resources.displayMetrics.density).toInt()
        rootContainer.setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val sys = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                view.setPadding(base + sys.left, base + sys.top, base + sys.right, base + sys.bottom)
            } else {
                @Suppress("DEPRECATION")
                view.setPadding(
                    base + insets.systemWindowInsetLeft,
                    base + insets.systemWindowInsetTop,
                    base + insets.systemWindowInsetRight,
                    base + insets.systemWindowInsetBottom
                )
            }
            insets
        }
    }

    private fun setupListeners() {
        tvNfcState.setOnClickListener {
            if (nfcAdapter?.isEnabled == false) {
                try { startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) } catch (_: Exception) {}
            }
        }

        spinnerAlbum.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                etCustomKey.visibility = if (trackOptions.getOrNull(pos)?.key == null) View.VISIBLE else View.GONE
                updateWritePreview()
            }
            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        etCustomKey.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) = updateWritePreview()
        })

        cbMimeMode.setOnCheckedChangeListener { _, _ -> updateWritePreview() }
        btnRefreshLinks.setOnClickListener { fetchLinksFromGitHub(showToast = true) }

        btnWriteNfc.setOnClickListener {
            val key = currentSelectedKey()
            if (key.isNullOrBlank()) {
                Toast.makeText(this, "請輸入有效的 Key（例如 01）", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!ensureNfcReady()) return@setOnClickListener
            enterScanMode(ScanMode.WRITE, "寫入模式（#$key）：請將 NFC 標籤靠近手機背面...")
        }

        btnReadNfc.setOnClickListener {
            if (!ensureNfcReady()) return@setOnClickListener
            enterScanMode(ScanMode.READ, "讀取模式：請將 NFC 標籤靠近手機背面...")
        }

        btnCancelScan.setOnClickListener { exitScanMode("已取消 NFC 掃描。") }
        btnCheckUpdate.setOnClickListener { checkForUpdates(silent = false) }
        btnInstallUpdate.setOnClickListener { startDownloadAndInstall() }
    }

    private fun refreshNfcStatus() {
        val adapter = nfcAdapter
        when {
            adapter == null -> {
                tvNfcState.text = "✕ 此裝置不支援 NFC"
                tvNfcState.setTextColor(0xFFF87171.toInt())
            }
            adapter.isEnabled -> {
                tvNfcState.text = "● NFC 已開啟"
                tvNfcState.setTextColor(0xFF4ADE80.toInt())
            }
            else -> {
                tvNfcState.text = "⚠ NFC 未開啟（點此前往設定）"
                tvNfcState.setTextColor(0xFFFBBF24.toInt())
            }
        }
    }

    private fun ensureNfcReady(): Boolean {
        val adapter = nfcAdapter ?: return false.also {
            Toast.makeText(this, "此裝置不支援 NFC", Toast.LENGTH_SHORT).show()
        }
        if (!adapter.isEnabled) {
            Toast.makeText(this, "請先開啟 NFC", Toast.LENGTH_SHORT).show()
            try { startActivity(Intent(Settings.ACTION_NFC_SETTINGS)) } catch (_: Exception) {}
            return false
        }
        return true
    }

    private fun enterScanMode(mode: ScanMode, message: String) {
        scanMode = mode
        tvBannerMessage.text = message
        bannerScanning.visibility = View.VISIBLE
        enableNfcReader()
    }

    private fun exitScanMode(resultText: String? = null) {
        scanMode = ScanMode.IDLE
        bannerScanning.visibility = View.GONE
        disableNfcReader()
        if (!resultText.isNullOrBlank()) tvNfcResult.text = resultText
    }

    private fun enableNfcReader() {
        val flags = NfcAdapter.FLAG_READER_NFC_A or
            NfcAdapter.FLAG_READER_NFC_B or
            NfcAdapter.FLAG_READER_NFC_F or
            NfcAdapter.FLAG_READER_NFC_V
        nfcAdapter?.enableReaderMode(this, { tag -> onTagDiscovered(tag) }, flags, null)
    }

    private fun disableNfcReader() {
        try { nfcAdapter?.disableReaderMode(this) } catch (_: Exception) {}
    }

    private fun onTagDiscovered(tag: Tag) {
        when (scanMode) {
            ScanMode.WRITE -> {
                val key = currentSelectedKey() ?: return runOnUiThread { exitScanMode("未指定有效編號。") }
                val res = NfcTagManager.writeTag(tag, key, mimeOnly = cbMimeMode.isChecked)
                runOnUiThread {
                    vibrate(res.success)
                    exitScanMode("${if (res.success) "✅ " else "❌ "}${res.message}")
                    Toast.makeText(this, if (res.success) "寫入成功" else "寫入失敗", Toast.LENGTH_SHORT).show()
                }
            }
            ScanMode.READ -> {
                val info = NfcTagManager.readTag(tag)
                val status = when (info.isWritable) {
                    true -> "可寫入"
                    false -> "唯讀"
                    null -> "未知"
                }
                val size = if (info.usedBytes != null && info.maxBytes != null) {
                    "${info.usedBytes} / ${info.maxBytes} bytes"
                } else "未知"
                val report = buildString {
                    appendLine("Tag ID：${info.idHex}（$size，$status）")
                    info.recordsSummary.forEach { appendLine(it) }
                }.trim()
                runOnUiThread {
                    vibrate(true)
                    exitScanMode(report)
                }
            }
            ScanMode.IDLE -> Unit
        }
    }

    private fun vibrate(success: Boolean) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as? Vibrator
            }
            vibrator?.vibrate(VibrationEffect.createOneShot(if (success) 60L else 180L, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {}
    }

    private fun setupTrackSpinner(links: Map<String, String>) {
        val previousKey = currentSelectedKey()
        val list = links.keys.sorted().map { k ->
            TrackOption(k, albumLabels[k] ?: "$k — 自訂曲目", links[k]?.takeIf { it.isNotBlank() })
        } + TrackOption(null, "自訂編號（手動輸入 Key）", null)
        trackOptions = list

        spinnerAlbum.adapter = ArrayAdapter(this, R.layout.spinner_item, list.map { it.label }).apply {
            setDropDownViewResource(R.layout.spinner_dropdown_item)
        }
        if (!previousKey.isNullOrBlank()) {
            val idx = list.indexOfFirst { it.key == previousKey }
            if (idx >= 0) spinnerAlbum.setSelection(idx)
        }
        updateWritePreview()
    }

    private fun currentSelectedKey(): String? {
        val selected = trackOptions.getOrNull(spinnerAlbum.selectedItemPosition) ?: return null
        return selected.key ?: etCustomKey.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun updateWritePreview() {
        val key = currentSelectedKey()
        if (key.isNullOrBlank()) {
            tvWritePreview.text = "請輸入編號 Key"
            tvTargetUrl.text = ""
            return
        }
        val mimeOnly = cbMimeMode.isChecked
        val bytes = NfcTagManager.buildMessage(key, mimeOnly).toByteArray().size
        tvWritePreview.text = if (mimeOnly) {
            "MIME：${NfcTagManager.MIME_TYPE} → #$key（$bytes bytes）"
        } else {
            "${NfcTagManager.buildNfcUrl(key)}（$bytes bytes）"
        }
        val target = trackOptions.getOrNull(spinnerAlbum.selectedItemPosition)?.targetUrl
        tvTargetUrl.text = if (!target.isNullOrBlank()) "目標：$target" else "目標：感應時動態讀取 GitHub links.json"
    }

    private fun fetchLinksFromGitHub(showToast: Boolean) {
        btnRefreshLinks.isEnabled = false
        executor.execute {
            try {
                val conn = (URL("${NfcTagManager.RAW_LINKS_URL}?t=${System.currentTimeMillis()}").openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    useCaches = false
                    setRequestProperty("Cache-Control", "no-cache")
                }
                val text = try {
                    if (conn.responseCode !in 200..299) throw IllegalStateException("HTTP ${conn.responseCode}")
                    conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } finally {
                    conn.disconnect()
                }
                val json = JSONObject(text)
                val map = linkedMapOf<String, String>()
                json.keys().forEach { k -> map[k] = json.optString(k).trim() }
                if (map.isNotEmpty()) {
                    runOnUiThread {
                        setupTrackSpinner(map)
                        btnRefreshLinks.isEnabled = true
                        if (showToast) Toast.makeText(this, "已同步 ${map.size} 首曲目", Toast.LENGTH_SHORT).show()
                    }
                    return@execute
                }
            } catch (e: Exception) {
                if (showToast) runOnUiThread { Toast.makeText(this, "同步失敗：${e.message}", Toast.LENGTH_SHORT).show() }
            }
            runOnUiThread { btnRefreshLinks.isEnabled = true }
        }
    }

    private fun checkForUpdates(silent: Boolean) {
        if (isDownloadingUpdate) return
        btnCheckUpdate.isEnabled = false
        if (!silent) tvUpdateStatus.text = "正在檢查更新..."

        executor.execute {
            try {
                val info = AppUpdater.checkLatestRelease(BuildConfig.VERSION_NAME)
                latestRelease = info
                runOnUiThread {
                    btnCheckUpdate.isEnabled = true
                    if (info.hasUpdate && !info.apkDownloadUrl.isNullOrBlank()) {
                        tvUpdateStatus.text = "發現新版本 ${info.tagName}（目前 v${BuildConfig.VERSION_NAME}）"
                        setInstallEnabled(true)
                    } else {
                        tvUpdateStatus.text = "已是最新版本（v${BuildConfig.VERSION_NAME}）"
                        setInstallEnabled(false)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    btnCheckUpdate.isEnabled = true
                    if (!silent) tvUpdateStatus.text = "檢查失敗：${e.message ?: "請檢查網路"}"
                }
            }
        }
    }

    private fun startDownloadAndInstall() {
        val release = latestRelease ?: return
        val apkUrl = release.apkDownloadUrl ?: return
        if (isDownloadingUpdate) return

        if (!packageManager.canRequestPackageInstalls()) {
            tvUpdateStatus.text = "請先允許安裝未知應用程式，設定完成後再點一次下載。"
            try {
                startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
            } catch (_: Exception) {}
            return
        }

        isDownloadingUpdate = true
        btnCheckUpdate.isEnabled = false
        setInstallEnabled(false)
        progressUpdate.visibility = View.VISIBLE
        progressUpdate.isIndeterminate = true
        tvUpdateStatus.text = "正在下載 ${release.tagName}..."

        executor.execute {
            try {
                val apkFile = AppUpdater.downloadApk(this, apkUrl) { downloaded, total ->
                    runOnUiThread {
                        if (total > 0) {
                            progressUpdate.isIndeterminate = false
                            val pct = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                            progressUpdate.progress = pct
                            tvUpdateStatus.text = "下載中 ${release.tagName}：$pct%"
                        }
                    }
                }
                runOnUiThread {
                    isDownloadingUpdate = false
                    btnCheckUpdate.isEnabled = true
                    setInstallEnabled(true)
                    progressUpdate.visibility = View.GONE
                    tvUpdateStatus.text = "下載完成，正在開啟安裝器..."
                    try { AppUpdater.installApk(this, apkFile) } catch (e: Exception) {
                        tvUpdateStatus.text = "啟動安裝失敗：${e.message}"
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    isDownloadingUpdate = false
                    btnCheckUpdate.isEnabled = true
                    setInstallEnabled(true)
                    progressUpdate.visibility = View.GONE
                    tvUpdateStatus.text = "下載失敗：${e.message}"
                }
            }
        }
    }

    private fun setInstallEnabled(enabled: Boolean) {
        btnInstallUpdate.isEnabled = enabled
        btnInstallUpdate.alpha = if (enabled) 1.0f else 0.45f
    }
}
