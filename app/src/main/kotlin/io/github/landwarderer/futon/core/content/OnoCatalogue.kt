package io.github.landwarderer.futon.core.content

import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.model.ContentType
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaState
import org.koitharu.kotatsu.parsers.model.MangaTag
import org.koitharu.kotatsu.parsers.model.ParserMangaSource

/** Individually reviewed French editions. See docs/futon-clean-publisher-access.md. */
internal object OnoCatalogue {
    const val HOST = "www.ono.live"
    val source = object : ParserMangaSource("ONO_FR_CURATED", "ONO · Sélection Futon Clean", "fr", ContentType.COMICS, false) {}

    data class Edition(
        val manga: Manga,
        val publisherAudience: String,
        val publisherEvidence: String,
    )

    private val sistersPath = "/webtoon/les-soeurs-gremillet"
    val editions = listOf(
        Edition(
            manga = Manga(
                id = 6_744_200_001L,
                title = "Les Sœurs Grémillet",
                altTitles = setOf("Les soeurs Grémillet"),
                url = sistersPath,
                publicUrl = "https://$HOST$sistersPath",
                rating = 0f,
                contentRating = ContentRating.SAFE,
                coverUrl = null,
                tags = setOf(
                    MangaTag("Aventure", "aventure", source),
                    MangaTag("Fantastique", "fantastique", source),
                ),
                state = MangaState.FINISHED,
                authors = setOf("Giovanni Di Gregorio", "Alessandro Barbucci"),
                description = "Une photo oubliée lance trois sœurs sur la piste d’un secret de famille.",
                chapters = emptyList(),
                source = source,
            ),
            publisherAudience = "Dupuis \"Tous Publics\"",
            publisherEvidence = "https://www.dupuis.com/les-soeurs-gremillet/bd/les-soeurs-gremillet-tome-1-le-reve-de-sarah/83081",
        ),
    )
}
