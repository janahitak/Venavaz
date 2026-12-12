package com.venavaz.player.subtitle

import java.io.File
import java.nio.charset.Charset
import java.nio.charset.StandardCharsets

data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val isRtl: Boolean
)

/**
 * Persian SRT Subtitle Engine.
 *
 * - Loads external .srt via a file picker (caller passes bytes).
 * - Auto-detects a same-name .srt next to a video file.
 * - Auto-detects encoding: UTF-8, UTF-8 with BOM, and legacy Windows-1256
 *   (CP1256) Arabic/Persian, converting everything to clean UTF-8.
 * - Adds proper RTL isolation so Persian subtitles never show garbled.
 */
object SrtSubtitleEngine {

    private val SRT_TIME_LINE =
        Regex("""(\d{1,2}:\d{2}:\d{2}[,.]\d{1,3})\s*-->\s*(\d{1,2}:\d{2}:\d{2}[,.]\d{1,3})""")
    private val HTML_TAGS = Regex("""<[^>]+>""")

    enum class Encoding { UTF8, UTF8_BOM, CP1256 }

    // ---------- Encoding detection ----------

    fun detectEncoding(bytes: ByteArray): Encoding = when {
        bytes.size >= 3 &&
            bytes[0] == 0xEF.toByte() &&
            bytes[1] == 0xBB.toByte() &&
            bytes[2] == 0xBF.toByte() -> Encoding.UTF8_BOM

        isValidUtf8(bytes) -> Encoding.UTF8

        else -> Encoding.CP1256
    }

    /** Decode to clean text; returns the text plus which encoding was used. */
    fun decode(bytes: ByteArray): Pair<String, Encoding> {
        val encoding = detectEncoding(bytes)
        val text = when (encoding) {
            Encoding.UTF8 -> String(bytes, StandardCharsets.UTF_8)
            Encoding.UTF8_BOM -> String(bytes, 3, bytes.size - 3, StandardCharsets.UTF_8)
            Encoding.CP1256 -> String(bytes, Charset.forName("windows-1256"))
        }
        return text to encoding
    }

    private fun isValidUtf8(bytes: ByteArray): Boolean = try {
        StandardCharsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes))
        true
    } catch (e: Exception) {
        false
    }

    // ---------- Parsing ----------

    fun parse(srtText: String): List<SubtitleCue> {
        val cues = mutableListOf<SubtitleCue>()
        val normalized = srtText.replace("\r\n", "\n").replace("\r", "\n")
        val blocks = normalized.split(Regex("""\n\s*\n"""))
        for (block in blocks) {
            val match = SRT_TIME_LINE.find(block) ?: continue
            val start = parseTimestamp(match.groupValues[1])
            val end = parseTimestamp(match.groupValues[2])

            val lines = block.split("\n")
            val timingIndex = lines.indexOfFirst { SRT_TIME_LINE.containsMatchIn(it) }
            val textLines = lines
                .drop(timingIndex + 1)
                .map { cleanLine(it) }
                .filter { it.isNotEmpty() }

            if (textLines.isNotEmpty()) {
                val text = textLines.joinToString("\n")
                cues += SubtitleCue(start, end, text, isProbablyPersian(text))
            }
        }
        cues.sortBy { it.startMs }
        return cues
    }

    /** Fast O(log n) lookup for the active cue at [positionMs]. */
    fun findCueAt(cues: List<SubtitleCue>, positionMs: Long): SubtitleCue? {
        if (cues.isEmpty()) return null
        var low = 0
        var high = cues.lastIndex
        var candidate = -1
        while (low <= high) {
            val mid = (low + high) ushr 1
            if (cues[mid].startMs <= positionMs) {
                candidate = mid
                low = mid + 1
            } else {
                high = mid - 1
            }
        }
        if (candidate >= 0 && positionMs <= cues[candidate].endMs) {
            return cues[candidate]
        }
        return null
    }

    private fun cleanLine(line: String): String =
        HTML_TAGS.replace(line, "").trim()

    /**
     * Parses SRT timestamps of form HH:MM:SS,mmm or MM:SS,mmm accurately.
     * Fixes the off-by-one bug where minutes were previously counted as seconds.
     */
    private fun parseTimestamp(ts: String): Long {
        val parts = ts.trim().replace(',', '.').split(":")
        val secAndMs = parts.last().split('.')
        val seconds = secAndMs[0].toLongOrNull() ?: 0L
        val millis = if (secAndMs.size > 1) {
            secAndMs[1].padEnd(3, '0').take(3).toLongOrNull() ?: 0L
        } else {
            0L
        }
        val minutes = parts.getOrNull(parts.size - 2)?.toLongOrNull() ?: 0L
        val hours = parts.getOrNull(parts.size - 3)?.toLongOrNull() ?: 0L
        return ((hours * 3600L + minutes * 60L + seconds) * 1000L) + millis
    }

    private fun isProbablyPersian(s: String): Boolean =
        s.any { it.code in 0x0600..0x06FF }

    // ---------- RTL rendering ----------

    /** Wrap in an RTL isolate so punctuation/numbers keep correct order. */
    fun toRtlIsolate(text: String): String = "\u2067" + text + "\u2069"

    fun formatCueForDisplay(cue: SubtitleCue): String =
        if (cue.isRtl) toRtlIsolate(cue.text) else cue.text

    // ---------- Sidecar detection ----------

    /** Auto-detect same-name .srt next to a video file. */
    fun findSidecarSubtitle(videoFile: File): File? {
        if (!videoFile.exists()) return null
        val base = videoFile.absolutePath.substringBeforeLast('.')
        for (ext in listOf(".srt", ".SRT")) {
            val candidate = File(base + ext)
            if (candidate.exists()) return candidate
        }
        return null
    }

    /** Convenience: decode + parse in one call. */
    fun loadAndParse(bytes: ByteArray): List<SubtitleCue> {
        val (text, _) = decode(bytes)
        return parse(text)
    }
}
