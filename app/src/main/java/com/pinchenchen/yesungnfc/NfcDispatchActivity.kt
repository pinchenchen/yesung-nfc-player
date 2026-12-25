package com.pinchenchen.yesungnfc

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.nfc.NdefMessage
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
        val uri = extractUri(intent)
        if (uri == null || !isSupportedLinksUri(uri)) {
            finishSafely()
            return
        }

        val key = uri.fragment?.trim()
        if (key.isNullOrEmpty()) {
            finishSafely()
            return
        }

        val baseUrl = uri.buildUpon().fragment(null).build().toString()
        val separator = if (baseUrl.contains("?")) "&" else "?"
        val fetchUrl = "$baseUrl${separator}t=${System.currentTimeMillis()}"

        executor.execute {
            try {
                val jsonText = fetchText(fetchUrl)
                val targetUrl = JSONObject(jsonText).optString(key).trim()
                if (targetUrl.startsWith("https://") || targetUrl.startsWith("http://")) {
                    val playIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    runOnUiThread {
                        try {
                            startActivity(playIntent)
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

    private fun extractUri(intent: Intent?): Uri? {
        if (intent == null) return null
        intent.data?.let { return it }

        val messages: Array<NdefMessage>? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES, NdefMessage::class.java)
        } else {
            @Suppress("DEPRECATION")
            intent.getParcelableArrayExtra(NfcAdapter.EXTRA_NDEF_MESSAGES)
                ?.filterIsInstance<NdefMessage>()
                ?.toTypedArray()
        }

        return messages
            ?.asSequence()
            ?.flatMap { it.records.asSequence() }
            ?.mapNotNull { it.toUri() }
            ?.firstOrNull()
    }

    private fun isSupportedLinksUri(uri: Uri): Boolean {
        val path = uri.path ?: return false
        return uri.scheme.equals("https", ignoreCase = true) &&
            uri.host.equals("raw.githubusercontent.com", ignoreCase = true) &&
            path.startsWith("/pinchenchen/yesung-nfc-player/") &&
            path.endsWith("/links.json")
    }

    private fun fetchText(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            useCaches = false
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("Accept", "application/json")
        }
        try {
            if (conn.responseCode !in 200..299) {
                throw IllegalStateException("HTTP ${conn.responseCode}")
            }
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun finishSafely() {
        if (!isFinishing && !isDestroyed) {
            finish()
        }
    }
}
