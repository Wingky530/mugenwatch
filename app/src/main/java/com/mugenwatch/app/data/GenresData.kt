package com.mugenwatch.app.data

import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin

data class GenreItem(
    val name: String,
    val slug: String,
    val defaultImage: String,
    val spanTwoCols: Boolean = false,
    val fallbackTitle: String = "",
    val fallbackBanner: String? = null
)

data class GenreBentoUi(
    val name: String,
    val slug: String,
    val image: String,
    val animeTitle: String = "",
    val spanTwoCols: Boolean = false
)

object GenresData {
    val OFFICIAL_GENRES = setOf(
        "Action", "Adventure", "Comedy", "Drama", "Ecchi", "Fantasy", "Horror", "Mahou Shoujo",
        "Mecha", "Music", "Mystery", "Psychological", "Romance", "Sci-Fi", "Slice of Life",
        "Sports", "Supernatural", "Thriller"
    )

    val ALL_GENRES: List<GenreItem> = listOf(
        GenreItem("Action", "action", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx113415-LHBAeoZDIsnF.jpg", spanTwoCols = true),
        GenreItem("Adventure", "adventure", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx21459-nYh85uj2Fuwr.jpg"),
        GenreItem("Comedy", "comedy", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx21202-T2nEqW3hA5Qv.png"),
        GenreItem("Drama", "drama", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx101348-2fhDFPCuMNiz.jpg", spanTwoCols = true),
        GenreItem("Fantasy", "fantasy", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx11757-SxYDUzdr9rh2.jpg"),
        GenreItem("Horror", "horror", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx1535-kUgkcrfOrkUM.jpg"),
        GenreItem("Romance", "romance", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx20755-dWrhs569YGUO.jpg"),
        GenreItem("Sci-Fi", "sci-fi", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx1-GCsPm7waJ4kS.png"),
        GenreItem("Slice of Life", "slice-of-life", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx19-gtMC64182sm4.jpg"),
        GenreItem("Sports", "sports", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx20464-eW7ZRM2X8E4x.png", spanTwoCols = true),
        GenreItem("Mystery", "mystery", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx19-gtMC64182sm4.jpg"),
        GenreItem("Supernatural", "supernatural", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx113415-LHBAeoZDIsnF.jpg"),
        GenreItem("Psychological", "psychological", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx13601-i42VFuHpqEOJ.jpg"),
        GenreItem("Thriller", "thriller", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx1535-kUgkcrfOrkUM.jpg"),
        GenreItem("Mecha", "mecha", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx30-AI1zr74Dh4ye.jpg"),
        GenreItem("Music", "music", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx20665-TLgkL8T8IRFd.png"),
        GenreItem("Mahou Shoujo", "mahou-shoujo", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx9756-QnUGwlwwnsuN.jpg", fallbackTitle = "Puella Magi Madoka Magica", fallbackBanner = "https://s4.anilist.co/file/anilistcdn/media/anime/banner/9756-d5M8NffgJJHB.jpg"),
        GenreItem("Ecchi", "ecchi", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/b19815-sEOQ9yQaPKlk.jpg"),
        GenreItem("Isekai", "isekai", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx11757-SxYDUzdr9rh2.jpg", spanTwoCols = true),
        GenreItem("School", "school", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx20755-dWrhs569YGUO.jpg"),
        GenreItem("Magic", "magic", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx154587-qQTzQnEJJ3oB.jpg"),
        GenreItem("Vampire", "vampire", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx777-F6547pSAR2Zd.jpg"),
        GenreItem("Demons", "demons", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx101922-WBsBl0ClmgYL.jpg"),
        GenreItem("Martial Arts", "martial-arts", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx116006-Wt8JSA1ZQxlM.png"),
        GenreItem("Space", "space", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx1-GCsPm7waJ4kS.png"),
        GenreItem("Historical", "historical", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx101348-2fhDFPCuMNiz.jpg"),
        GenreItem("Super Power", "super-power", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx21459-nYh85uj2Fuwr.jpg"),
        GenreItem("Gore", "gore", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/medium/b20605-k665mVkSug8D.jpg"),
        GenreItem("Cyberpunk", "cyberpunk", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx120377-ayZPoxiWt4Li.jpg"),
        GenreItem("Post-Apocalyptic", "post-apocalyptic", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx105333-GybuoSoOZfpH.jpg", spanTwoCols = true),
        GenreItem("Time Manipulation", "time-manipulation", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx21-ELSYx3yMPcKM.jpg"),
        GenreItem("Mythology", "mythology", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx20447-EoQXeygHaVCK.jpg"),
        GenreItem("Military", "military", "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx1575-hsmWM2ydNm1m.jpg")
    )

    val GENRE_MAP: Map<String, String> = mapOf(
        "action" to "Action", "adventure" to "Adventure", "comedy" to "Comedy", "drama" to "Drama",
        "fantasy" to "Fantasy", "horror" to "Horror", "romance" to "Romance", "sci-fi" to "Sci-Fi",
        "slice-of-life" to "Slice of Life", "sports" to "Sports", "mystery" to "Mystery",
        "supernatural" to "Supernatural", "psychological" to "Psychological", "thriller" to "Thriller",
        "mecha" to "Mecha", "music" to "Music", "mahou-shoujo" to "Mahou Shoujo", "ecchi" to "Ecchi",
        "isekai" to "Isekai", "school" to "School", "magic" to "Magic", "vampire" to "Vampire",
        "demons" to "Demons", "martial-arts" to "Martial Arts", "space" to "Space",
        "historical" to "Historical", "super-power" to "Super Power", "gore" to "Gore",
        "cyberpunk" to "Cyberpunk", "post-apocalyptic" to "Post-Apocalyptic",
        "mythology" to "Mythology", "time-manipulation" to "Time Manipulation", "military" to "Military"
    )

    fun resolveGenreName(slug: String): String {
        return GENRE_MAP[slug.lowercase()] ?: slug.split("-").joinToString(" ") { w ->
            w.replaceFirstChar { it.uppercase() }
        }
    }

    data class BentoCandidate(
        val id: Int,
        val titleRomaji: String?,
        val titleEnglish: String?,
        val titleNative: String?,
        val poster: String?,
        val banner: String?,
        val genres: List<String>,
        val tags: List<String>
    )

    fun pickBentoGenres(candidates: List<BentoCandidate>, userId: String, titlePref: String): List<GenreBentoUi> {
        if (candidates.isEmpty()) {
            return ALL_GENRES.map {
                GenreBentoUi(it.name, it.slug, it.fallbackBanner ?: it.defaultImage, it.fallbackTitle, it.spanTwoCols)
            }
        }
        val daySeed = System.currentTimeMillis() / 86_400_000L
        var hash = 0
        for (ch in userId) {
            hash = (hash shl 5) - hash + ch.code
        }
        var s = (daySeed + abs(hash)).toDouble()
        fun nextRand(): Double {
            s = sin(s) * 10_000.0
            return s - floor(s)
        }

        fun priority(name: String): Int = when {
            name !in OFFICIAL_GENRES -> 1
            name in listOf("Mahou Shoujo", "Mecha", "Sports", "Music", "Horror") -> 2
            name in listOf("Action", "Comedy", "Drama", "Fantasy", "Sci-Fi", "Romance") -> 4
            else -> 3
        }

        val used = mutableSetOf<Int>()
        val picks = mutableMapOf<String, BentoCandidate>()
        for (g in ALL_GENRES.sortedBy { priority(it.name) }) {
            val matches = candidates.filter { item ->
                if (item.id in used || item.poster.isNullOrBlank()) return@filter false
                val isGenre = item.genres.contains(g.name)
                if (g.name in OFFICIAL_GENRES) isGenre
                else isGenre || item.tags.any { t ->
                    t == g.name || (g.name == "Isekai" && t.contains("Isekai", ignoreCase = true))
                }
            }
            if (matches.isNotEmpty()) {
                val chosen = matches[(nextRand() * matches.size).toInt().coerceIn(0, matches.lastIndex)]
                used.add(chosen.id)
                picks[g.name] = chosen
            }
        }

        return ALL_GENRES.map { g ->
            val picked = picks[g.name]
            if (picked != null) {
                val title = when (titlePref) {
                    "english" -> picked.titleEnglish ?: picked.titleRomaji ?: picked.titleNative ?: ""
                    "native" -> picked.titleNative ?: picked.titleRomaji ?: picked.titleEnglish ?: ""
                    else -> picked.titleRomaji ?: picked.titleEnglish ?: picked.titleNative ?: ""
                }
                GenreBentoUi(
                    name = g.name,
                    slug = g.slug,
                    image = picked.banner ?: picked.poster ?: g.defaultImage,
                    animeTitle = title,
                    spanTwoCols = g.spanTwoCols
                )
            } else {
                GenreBentoUi(g.name, g.slug, g.fallbackBanner ?: g.defaultImage, g.fallbackTitle, g.spanTwoCols)
            }
        }
    }
}
