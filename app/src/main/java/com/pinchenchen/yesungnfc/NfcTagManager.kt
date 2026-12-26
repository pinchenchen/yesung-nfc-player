package com.pinchenchen.yesungnfc

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable

object NfcTagManager {

    const val PAGES_BASE_URL =
        "https://pinchenchen.github.io/yesung-nfc-player/"

    const val REPO_RAW_BASE_URL =
        "https://raw.githubusercontent.com/pinchenchen/yesung-nfc-player/main/links.json"

    data class WriteResult(
        val success: Boolean,
        val message: String
    )

    data class TagInfo(
        val idHex: String,
        val techSummary: String,
        val isWritable: Boolean?,
        val usedBytes: Int?,
        val maxBytes: Int?,
        val recordsSummary: List<String>
    )

    fun buildNfcUrl(key: String): String = "$PAGES_BASE_URL#${key.trim()}"

    fun detectPlatformName(url: String): String {
        val lower = url.lowercase()
        return when {
            lower.contains("spotify.com") || lower.startsWith("spotify:") -> "Spotify"
            lower.contains("music.youtube.com") -> "YouTube Music"
            lower.contains("youtube.com") || lower.contains("youtu.be") -> "YouTube"
            else -> "音樂連結"
        }
    }

    fun buildNdefMessage(url: String, aarPackage: String?): NdefMessage {
        val records = mutableListOf<NdefRecord>()
        records.add(NdefRecord.createUri(url))
        if (!aarPackage.isNullOrBlank()) {
            records.add(NdefRecord.createApplicationRecord(aarPackage))
        }
        return NdefMessage(records.toTypedArray())
    }

    fun estimatePayloadBytes(url: String, aarPackage: String?): Int {
        return buildNdefMessage(url, aarPackage).toByteArray().size
    }

    fun writeTag(tag: Tag, url: String, aarPackage: String?): WriteResult {
        val message = buildNdefMessage(url, aarPackage)
        val payloadSize = message.toByteArray().size

        val ndef = Ndef.get(tag)
        if (ndef != null) {
            return try {
                ndef.connect()
                if (!ndef.isWritable) {
                    WriteResult(false, "寫入失敗：此 NFC 標籤已鎖定（唯讀）。")
                } else if (ndef.maxSize in 1 until payloadSize) {
                    WriteResult(
                        false,
                        "寫入失敗：標籤容量不足（需要 $payloadSize bytes，此標籤僅有 ${ndef.maxSize} bytes）。"
                    )
                } else {
                    ndef.writeNdefMessage(message)
                    val modeNote = if (aarPackage != null) {
                        "（含 AAR，僅限本 App）"
                    } else {
                        "（通用模式：有 App 自動播、無 App 開網頁點擊播）"
                    }
                    WriteResult(
                        true,
                        "寫入成功$modeNote！\n寫入大小：$payloadSize / ${ndef.maxSize} bytes\n網址：$url"
                    )
                }
            } catch (e: Exception) {
                WriteResult(false, "寫入失敗：${e.message ?: "標籤移開過快或通訊中斷"}")
            } finally {
                try {
                    ndef.close()
                } catch (_: Exception) {
                }
            }
        }

        val formatable = NdefFormatable.get(tag)
        if (formatable != null) {
            return try {
                formatable.connect()
                formatable.format(message)
                val modeNote = if (aarPackage != null) {
                    "（含 AAR，僅限本 App）"
                } else {
                    "（通用模式：有 App 自動播、無 App 開網頁點擊播）"
                }
                WriteResult(
                    true,
                    "格式化並寫入成功$modeNote！\n寫入大小：$payloadSize bytes\n網址：$url"
                )
            } catch (e: Exception) {
                WriteResult(false, "格式化寫入失敗：${e.message ?: "標籤移開過快或格式不支援"}")
            } finally {
                try {
                    formatable.close()
                } catch (_: Exception) {
                }
            }
        }

        return WriteResult(false, "寫入失敗：此 NFC 標籤不支援 NDEF 格式。")
    }

    fun readTag(tag: Tag): TagInfo {
        val idHex = tag.id?.joinToString(":") { "%02X".format(it) } ?: "未知"
        val techSummary = tag.techList
            .map { it.substringAfterLast('.') }
            .joinToString(", ")

        val ndef = Ndef.get(tag)
        if (ndef == null) {
            return TagInfo(
                idHex = idHex,
                techSummary = techSummary,
                isWritable = null,
                usedBytes = null,
                maxBytes = null,
                recordsSummary = listOf("（空白或尚未格式化為 NDEF）")
            )
        }

        return try {
            ndef.connect()
            val msg = ndef.ndefMessage ?: ndef.cachedNdefMessage
            val usedBytes = msg?.toByteArray()?.size ?: 0
            val records = msg?.records?.mapIndexed { idx, record ->
                describeRecord(idx + 1, record)
            } ?: listOf("（目前無 NDEF 紀錄）")

            TagInfo(
                idHex = idHex,
                techSummary = techSummary,
                isWritable = ndef.isWritable,
                usedBytes = usedBytes,
                maxBytes = ndef.maxSize,
                recordsSummary = records
            )
        } catch (e: Exception) {
            val cached = ndef.cachedNdefMessage
            val records = cached?.records?.mapIndexed { idx, record ->
                describeRecord(idx + 1, record)
            } ?: listOf("讀取失敗：${e.message ?: "請重新靠近感應"}")

            TagInfo(
                idHex = idHex,
                techSummary = techSummary,
                isWritable = null,
                usedBytes = cached?.toByteArray()?.size,
                maxBytes = ndef.maxSize.takeIf { it > 0 },
                recordsSummary = records
            )
        } finally {
            try {
                ndef.close()
            } catch (_: Exception) {
            }
        }
    }

    private fun describeRecord(index: Int, record: NdefRecord): String {
        val uri = record.toUri()
        if (uri != null) {
            return "#$index [URI] $uri"
        }
        val typeStr = String(record.type, Charsets.UTF_8)
        if (record.tnf == NdefRecord.TNF_EXTERNAL_TYPE && typeStr == "android.com:pkg") {
            val pkg = String(record.payload, Charsets.UTF_8)
            return "#$index [AAR] $pkg"
        }
        if (record.tnf == NdefRecord.TNF_WELL_KNOWN && record.type.contentEquals(NdefRecord.RTD_TEXT)) {
            val payload = record.payload
            if (payload.isNotEmpty()) {
                val langLen = payload[0].toInt() and 0x3F
                val encoding = if ((payload[0].toInt() and 0x80) == 0) Charsets.UTF_8 else Charsets.UTF_16
                val text = String(payload, 1 + langLen, (payload.size - 1 - langLen).coerceAtLeast(0), encoding)
                return "#$index [TEXT] $text"
            }
        }
        return "#$index [TNF=${record.tnf}, type=$typeStr, ${record.payload.size} bytes]"
    }
}
