package com.atlasflame.tv

import java.util.ArrayDeque
import java.util.LinkedHashMap
import java.util.Locale

data class CaptionProfile(
    val name: String,
    val mode: String,
    val maxCharactersPerSecond: Double,
    val duplicateWindowMillis: Long,
)

data class BoostedCaption(
    val text: String,
    val durationMillis: Long,
    val profile: String,
    val mode: String,
    val packageName: String,
    val engine: String = "native_passthrough",
)

object CaptionProfileRouter {
    private val profiles = listOf(
        Triple(
            "youtube",
            listOf("com.google.android.youtube.tv", "com.teamsmart.videomanager.tv"),
            CaptionProfile("youtube", "streaming_fast", 18.0, 3_500),
        ),
        Triple(
            "streaming_vod",
            listOf(
                "com.netflix.ninja",
                "com.amazon.amazonvideo.livingroom",
                "com.disney.disneyplus",
                "com.globo.globotv",
            ),
            CaptionProfile("streaming_vod", "cinema_quality", 16.5, 4_000),
        ),
        Triple(
            "anime_torrent",
            listOf("com.stremio.one", "org.xbmc.kodi", "com.mxtech.videoplayer.ad"),
            CaptionProfile("anime_torrent", "anime_xianxia", 19.0, 3_000),
        ),
        Triple(
            "iptv_live",
            listOf(
                "com.nst.iptvsmarters",
                "com.instantbits.cast.webvideo",
                "org.videolan.vlc",
            ),
            CaptionProfile("iptv_live", "broadcast_live", 17.5, 2_500),
        ),
    )
    private val defaultProfile = CaptionProfile("global_default", "universal_live", 17.5, 3_000)

    fun resolve(packageName: String): CaptionProfile {
        val packageLower = packageName.lowercase(Locale.ROOT)
        return profiles.firstOrNull { (_, packages, _) ->
            packages.any { packageLower.contains(it) }
        }?.third ?: defaultProfile
    }
}

object CaptionTextFormatter {
    fun wrapLines(text: String, maxCharacters: Int = 42, maxLines: Int = 2): String {
        require(maxCharacters > 0) { "maxCharacters must be positive" }
        require(maxLines > 0) { "maxLines must be positive" }

        val normalized = text.trim().replace(Regex("\\s+"), " ")
        if (normalized.length <= maxCharacters) return normalized

        val lines = mutableListOf<String>()
        var current = ""
        for (word in normalized.split(' ')) {
            val candidate = listOf(current, word).filter(String::isNotEmpty).joinToString(" ")
            if (candidate.length <= maxCharacters || current.isEmpty()) {
                current = candidate
            } else {
                lines += current
                current = word
            }
        }
        if (current.isNotEmpty()) lines += current
        if (lines.size > maxLines) {
            val lastLineIndex = maxLines - 1
            lines[lastLineIndex] = lines.drop(lastLineIndex).joinToString(" ")
            return lines.take(maxLines).joinToString("\n")
        }
        return lines.joinToString("\n")
    }
}

class CaptionBooster {
    private val cache = object : LinkedHashMap<String, String>(256, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?): Boolean =
            size > 256
    }
    private val recent = ArrayDeque<Pair<Long, String>>()

    @Synchronized
    fun boost(text: String, packageName: String, nowMillis: Long = System.currentTimeMillis()): BoostedCaption? {
        val clean = text.trim().replace(Regex("\\s+"), " ")
        if (clean.isEmpty()) return null

        val profile = CaptionProfileRouter.resolve(packageName)
        val normalized = clean.lowercase(Locale.ROOT)
        while (recent.isNotEmpty() && nowMillis - recent.first().first > profile.duplicateWindowMillis) {
            recent.removeFirst()
        }
        if (recent.any { nowMillis - it.first <= profile.duplicateWindowMillis && it.second == normalized }) {
            return null
        }
        recent.addLast(nowMillis to normalized)
        while (recent.size > 16) recent.removeFirst()

        val cacheKey = "auto\u0000$clean"
        val outputText = cache[cacheKey] ?: clean.also { cache[cacheKey] = it }
        val formatted = CaptionTextFormatter.wrapLines(outputText)
        val duration = ((formatted.replace("\n", " ").length / profile.maxCharactersPerSecond) * 1_000)
            .toLong()
            .coerceIn(1_400, 6_500)

        return BoostedCaption(
            text = formatted,
            durationMillis = duration,
            profile = profile.name,
            mode = profile.mode,
            packageName = packageName,
        )
    }

}
