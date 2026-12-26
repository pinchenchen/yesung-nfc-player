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

    private enum class ScanMode {
        IDLE,
        WRITE,
        READ
    }

    private data class TrackOption(
        val key: String?,
        val label: String,
        val youtubeUrl: String?
    )

    private val knownAlbumLabels = linkedMapOf(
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
    private var scanMode: ScanMode = ScanMode.IDLE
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
    private lateinit var tvWriteUrlPreview: TextView
    private lateinit var tvTargetYoutube: TextView
    private lateinit var tvSizeEstimate: TextView
    private lateinit var cbIncludeAar: CheckBox
    private lateinit var btnWriteNfc: Button
    private lateinit var btnReadNfc: Button
    private lateinit var btnTestPlay: Button
    private lateinit var tvNfcResult: TextView
    private lateinit var tvUpdateStatus: TextView
    private lateinit var progressUpdate: ProgressBar
    private lateinit var btnCheckUpdate: Button
    private lateinit var btnInstallUpdate: Button
    private lateinit var btnOpenLinksJson: Button
    private lateinit var btnOpenReleases: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        bindViews()
        applyEdgeToEdgeInsets()

        nfcAdapter = NfcAdapter.getDefaultAdapter(this)
        tvSubtitle.text = "版本 v${BuildConfig.VERSION_NAME}  •  AAR: $packageName"

        setupTrackSpinner(defaultLinksMap())
        setupListeners()
        refreshNfcStatus()
        fetchLinksFromGitHub(showToast = false)
        checkForUpdates(silent = true)
    }

    override fun onResume() {
        super.onResume()
        refreshNfcStatus()
        if (scanMode != ScanMode.IDLE) {
            enableNfcReader()
        }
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
        tvWriteUrlPreview = findViewById(R.id.tvWriteUrlPreview)
        tvTargetYoutube = findViewById(R.id.tvTargetYoutube)
        tvSizeEstimate = findViewById(R.id.tvSizeEstimate)
        cbIncludeAar = findViewById(R.id.cbIncludeAar)
        btnWriteNfc = findViewById(R.id.btnWriteNfc)
        btnReadNfc = findViewById(R.id.btnReadNfc)
        btnTestPlay = findViewById(R.id.btnTestPlay)
        tvNfcResult = findViewById(R.id.tvNfcResult)
        tvUpdateStatus = findViewById(R.id.tvUpdateStatus)
        progressUpdate = findViewById(R.id.progressUpdate)
        btnCheckUpdate = findViewById(R.id.btnCheckUpdate)
        btnInstallUpdate = findViewById(R.id.btnInstallUpdate)
        btnOpenLinksJson = findViewById(R.id.btnOpenLinksJson)
        btnOpenReleases = findViewById(R.id.btnOpenReleases)
    }

    private fun applyEdgeToEdgeInsets() {
        val basePad = (20 * resources.displayMetrics.density).toInt()
        rootContainer.setOnApplyWindowInsetsListener { view, insets ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val sys = insets.getInsets(
                    WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
                )
                view.setPadding(
                    basePad + sys.left,
                    basePad + sys.top,
                    basePad + sys.right,
                    basePad + sys.bottom
                )
            } else {
                @Suppress("DEPRECATION")
                view.setPadding(
                    basePad + insets.systemWindowInsetLeft,
                    basePad + insets.systemWindowInsetTop,
                    basePad + insets.systemWindowInsetRight,
                    basePad + insets.systemWindowInsetBottom
                )
            }
            insets
        }
    }

    private fun setupListeners() {
        tvNfcState.setOnClickListener {
            val adapter = nfcAdapter
            if (adapter != null && !adapter.isEnabled) {
                try {
                    startActivity(Intent(Settings.ACTION_NFC_SETTINGS))
                } catch (_: Exception) {
                }
            }
        }

        spinnerAlbum.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, pos: Int, id: Long) {
                val selected = trackOptions.getOrNull(pos)
                etCustomKey.visibility = if (selected?.key == null) View.VISIBLE else View.GONE
                updateWritePreview()
            }

            override fun onNothingSelected(parent: AdapterView<*>?) = Unit
        }

        etCustomKey.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                updateWritePreview()
            }
        })

        cbIncludeAar.setOnCheckedChangeListener { _, _ -> updateWritePreview() }

        btnRefreshLinks.setOnClickListener {
            fetchLinksFromGitHub(showToast = true)
        }

        btnWriteNfc.setOnClickListener {
            val key = currentSelectedKey()
            if (key.isNullOrBlank()) {
                Toast.makeText(this, "請輸入有效的編號 Key（例如 01）", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            if (!ensureNfcReady()) return@setOnClickListener
            enterScanMode(
                ScanMode.WRITE,
                "寫入模式（#$key）：請將 NFC 標籤靠近手機背面感應區..."
            )
        }

        btnReadNfc.setOnClickListener {
            if (!ensureNfcReady()) return@setOnClickListener
            enterScanMode(
                ScanMode.READ,
                "讀取模式：請將 NFC 標籤靠近手機背面感應區..."
            )
        }

        btnCancelScan.setOnClickListener {
            exitScanMode("已取消 NFC 掃描。")
        }

        btnTestPlay.setOnClickListener {
            val selected = trackOptions.getOrNull(spinnerAlbum.selectedItemPosition)
            val targetUrl = selected?.youtubeUrl
            if (targetUrl.isNullOrBlank()) {
                Toast.makeText(this, "目前清單中尚未對應此編號的音樂連結", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            openExternalUrl(targetUrl)
        }

        btnCheckUpdate.setOnClickListener {
            checkForUpdates(silent = false)
        }

        btnInstallUpdate.setOnClickListener {
            startDownloadAndInstall()
        }

        btnOpenLinksJson.setOnClickListener {
            openExternalUrl("https://github.com/pinchenchen/yesung-nfc-player/blob/main/links.json")
        }

        btnOpenReleases.setOnClickListener {
            openExternalUrl(latestRelease?.htmlUrl ?: AppUpdater.RELEASES_PAGE_URL)
        }
    }

    private fun refreshNfcStatus() {
        val adapter = nfcAdapter
        when {
            adapter == null -> {
                tvNfcState.text = "✕ 此裝置不支援 NFC"
                tvNfcState.setTextColor(0xFFF87171.toInt())
            }
            adapter.isEnabled -> {
                tvNfcState.text = "● NFC 已開啟，可隨時讀寫標籤"
                tvNfcState.setTextColor(0xFF4ADE80.toInt())
            }
            else -> {
                tvNfcState.text = "⚠ NFC 未開啟（點此前往系統設定開啟）"
                tvNfcState.setTextColor(0xFFFBBF24.toInt())
            }
        }
    }

    private fun ensureNfcReady(): Boolean {
        val adapter = nfcAdapter
        if (adapter == null) {
            Toast.makeText(this, "此裝置不支援 NFC 功能", Toast.LENGTH_SHORT).show()
            return false
        }
        if (!adapter.isEnabled) {
            Toast.makeText(this, "請先開啟手機 NFC", Toast.LENGTH_SHORT).show()
            try {
                startActivity(Intent(Settings.ACTION_NFC_SETTINGS))
            } catch (_: Exception) {
            }
            return false
        }
        return true
    }

    private fun enterScanMode(mode: ScanMode, bannerText: String) {
        scanMode = mode
        tvBannerMessage.text = bannerText
        bannerScanning.visibility = View.VISIBLE
        enableNfcReader()
    }

    private fun exitScanMode(statusMessage: String? = null) {
        scanMode = ScanMode.IDLE
        bannerScanning.visibility = View.GONE
        disableNfcReader()
        if (!statusMessage.isNullOrBlank()) {
            tvNfcResult.text = statusMessage
        }
    }

    private fun enableNfcReader() {
        val adapter = nfcAdapter ?: return
        val flags = NfcAdapter.FLAG_READER_NFC_A or
            NfcAdapter.FLAG_READER_NFC_B or
            NfcAdapter.FLAG_READER_NFC_F or
            NfcAdapter.FLAG_READER_NFC_V
        adapter.enableReaderMode(this, { tag -> onTagDiscovered(tag) }, flags, null)
    }

    private fun disableNfcReader() {
        try {
            nfcAdapter?.disableReaderMode(this)
        } catch (_: Exception) {
        }
    }

    private fun onTagDiscovered(tag: Tag) {
        when (scanMode) {
            ScanMode.WRITE -> {
                val key = currentSelectedKey()
                if (key.isNullOrBlank()) {
                    runOnUiThread { exitScanMode("寫入失敗：未指定有效編號。") }
                    return
                }
                val url = NfcTagManager.buildNfcUrl(key)
                val aar = if (cbIncludeAar.isChecked) packageName else null
                val result = NfcTagManager.writeTag(tag, url, aar)
                runOnUiThread {
                    vibrateFeedback(result.success)
                    val prefix = if (result.success) "✅ " else "❌ "
                    exitScanMode("$prefix${result.message}")
                    Toast.makeText(
                        this,
                        if (result.success) "NFC 標籤寫入成功！" else "NFC 寫入失敗",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
            ScanMode.READ -> {
                val info = NfcTagManager.readTag(tag)
                val writableText = when (info.isWritable) {
                    true -> "可寫入"
                    false -> "唯讀（已鎖定）"
                    null -> "未知"
                }
                val sizeText = if (info.usedBytes != null && info.maxBytes != null) {
                    "${info.usedBytes} / ${info.maxBytes} bytes"
                } else {
                    "未知"
                }
                val report = buildString {
                    appendLine("🔍 NFC 標籤讀取結果")
                    appendLine("Tag ID：${info.idHex}")
                    appendLine("技術規格：${info.techSummary}")
                    appendLine("容量 / 狀態：$sizeText（$writableText）")
                    appendLine("紀錄內容：")
                    info.recordsSummary.forEach { appendLine("  $it") }
                }.trim()
                runOnUiThread {
                    vibrateFeedback(true)
                    exitScanMode(report)
                }
            }
            ScanMode.IDLE -> Unit
        }
    }

    private fun vibrateFeedback(success: Boolean) {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(VIBRATOR_SERVICE) as? Vibrator
            }
            val duration = if (success) 60L else 180L
            vibrator?.vibrate(VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE))
        } catch (_: Exception) {
        }
    }

    private fun defaultLinksMap(): LinkedHashMap<String, String> {
        return linkedMapOf(
            "01" to "https://www.youtube.com/watch?v=SNVxS7DPADI",
            "02" to "https://www.youtube.com/watch?v=sH0jdWpPv7o",
            "03" to "https://www.youtube.com/watch?v=Tel9LEfAzwI",
            "04" to "https://www.youtube.com/watch?v=lzTAdIAneKA",
            "05" to "https://www.youtube.com/watch?v=-g8BzILb4pM",
            "06" to "https://www.youtube.com/watch?v=dK7a9rDgU3g",
            "07" to "https://www.youtube.com/watch?v=HaKvX3tZDHo",
            "08" to "https://www.youtube.com/watch?v=VvRoUfd2F_o",
            "09" to "https://www.youtube.com/watch?v=yhcmT6gd4kQ"
        )
    }

    private fun setupTrackSpinner(links: Map<String, String>) {
        val currentKey = currentSelectedKey()
        val sortedKeys = links.keys.sorted()
        val list = mutableListOf<TrackOption>()
        for (key in sortedKeys) {
            val label = knownAlbumLabels[key] ?: "$key — 自訂曲目"
            list.add(TrackOption(key = key, label = label, youtubeUrl = links[key]))
        }
        list.add(TrackOption(key = null, label = "自訂編號（手動輸入 Key）", youtubeUrl = null))
        trackOptions = list

        val adapter = ArrayAdapter(
            this,
            R.layout.spinner_item,
            list.map { it.label }
        ).apply {
            setDropDownViewResource(R.layout.spinner_dropdown_item)
        }
        spinnerAlbum.adapter = adapter

        if (!currentKey.isNullOrBlank()) {
            val idx = list.indexOfFirst { it.key == currentKey }
            if (idx >= 0) spinnerAlbum.setSelection(idx)
        }
        updateWritePreview()
    }

    private fun currentSelectedKey(): String? {
        val selected = trackOptions.getOrNull(spinnerAlbum.selectedItemPosition) ?: return null
        return if (selected.key != null) {
            selected.key
        } else {
            etCustomKey.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }
        }
    }

    private fun updateWritePreview() {
        val key = currentSelectedKey()
        if (key.isNullOrBlank()) {
            tvWriteUrlPreview.text = "${NfcTagManager.PAGES_BASE_URL}#<key>"
            tvTargetYoutube.text = "目標音樂連結：請先輸入編號 Key"
            tvSizeEstimate.text = ""
            return
        }

        val url = NfcTagManager.buildNfcUrl(key)
        val aar = if (cbIncludeAar.isChecked) packageName else null
        val bytes = NfcTagManager.estimatePayloadBytes(url, aar)
        val selected = trackOptions.getOrNull(spinnerAlbum.selectedItemPosition)
        val target = selected?.youtubeUrl
        val targetLabel = if (!target.isNullOrBlank()) {
            val platform = NfcTagManager.detectPlatformName(target)
            "目標連結（$platform）：$target"
        } else {
            "目標連結：感應時將動態讀取 GitHub links.json（支援 YouTube / Spotify）"
        }

        tvWriteUrlPreview.text = url
        tvTargetYoutube.text = targetLabel
        tvSizeEstimate.text = "預估寫入大小：$bytes bytes（NTAG213 上限 137 bytes／NTAG215 上限 492 bytes）"
    }

    private fun fetchLinksFromGitHub(showToast: Boolean) {
        btnRefreshLinks.isEnabled = false
        executor.execute {
            try {
                val url = "${NfcTagManager.REPO_RAW_BASE_URL}?t=${System.currentTimeMillis()}"
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 8_000
                    readTimeout = 8_000
                    useCaches = false
                    setRequestProperty("Cache-Control", "no-cache")
                }
                val text = try {
                    if (conn.responseCode !in 200..299) {
                        throw IllegalStateException("HTTP ${conn.responseCode}")
                    }
                    conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                } finally {
                    conn.disconnect()
                }
                val json = JSONObject(text)
                val map = linkedMapOf<String, String>()
                val keys = json.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    map[k] = json.optString(k).trim()
                }
                if (map.isNotEmpty()) {
                    runOnUiThread {
                        setupTrackSpinner(map)
                        btnRefreshLinks.isEnabled = true
                        if (showToast) {
                            Toast.makeText(
                                this,
                                "已同步最新 links.json（共 ${map.size} 首）",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                    return@execute
                }
            } catch (e: Exception) {
                if (showToast) {
                    runOnUiThread {
                        Toast.makeText(
                            this,
                            "同步 links.json 失敗：${e.message}",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
            runOnUiThread { btnRefreshLinks.isEnabled = true }
        }
    }

    private fun checkForUpdates(silent: Boolean) {
        if (isDownloadingUpdate) return
        btnCheckUpdate.isEnabled = false
        if (!silent) {
            tvUpdateStatus.text = "正在檢查 GitHub Releases 最新版本..."
        }

        executor.execute {
            try {
                val info = AppUpdater.checkLatestRelease(BuildConfig.VERSION_NAME)
                latestRelease = info
                runOnUiThread {
                    btnCheckUpdate.isEnabled = true
                    if (info.hasUpdate && !info.apkDownloadUrl.isNullOrBlank()) {
                        val sizeKb = if (info.apkSizeBytes > 0) "${info.apkSizeBytes / 1024} KB" else "未知大小"
                        tvUpdateStatus.text =
                            "🆕 發現新版本 ${info.tagName}（目前為 v${BuildConfig.VERSION_NAME}，APK 約 $sizeKb），點擊「下載並安裝」即可更新。"
                        setInstallButtonEnabled(true)
                    } else if (info.hasUpdate) {
                        tvUpdateStatus.text =
                            "🆕 發現新版本 ${info.tagName}，但尚未找到 APK 附件，請開啟 GitHub Releases 頁面查看。"
                        setInstallButtonEnabled(false)
                    } else {
                        tvUpdateStatus.text =
                            "✅ 目前已是最新版本（v${BuildConfig.VERSION_NAME}，GitHub 最新：${info.tagName}）。"
                        setInstallButtonEnabled(false)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    btnCheckUpdate.isEnabled = true
                    if (!silent) {
                        tvUpdateStatus.text = "檢查更新失敗：${e.message ?: "請檢查網路連線"}"
                    }
                }
            }
        }
    }

    private fun startDownloadAndInstall() {
        val release = latestRelease
        val apkUrl = release?.apkDownloadUrl
        if (apkUrl.isNullOrBlank() || isDownloadingUpdate) return

        if (!packageManager.canRequestPackageInstalls()) {
            tvUpdateStatus.text = "請先允許「YESUNG NFC」安裝未知應用程式，設定完成後再點一次「下載並安裝」。"
            Toast.makeText(this, "請允許安裝未知應用程式權限", Toast.LENGTH_LONG).show()
            try {
                val intent = Intent(
                    Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                    Uri.parse("package:$packageName")
                )
                startActivity(intent)
            } catch (_: Exception) {
            }
            return
        }

        isDownloadingUpdate = true
        btnCheckUpdate.isEnabled = false
        setInstallButtonEnabled(false)
        progressUpdate.visibility = View.VISIBLE
        progressUpdate.isIndeterminate = true
        tvUpdateStatus.text = "正在下載 ${release.tagName} APK..."

        executor.execute {
            try {
                val apkFile = AppUpdater.downloadApk(this, apkUrl) { downloaded, total ->
                    runOnUiThread {
                        if (total > 0) {
                            progressUpdate.isIndeterminate = false
                            val pct = ((downloaded * 100) / total).toInt().coerceIn(0, 100)
                            progressUpdate.progress = pct
                            tvUpdateStatus.text =
                                "下載中 ${release.tagName}：$pct%（${downloaded / 1024} / ${total / 1024} KB）"
                        } else {
                            tvUpdateStatus.text = "下載中 ${release.tagName}：${downloaded / 1024} KB..."
                        }
                    }
                }
                runOnUiThread {
                    isDownloadingUpdate = false
                    btnCheckUpdate.isEnabled = true
                    setInstallButtonEnabled(true)
                    progressUpdate.visibility = View.GONE
                    tvUpdateStatus.text = "✅ 下載完成，正在開啟系統安裝畫面..."
                    try {
                        AppUpdater.installApk(this, apkFile)
                    } catch (e: Exception) {
                        tvUpdateStatus.text = "啟動安裝器失敗：${e.message}"
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    isDownloadingUpdate = false
                    btnCheckUpdate.isEnabled = true
                    setInstallButtonEnabled(true)
                    progressUpdate.visibility = View.GONE
                    tvUpdateStatus.text = "下載更新失敗：${e.message ?: "請稍後再試"}"
                }
            }
        }
    }

    private fun setInstallButtonEnabled(enabled: Boolean) {
        btnInstallUpdate.isEnabled = enabled
        btnInstallUpdate.alpha = if (enabled) 1.0f else 0.45f
    }

    private fun openExternalUrl(url: String) {
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (_: Exception) {
            Toast.makeText(this, "無法開啟連結：$url", Toast.LENGTH_SHORT).show()
        }
    }
}
