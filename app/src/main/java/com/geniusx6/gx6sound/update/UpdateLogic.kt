// Tune GX6 — in-app updater, pure logic (v1.2.0; changelog
// entries kept current, newest v1.3.0).
//
// Version comparison, GitHub "latest release" JSON parsing, APK asset
// selection and release-notes summarising. Deliberately free of Android
// imports so it can be unit-tested on a plain JVM with kotlinc; the
// network/download/install parts live in Updater.kt. No third-party libraries —
// the tiny JSON parser below exists so this file needs neither org.json
// (Android-only) nor any third-party library.
// Copyright (c) 2026 GeniusX6 (Adhip Pandey) — free, unlimited.
package com.geniusx6.gx6sound.update

data class ReleaseAsset(val name: String, val downloadUrl: String, val sizeBytes: Long)

data class ReleaseInfo(
    val tag: String,          // e.g. "v1.2.0"
    val version: String,      // cleaned, e.g. "1.2.0"
    val title: String,        // release name, may be blank
    val notes: String,        // release body (markdown), may be blank
    val apk: ReleaseAsset?    // chosen .apk asset, null if none attached
)

object UpdateLogic {

    // "v1.10", "1.10", "V1.10.1", "1.10-beta" -> [1, 10] / [1, 10, 1].
    // Suffixes after the numeric part are ignored. Null if the string
    // does not start (after an optional v) with a number.
    fun versionParts(raw: String): List<Int>? {
        var s = raw.trim()
        if (s.startsWith("v") || s.startsWith("V")) s = s.substring(1).trim()
        val match = Regex("""^(\d+(?:\.\d+)*)""").find(s) ?: return null
        return match.groupValues[1].split(".").map { it.toIntOrNull() ?: return null }
    }

    fun cleanVersion(raw: String): String =
        versionParts(raw)?.joinToString(".") ?: raw.trim().removePrefix("v").removePrefix("V")

    // Numeric compare: 1.10 > 1.9, 1.3.1 > 1.3, 1.3 == v1.3.0.
    // Returns negative/0/positive, or null if either side is unparseable.
    fun compareVersions(a: String, b: String): Int? {
        val pa = versionParts(a) ?: return null
        val pb = versionParts(b) ?: return null
        for (i in 0 until maxOf(pa.size, pb.size)) {
            val x = pa.getOrElse(i) { 0 }
            val y = pb.getOrElse(i) { 0 }
            if (x != y) return if (x < y) -1 else 1
        }
        return 0
    }

    fun isNewer(latest: String, current: String): Boolean =
        (compareVersions(latest, current) ?: 0) > 0

    // Only the exact release asset counts (asset name kept
    // as GX6-Sound-vX.Y.Z.apk through the Tune GX6 rename):
    // GX6-Sound-vX.Y.Z.apk over https. Another app's APK, a debug APK
    // or a checksum file attached to the same release is never
    // picked. When the release version is known the asset version
    // must match it, so a stale/misnamed upload cannot be installed
    // as if it were the new release.
    fun selectApkAsset(
        assets: List<ReleaseAsset>,
        version: String? = null
    ): ReleaseAsset? {
        val pattern = Regex("""(?i)^GX6-Sound-v(\d+(?:\.\d+)*)\.apk$""")
        return assets.firstOrNull { asset ->
            if (!asset.downloadUrl.startsWith("https://")) return@firstOrNull false
            val match = pattern.matchEntire(asset.name) ?: return@firstOrNull false
            version == null ||
                compareVersions(match.groupValues[1], version) == 0
        }
    }

    // Short, plain-text summary of markdown release notes for the
    // update prompt: headings/bold/code markers stripped, bullets
    // kept, capped by lines and characters.
    fun notesSummary(body: String, maxLines: Int = 6, maxChars: Int = 420): String {
        val lines = body.replace("\r\n", "\n").split("\n")
            .map { raw ->
                var line = raw.trim()
                line = line.replace(Regex("""^#{1,6}\s*"""), "")
                line = line.replace(Regex("""^[-*]\s+"""), "• ")
                line = line.replace("**", "").replace("__", "").replace("`", "")
                line = line.replace(Regex("""\[([^\]]+)\]\([^)]*\)"""), "$1")
                line.trim()
            }
            .filter { it.isNotBlank() }
        if (lines.isEmpty()) return ""
        var out = lines.take(maxLines).joinToString("\n")
        var truncated = lines.size > maxLines
        if (out.length > maxChars) {
            out = out.substring(0, maxChars).substringBeforeLast(" ", out.substring(0, maxChars))
            truncated = true
        }
        return if (truncated) "$out\n…" else out
    }

    // Parse a GitHub GET /repos/{owner}/{repo}/releases/latest payload.
    // Returns null on malformed JSON or a missing tag_name.
    fun parseRelease(json: String): ReleaseInfo? {
        val root = try {
            MiniJson.parse(json) as? Map<*, *> ?: return null
        } catch (e: Exception) {
            return null
        }
        val tag = (root["tag_name"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        if (versionParts(tag) == null) return null
        val assets = (root["assets"] as? List<*>)?.mapNotNull { item ->
            val a = item as? Map<*, *> ?: return@mapNotNull null
            val name = a["name"] as? String ?: return@mapNotNull null
            val url = a["browser_download_url"] as? String ?: return@mapNotNull null
            val size = (a["size"] as? Number)?.toLong() ?: 0L
            ReleaseAsset(name, url, size)
        } ?: emptyList()
        return ReleaseInfo(
            tag = tag,
            version = cleanVersion(tag),
            title = (root["name"] as? String)?.trim() ?: "",
            notes = (root["body"] as? String)?.trim() ?: "",
            apk = selectApkAsset(assets, cleanVersion(tag))
        )
    }
}

// Minimal JSON parser (objects, arrays, strings with escapes, numbers,
// booleans, null) — just enough for the GitHub releases API, so the
// updater stays dependency-free and JVM-testable.
internal object MiniJson {
    fun parse(text: String): Any? {
        val p = Parser(text)
        val value = p.value()
        p.ws()
        if (!p.atEnd()) throw IllegalArgumentException("Trailing content")
        return value
    }

    private class Parser(private val s: String) {
        private var i = 0
        fun atEnd() = i >= s.length
        fun ws() { while (i < s.length && s[i] in " \t\n\r") i++ }

        fun value(): Any? {
            ws()
            if (atEnd()) throw IllegalArgumentException("Unexpected end")
            return when (s[i]) {
                '{' -> obj()
                '[' -> arr()
                '"' -> string()
                't' -> literal("true", true)
                'f' -> literal("false", false)
                'n' -> literal("null", null)
                else -> number()
            }
        }

        private fun literal(word: String, v: Any?): Any? {
            if (!s.startsWith(word, i)) throw IllegalArgumentException("Bad literal")
            i += word.length
            return v
        }

        private fun obj(): Map<String, Any?> {
            val out = LinkedHashMap<String, Any?>()
            i++ // {
            ws()
            if (!atEnd() && s[i] == '}') { i++; return out }
            while (true) {
                ws()
                val key = string()
                ws()
                expect(':')
                out[key] = value()
                ws()
                if (atEnd()) throw IllegalArgumentException("Unclosed object")
                when (s[i]) {
                    ',' -> i++
                    '}' -> { i++; return out }
                    else -> throw IllegalArgumentException("Expected , or }")
                }
            }
        }

        private fun arr(): List<Any?> {
            val out = mutableListOf<Any?>()
            i++ // [
            ws()
            if (!atEnd() && s[i] == ']') { i++; return out }
            while (true) {
                out.add(value())
                ws()
                if (atEnd()) throw IllegalArgumentException("Unclosed array")
                when (s[i]) {
                    ',' -> i++
                    ']' -> { i++; return out }
                    else -> throw IllegalArgumentException("Expected , or ]")
                }
            }
        }

        private fun expect(c: Char) {
            if (atEnd() || s[i] != c) throw IllegalArgumentException("Expected $c")
            i++
        }

        private fun string(): String {
            expect('"')
            val sb = StringBuilder()
            while (true) {
                if (atEnd()) throw IllegalArgumentException("Unclosed string")
                val c = s[i++]
                when (c) {
                    '"' -> return sb.toString()
                    '\\' -> {
                        if (atEnd()) throw IllegalArgumentException("Bad escape")
                        when (val e = s[i++]) {
                            '"' -> sb.append('"')
                            '\\' -> sb.append('\\')
                            '/' -> sb.append('/')
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                if (i + 4 > s.length) throw IllegalArgumentException("Bad \\u")
                                sb.append(s.substring(i, i + 4).toInt(16).toChar())
                                i += 4
                            }
                            else -> throw IllegalArgumentException("Bad escape $e")
                        }
                    }
                    else -> sb.append(c)
                }
            }
        }

        private fun number(): Number {
            val start = i
            if (!atEnd() && s[i] == '-') i++
            while (!atEnd() && (s[i].isDigit() || s[i] in ".eE+-")) i++
            if (start == i) throw IllegalArgumentException("Bad value")
            val text = s.substring(start, i)
            return text.toLongOrNull() ?: text.toDoubleOrNull()
                ?: throw IllegalArgumentException("Bad number $text")
        }
    }
}

/**
 * In-app changelog shown in Settings → Updates → What's new.
 * Newest first; keep the top entry in step with CHANGELOG.md and the
 * GitHub release notes for that version.
 */
object ChangelogInfo {
    val ENTRIES = listOf(
        "v1.3.1" to
            "F-Droid-ready build, same sound. Tune GX6 now ships " +
                "in two flavours from one codebase: the GitHub build " +
                "keeps the in-app updater exactly as before, and the " +
                "F-Droid build has the updater compiled out with no " +
                "internet permission at all — updates there come " +
                "from F-Droid. Code checked for the F-Droid " +
                "submission: no tracking, ads or third-party " +
                "libraries. Settings and presets are kept.",
        "v1.3.0" to
            "Same app, new name: Tune GX6 (was GX6 Sound). " +
                "Same package, same signing key, same settings, " +
                "presets and updater — nothing to reinstall. " +
                "Professional polish, same sound: the GX design system " +
                "across every screen — consistent top bar with live " +
                "status, cards, buttons, type and spacing — plus " +
                "light and dark appearance (Settings → Appearance, " +
                "follows your phone by default), bigger 48dp touch " +
                "targets, clearer loading, empty and error states, " +
                "a one-time tip card on Home (Got it / Show next " +
                "time), tidier Settings, About and licences, and " +
                "subtle animations that respect reduce-motion. " +
                "The equaliser, all 12 presets, your custom presets " +
                "and the in-app updater work exactly as before, and " +
                "your saved settings are kept.",
        "v1.2.0" to
            "In-app updates: GX6 Sound (now Tune GX6) checks GitHub Releases in " +
                "the background (at most once every 6 hours, never " +
                "blocking your music) and can download and install an " +
                "update inside the app — Android still asks you to tap " +
                "Install once. Settings → Updates has a manual Check " +
                "for updates and this changelog. Internet is used only " +
                "to check GitHub for updates: no tracking, no " +
                "analytics, no account, and no audio, messages or " +
                "contacts are ever scanned. Your saved settings and " +
                "presets are kept across updates. New GX6 family " +
                "icon — same app, same settings.",
        "v1.1.0" to
            "Modern bottom-nav tabs (Home, Presets, Equaliser, Scan, " +
                "Settings), privacy-minimal scan, per-device profiles, " +
                "backup/restore, hearing-safety cap, Quick Settings " +
                "tile and widget, and a watchdog that re-attaches " +
                "effects your phone dropped. Presets renamed to GX " +
                "Signature Warm / Bass / Voice (same curves).",
        "v1.0.1" to
            "Volume fix: Volume Boost slider (0 to +12 dB, you " +
                "decide), re-staged gain so GX6 on is equal or " +
                "slightly louder than bypass, and speaker protection " +
                "that scales with phone volume and boost.",
        "v1.0.0" to
            "First release: phone scan with smart recommendation, " +
                "12 free presets, unlimited custom presets, per-band " +
                "EQ with live curve, bass/width/balance/compressor, " +
                "per-output profiles and A/B bypass."
    )

    fun text(): String =
        ENTRIES.joinToString("\n\n") { (version, notes) -> "$version\n$notes" }
}
