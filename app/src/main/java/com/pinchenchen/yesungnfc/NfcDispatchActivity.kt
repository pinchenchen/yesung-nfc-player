package com.pinchenchen.yesungnfc

import android.app.Activity
import android.content.ActivityNotFoundException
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
        if (uri == null || !isSupportedUri(uri)) {
            finishSafely()
            return
        }

        val key = uri.fragment?.trim()?.takeIf { it.isNotEmpty() }
            ?: uri.getQueryParameter("id")?.trim()?.takeIf { it.isNotEmpty() }
        if (key == null) {
            finishSafely()
            return
        }

        val fetchBaseUrl = resolveLinksJsonUrl(uri)
        val separator = if (fetchBaseUrl.contains("?")) "&" else "?"
        val fetchUrl = "$fetchBaseUrl${separator}t=${System.currentTimeMillis()}"

        executor.execute {
            try {
                val jsonText = fetchText(fetchUrl)
                val targetUrl = JSONObject(jsonText).optString(key).trim()
                if (targetUrl.isNotEmpty()) {
                    runOnUiThread {
                        try {
                            launchMediaUrl(targetUrl)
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

    private fun launchMediaUrl(targetUrl: String) {
        val spotifyMatch = parseSpotifyResource(targetUrl)
        if (spotifyMatch != null) {
            val (type, id) = spotifyMatch
            // Try Spotify native :play URI first to trigger immediate playback inside Spotify app
            val spotifyPlayIntent = Intent(
                Intent.ACTION_VIEW,
                Uri.parse("spotify:$type:$id:play")
            ).apply {
                setPackage("com.spotify.music")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                startActivity(spotifyPlayIntent)
                return
            } catch (_: ActivityNotFoundException) {
                // Fall back to standard web/deep link if Spotify app is not installed
                val webFallback = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("https://open.spotify.com/$type/$id")
                ).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(webFallback)
                return
            }
        }

        if (targetUrl.startsWith("https://") || targetUrl.startsWith("http://")) {
            val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startActivity(viewIntent)
        }
    }

    private fun parseSpotifyResource(url: String): Pair<String, String>? {
        val uriRegex = Regex(
            "^spotify:(track|album|playlist|episode|show):([A-Za-z0-9]+)",
            RegexOption.IGNORE_CASE
        )
        uriRegex.find(url)?.let { m ->
            return m.groupValues[1].lowercase() to m.groupValues[2]
        }

        val webRegex = Regex(
            "^https?://open\\.spotify\\.com/(?:intl-[a-z-]+/)?(track|album|playlist|episode|show)/([A-Za-z0-9]+)",
            RegexOption.IGNORE_CASE
        )
        webRegex.find(url)?.let { m ->
            return m.groupValues[1].lowercase() to m.groupValues[2]
        }

        return null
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

    private fun isSupportedUri(uri: Uri): Boolean {
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        val host = uri.host?.lowercase() ?: return false
        val path = uri.path ?: ""

        if (host == "pinchenchen.github.io" && path.startsWith("/yesung-nfc-player")) {
            return true
        }
        if (host == "raw.githubusercontent.com" &&
            path.startsWith("/pinchenchen/yesung-nfc-player/") &&
            path.endsWith("/links.json")
        ) {
            return true
        }
        return false
    }

    private fun resolveLinksJsonUrl(uri: Uri): String {
        return if (uri.host.equals("raw.githubusercontent.com", ignoreCase = true)) {
            uri.buildUpon().fragment(null).build().toString()
        } else {
            NfcTagManager.REPO_RAW_BASE_URL
        }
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
