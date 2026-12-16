package com.example.musicplayer.data

data class LyricLine(val timeMs: Long, val text: String)

object LyricsRepository {
    private val lyricsDb = mapOf(
        "song_1" to """
            [00:00.00] Я помню чудное мгновенье
            [00:05.00] Передо мной явилась ты
            [00:10.00] Как мимолётное виденье
            [00:15.00] Как гений чистой красоты
        """.trimIndent(),
        "song_2" to """
            [00:00.00] Вихри снежные крутя
            [00:04.00] То, как зверь, она завоет
            [00:08.00] То заплачет, как дитя
        """.trimIndent()
    )

    fun getLyrics(songId: String): List<LyricLine> {
        val raw = lyricsDb[songId] ?: return emptyList()
        return raw.lines().mapNotNull { line ->
            val match = Regex("""\[(\d+):(\d+)\.(\d+)](.+)""").find(line) ?: return@mapNotNull null
            val (min, sec, _, text) = match.destructured
            LyricLine(
                timeMs = min.toLong() * 60_000 + sec.toLong() * 1000,
                text = text.trim()
            )
        }
    }
}
