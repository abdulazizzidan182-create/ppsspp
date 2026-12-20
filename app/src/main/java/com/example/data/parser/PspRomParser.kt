package com.example.data.parser

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.GameFormat
import com.example.data.model.ParsedRomInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.Locale

object PspRomParser {

    private val DISC_ID_REGEX = Regex("""(ULUS|ULES|ULAS|ULJM|ULJS|UCUS|UCES|UCAS|UCJS|NPJH|NPUH|NPEH|NPUG|NPEG|NPUZ|NPEZ)[-_ ]?(\d{5})""")

    suspend fun parseUri(context: Context, uri: Uri): ParsedRomInfo = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        var displayName = "PSP Game.iso"
        var fileSize = 0L

        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                    displayName = cursor.getString(nameIdx)
                }
                if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                    fileSize = cursor.getLong(sizeIdx)
                }
            }
        }

        val ext = displayName.substringAfterLast('.', "iso").lowercase(Locale.ROOT)
        val format = GameFormat.fromExtension(ext)
        val fallbackTitle = displayName
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace(Regex("""\s+"""), " ")
            .trim()
            .ifEmpty { "Imported PSP Disc" }

        var discId = DISC_ID_REGEX.find(displayName.uppercase(Locale.ROOT))?.let {
            "${it.groupValues[1]}-${it.groupValues[2]}"
        } ?: "HOME-${Math.abs(displayName.hashCode() % 90000 + 10000)}"
        var title = fallbackTitle
        var region = inferRegion(discId)
        var category = "UG"
        var verified = false

        runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                val header = readUpTo(stream, 65536)
                when (format) {
                    GameFormat.ISO -> {
                        if (header.size > 0x8006) {
                            val magic = String(header, 0x8001, 5, Charsets.US_ASCII)
                            if (magic == "CD001") {
                                verified = true
                                val pvdSlice = String(header, 0x8000, minOf(2048, header.size - 0x8000), Charsets.US_ASCII)
                                val volId = String(header, 0x8028, 32, Charsets.US_ASCII).trim()
                                if (volId.isNotBlank() && volId != "PSP GAME" && fallbackTitle.length < 4) {
                                    title = volId
                                }
                                DISC_ID_REGEX.find(pvdSlice.uppercase(Locale.ROOT))?.let {
                                    discId = "${it.groupValues[1]}-${it.groupValues[2]}"
                                    region = inferRegion(discId)
                                }
                            }
                        }
                    }
                    GameFormat.CSO -> {
                        if (header.size >= 24) {
                            val magic = String(header, 0, 4, Charsets.US_ASCII)
                            if (magic == "CISO") {
                                verified = true
                                category = "CSO"
                            }
                        }
                    }
                    GameFormat.PBP -> {
                        if (header.size >= 40 && header[0] == 0x00.toByte() &&
                            header[1] == 'P'.code.toByte() &&
                            header[2] == 'B'.code.toByte() &&
                            header[3] == 'P'.code.toByte()
                        ) {
                            verified = true
                            val sfoOffset = ByteBuffer.wrap(header, 8, 4).order(ByteOrder.LITTLE_ENDIAN).int
                            if (sfoOffset in 40 until header.size - 20) {
                                val sfoMap = parseParamSfo(header, sfoOffset)
                                sfoMap["TITLE"]?.takeIf { it.isNotBlank() }?.let { title = it }
                                sfoMap["DISC_ID"]?.takeIf { it.isNotBlank() }?.let {
                                    discId = it
                                    region = inferRegion(it)
                                }
                                sfoMap["CATEGORY"]?.takeIf { it.isNotBlank() }?.let { category = it }
                            }
                        }
                    }
                    GameFormat.ELF -> {
                        if (header.size >= 4 && header[0] == 0x7F.toByte() &&
                            header[1] == 'E'.code.toByte() &&
                            header[2] == 'L'.code.toByte() &&
                            header[3] == 'F'.code.toByte()
                        ) {
                            verified = true
                            category = "HBR"
                            region = "FREE"
                        }
                    }
                    GameFormat.CHD -> {
                        if (header.size >= 8) {
                            val magic = String(header, 0, 8, Charsets.US_ASCII)
                            if (magic.startsWith("MComprHD")) {
                                verified = true
                            }
                        }
                    }
                    GameFormat.HOMEBREW -> {
                        verified = true
                        category = "HBR"
                        region = "FREE"
                    }
                }
            }
        }

        ParsedRomInfo(
            title = title,
            discId = discId,
            format = format,
            fileSizeBytes = fileSize,
            region = region,
            category = category,
            headerVerified = verified
        )
    }

    private fun parseParamSfo(bytes: ByteArray, offset: Int): Map<String, String> {
        val result = mutableMapOf<String, String>()
        if (offset + 20 > bytes.size) return result
        val buf = ByteBuffer.wrap(bytes, offset, bytes.size - offset).order(ByteOrder.LITTLE_ENDIAN)
        val magic = buf.int
        if (magic != 0x46535000) return result // "\0PSF"
        buf.int // version
        val keyTableStart = buf.int
        val dataTableStart = buf.int
        val entryCount = buf.int.coerceIn(0, 64)

        for (i in 0 until entryCount) {
            val entryPos = offset + 20 + i * 16
            if (entryPos + 16 > bytes.size) break
            val eBuf = ByteBuffer.wrap(bytes, entryPos, 16).order(ByteOrder.LITTLE_ENDIAN)
            val keyOff = eBuf.short.toInt() and 0xFFFF
            val fmt = eBuf.short.toInt() and 0xFFFF
            val len = eBuf.int
            eBuf.int // maxLen
            val dataOff = eBuf.int

            val keyAbs = offset + keyTableStart + keyOff
            val dataAbs = offset + dataTableStart + dataOff
            if (keyAbs >= bytes.size || dataAbs >= bytes.size || len <= 0) continue

            val keyEnd = (keyAbs until bytes.size).firstOrNull { bytes[it] == 0.toByte() } ?: continue
            val key = String(bytes, keyAbs, keyEnd - keyAbs, Charsets.US_ASCII)
            if (fmt == 0x0204 || fmt == 0x0004) {
                val safeLen = minOf(len, bytes.size - dataAbs)
                val value = String(bytes, dataAbs, safeLen, Charsets.UTF_8).trimEnd('\u0000').trim()
                if (value.isNotEmpty()) result[key] = value
            }
        }
        return result
    }

    private fun readUpTo(stream: InputStream, maxBytes: Int): ByteArray {
        val buffer = ByteArray(maxBytes)
        var total = 0
        while (total < maxBytes) {
            val read = stream.read(buffer, total, maxBytes - total)
            if (read <= 0) break
            total += read
        }
        return if (total == maxBytes) buffer else buffer.copyOf(total)
    }

    private fun inferRegion(discId: String): String {
        val upper = discId.uppercase(Locale.ROOT)
        return when {
            upper.startsWith("ULUS") || upper.startsWith("UCUS") || upper.startsWith("NPUH") || upper.startsWith("NPUG") || upper.startsWith("NPUZ") -> "USA"
            upper.startsWith("ULES") || upper.startsWith("UCES") || upper.startsWith("NPEH") || upper.startsWith("NPEG") || upper.startsWith("NPEZ") -> "EUR"
            upper.startsWith("ULJM") || upper.startsWith("ULJS") || upper.startsWith("UCJS") || upper.startsWith("NPJH") -> "JPN"
            upper.startsWith("ULAS") || upper.startsWith("UCAS") -> "ASIA"
            else -> "FREE"
        }
    }

    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0L) return "Built-in"
        val kb = 1024.0
        val mb = kb * 1024.0
        val gb = mb * 1024.0
        return when {
            bytes >= gb -> String.format(Locale.US, "%.2f GB", bytes / gb)
            bytes >= mb -> String.format(Locale.US, "%.1f MB", bytes / mb)
            bytes >= kb -> String.format(Locale.US, "%.0f KB", bytes / kb)
            else -> "$bytes B"
        }
    }

    fun formatPlayTime(seconds: Long): String {
        if (seconds < 60L) return "${seconds}s"
        val mins = seconds / 60L
        val hrs = mins / 60L
        return if (hrs > 0L) "${hrs}h ${mins % 60L}m" else "${mins}m"
    }
}
