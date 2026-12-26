package com.pinchenchen.yesungnfc

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class NfcDispatchActivity : Activity() {

    private val executor = Executors.newSingleThreadExecutor()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    override fun onDestroy() {
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun handleIntent(intent: Intent?) {
        val key = extractKey(intent)
        if (key.isNullOrEmpty()) {
            finishSafely()
            return
        }

        val fetchUrl = "${NfcTagManager.RAW_LINKS_URL}?t=${System.currentTimeMillis()}"
        executor.execute {
            try {
                val targetUrl = JSONObject(fetchText(fetchUrl)).optString(key).trim()
                if (targetUrl.isNotEmpty()) {
                    runOnUiThread {
                        try {
                            launchMedia(targetUrl)
                        } catch (_: Exception) {
                        } finally {
                            finishSafely()
                        }
                    }
                    return@execute
                }
            } catch (_: Exception) {
            }
            runOnUiThread { finishSafely() }
        }
    }

    private fun extractKey(intent: Intent?): String? {
        if (intent == null) return null

        // 1. Check custom MIME payload (application/vnd.yesungnfc)
        val messages = readNdefMessages(intent)
        messages?.forEach { msg ->
            msg.records.forEach { rec ->
                if (rec.tnf == NdefRecord.TNF_MIME_MEDIA &&
                    String(rec.type, Charsets.UTF_8).equals(NfcTagManager.MIME_TYPE, ignoreCase = true)
                ) {
                    val key = String(rec.payload, Charsets.UTF_8).trim()
                    if (key.isNotEmpty()) return key
                }
            }
        }

        // 2. Check GitHub Pages URI (#key or ?id=key)
        val uri = intent.data ?: messages
            ?.asSequence()
            ?.flatMap { it.records.asSequence() }
            ?.mapNotNull { it.toUri() }
            ?.firstOrNull()
            ?: return null

        if (!uri.scheme.equals("https", ignoreCase = true) ||
            !uri.host.equals("pinchenchen.github.io", ignoreCase = true) ||
            uri.path?.startsWith("/yesung-nfc-player") != true
        ) {
            return null
        }

        return uri.fragment?.trim()?.takeIf { it.isNotEmpty() }
            ?: uri.getQueryParameter("id")?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun readNdefMessages(intent: Intent): Array<NdefMessage>? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, NdefMessage::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
                ?.filterIsInstance<NdefMessage>()
                ?.toTypedArray()
        }
    }

    private fun launchMedia(targetUrl: String) {
        val spotify = parseSpotify(targetUrl)
        if (spotify != null) {
            val (type, id) = spotify
            val playIntent = Intent(Intent.ACTION_VIEW, Uri.parse("spotify:$type:$id:play")).apply {
                setPackage("com.spotify.music")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                startActivity(playIntent)
                return
            } catch (_: ActivityNotFoundException) {
                startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse("https://open.spotify.com/$type/$id"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                return
            }
        }

        if (targetUrl.startsWith("https://") || targetUrl.startsWith("http://")) {
            startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    private fun parseSpotify(url: String): Pair<String, String>? {
        Regex("^spotify:(track|album|playlist|episode|show):([A-Za-z0-9]+)", RegexOption.IGNORE_CASE)
            .find(url)?.let { return it.groupValues[1].lowercase() to it.groupValues[2] }
        Regex("^https?://open\\.spotify\\.com/(?:intl-[a-z-]+/)?(track|album|playlist|episode|show)/([A-Za-z0-9]+)", RegexOption.IGNORE_CASE)
            .find(url)?.let { return it.groupValues[1].lowercase() to it.groupValues[2] }
        return null
    }

    private fun fetchText(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            useCaches = false
            setRequestProperty("Cache-Control", "no-cache")
        }
        try {
            if (conn.responseCode !in 200..299) throw IllegalStateException("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun finishSafely() {
        if (!isFinishing && !isDestroyed) finish()
    }
}
