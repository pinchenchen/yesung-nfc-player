package com.pinchenchen.yesungnfc

import android.nfc.NdefMessage
import android.nfc.NdefRecord
import android.nfc.Tag
import android.nfc.tech.Ndef
import android.nfc.tech.NdefFormatable

object NfcTagManager {

    const val PAGES_BASE_URL = "https://pinchenchen.github.io/yesung-nfc-player/"
    const val RAW_LINKS_URL = "https://raw.githubusercontent.com/pinchenchen/yesung-nfc-player/main/links.json"
    const val MIME_TYPE = "application/vnd.yesungnfc"

    data class WriteResult(val success: Boolean, val message: String)

    data class TagInfo(
        val idHex: String,
        val isWritable: Boolean?,
        val usedBytes: Int?,
        val maxBytes: Int?,
        val recordsSummary: List<String>
    )

    fun buildNfcUrl(key: String): String = "$PAGES_BASE_URL#${key.trim()}"

    fun buildMessage(key: String, mimeOnly: Boolean): NdefMessage {
        val cleanKey = key.trim()
        val record = if (mimeOnly) {
            NdefRecord.createMime(MIME_TYPE, cleanKey.toByteArray(Charsets.UTF_8))
        } else {
            NdefRecord.createUri(buildNfcUrl(cleanKey))
        }
        return NdefMessage(arrayOf(record))
    }

    fun writeTag(tag: Tag, key: String, mimeOnly: Boolean): WriteResult {
        val message = buildMessage(key, mimeOnly)
        val size = message.toByteArray().size
        val summary = if (mimeOnly) "MIME ($MIME_TYPE → #$key)" else buildNfcUrl(key)

        val ndef = Ndef.get(tag)
        if (ndef != null) {
            return try {
                ndef.connect()
                when {
                    !ndef.isWritable -> WriteResult(false, "寫入失敗：標籤已鎖定（唯讀）。")
                    ndef.maxSize in 1 until size -> WriteResult(false, "寫入失敗：容量不足（需 $size / 上限 ${ndef.maxSize} bytes）。")
                    else -> {
                        ndef.writeNdefMessage(message)
                        WriteResult(true, "寫入成功（$size / ${ndef.maxSize} bytes）\n$summary")
                    }
                }
            } catch (e: Exception) {
                WriteResult(false, "寫入失敗：${e.message ?: "標籤移開過快"}")
            } finally {
                try { ndef.close() } catch (_: Exception) {}
            }
        }

        val formatable = NdefFormatable.get(tag)
        if (formatable != null) {
            return try {
                formatable.connect()
                formatable.format(message)
                WriteResult(true, "格式化並寫入成功（$size bytes）\n$summary")
            } catch (e: Exception) {
                WriteResult(false, "格式化寫入失敗：${e.message ?: "標籤移開過快"}")
            } finally {
                try { formatable.close() } catch (_: Exception) {}
            }
        }

        return WriteResult(false, "寫入失敗：此標籤不支援 NDEF 格式。")
    }

    fun readTag(tag: Tag): TagInfo {
        val idHex = tag.id?.joinToString(":") { "%02X".format(it) } ?: "未知"
        val ndef = Ndef.get(tag) ?: return TagInfo(idHex, null, null, null, listOf("（空白或未格式化）"))

        return try {
            ndef.connect()
            val msg = ndef.ndefMessage ?: ndef.cachedNdefMessage
            val records = msg?.records?.mapIndexed { i, r -> describeRecord(i + 1, r) }
                ?: listOf("（無 NDEF 紀錄）")
            TagInfo(idHex, ndef.isWritable, msg?.toByteArray()?.size ?: 0, ndef.maxSize, records)
        } catch (e: Exception) {
            TagInfo(idHex, null, null, ndef.maxSize.takeIf { it > 0 }, listOf("讀取失敗：${e.message ?: "請重試"}"))
        } finally {
            try { ndef.close() } catch (_: Exception) {}
        }
    }

    private fun describeRecord(index: Int, record: NdefRecord): String {
        record.toUri()?.let { return "#$index [URI] $it" }
        val type = String(record.type, Charsets.UTF_8)
        return when {
            record.tnf == NdefRecord.TNF_MIME_MEDIA ->
                "#$index [MIME] $type → ${String(record.payload, Charsets.UTF_8)}"
            record.tnf == NdefRecord.TNF_EXTERNAL_TYPE && type == "android.com:pkg" ->
                "#$index [AAR] ${String(record.payload, Charsets.UTF_8)}"
            else -> "#$index [TNF=${record.tnf}, ${record.payload.size} bytes]"
        }
    }
}
