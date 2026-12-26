package com.pinchenchen.yesungnfc

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.nfc.NdefMessage
import android.nfc.NfcAdapter
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class NfcDispatchActivity : Activity() {

    private companion object {
        const val PREFS_NAME = "yesung_nfc_cache"
        const val KEY_LINKS_JSON = "links_json"
        val ALLOWED_HTTPS_HOSTS = setOf(
            "youtube.com",
            "www.youtube.com",
            "m.youtube.com",
            "youtu.be",
            "music.youtube.com",
            "open.spotify.com"
        )
        val SPOTIFY_URI_REGEX = Regex(
            "^spotify:(track|album|playlist|episode|show):([A-Za-z0-9]+)(?::play)?$",
            RegexOption.IGNORE_CASE
        )
        val SPOTIFY_WEB_REGEX = Regex(
            "^https://open\\.spotify\\.com/(?:intl-[a-z-]+/)?(track|album|playlist|episode|show)/([A-Za-z0-9]+)(?:[/?#].*)?$",
            RegexOption.IGNORE_CASE
        )
    }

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
        val key = extractFragmentKey(intent)
        if (key.isNullOrEmpty()) {
            finishSafely()
            return
        }

        executor.execute {
            val jsonText = fetchLatestLinksWithFallback()
            if (jsonText == null) {
                notifyAndFinish("無法取得歌曲清單，請檢查網路連線")
                return@execute
            }

            val targetUrl = try {
                JSONObject(jsonText).optString(key).trim()
            } catch (_: Exception) {
                ""
            }

            if (targetUrl.isEmpty()) {
                notifyAndFinish("找不到編號 #$key 的歌曲連結")
                return@execute
            }

            if (!isAllowedMusicUrl(targetUrl)) {
                notifyAndFinish("已攔截非白名單連結（僅允許 YouTube / Spotify）")
                return@execute
            }

            runOnUiThread {
                try {
                    launchMedia(targetUrl)
                } catch (_: Exception) {
                    Toast.makeText(this, "無法開啟播放應用程式", Toast.LENGTH_SHORT).show()
                } finally {
                    finishSafely()
                }
            }
        }
    }

    private fun extractFragmentKey(intent: Intent?): String? {
        if (intent == null) return null

        val uri = intent.data ?: readNdefMessages(intent)
            ?.asSequence()
            ?.flatMap { it.records.asSequence() }
            ?.mapNotNull { it.toUri() }
            ?.firstOrNull()
            ?: return null

        val scheme = uri.scheme?.lowercase() ?: return null
        val host = uri.host?.lowercase() ?: return null
        val path = uri.path ?: ""

        if ((scheme != "https" && scheme != "http") ||
            host != "pinchenchen.github.io" ||
            !(path == "/yesung-nfc-player" || path.startsWith("/yesung-nfc-player/"))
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

    private fun fetchLatestLinksWithFallback(): String? {
        val ts = System.currentTimeMillis()
        val sources = listOf(
            "${NfcTagManager.RAW_LINKS_URL}?t=$ts",
            "${NfcTagManager.PAGES_LINKS_URL}?t=$ts"
        )

        for (src in sources) {
            try {
                val body = fetchText(src)
                // Validate JSON structure before caching
                JSONObject(body)
                getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .edit()
                    .putString(KEY_LINKS_JSON, body)
                    .apply()
                return body
            } catch (_: Exception) {
                // Try next source
            }
        }

        // Offline fallback to last known valid cache
        return getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_LINKS_JSON, null)
            ?.takeIf { it.isNotBlank() }
    }

    private fun isAllowedMusicUrl(url: String): Boolean {
        if (SPOTIFY_URI_REGEX.matches(url)) return true

        val parsed = try {
            Uri.parse(url)
        } catch (_: Exception) {
            return false
        }
        val scheme = parsed.scheme?.lowercase() ?: return false
        val host = parsed.host?.lowercase() ?: return false
        return scheme == "https" && host in ALLOWED_HTTPS_HOSTS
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

        startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    private fun parseSpotify(url: String): Pair<String, String>? {
        SPOTIFY_URI_REGEX.find(url)?.let { return it.groupValues[1].lowercase() to it.groupValues[2] }
        SPOTIFY_WEB_REGEX.find(url)?.let { return it.groupValues[1].lowercase() to it.groupValues[2] }
        return null
    }

    private fun fetchText(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 8_000
            readTimeout = 8_000
            useCaches = false
            setRequestProperty("Cache-Control", "no-cache")
            setRequestProperty("Pragma", "no-cache")
        }
        try {
            if (conn.responseCode !in 200..299) throw IllegalStateException("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }

    private fun notifyAndFinish(message: String) {
        runOnUiThread {
            Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
            finishSafely()
        }
    }

    private fun finishSafely() {
        if (!isFinishing && !isDestroyed) finish()
    }
}
