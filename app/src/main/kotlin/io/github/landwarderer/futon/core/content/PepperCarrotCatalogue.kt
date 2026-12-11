package io.github.landwarderer.futon.core.content

import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.model.ContentType
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.model.MangaPage
import org.koitharu.kotatsu.parsers.model.MangaTag
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import java.util.Locale

internal object PepperCarrotCatalogue {
    const val HOST = "www.peppercarrot.com"
    const val SERIES_PATH = "/fr/webcomics/peppercarrot.html"
    const val ASSET_ROOT = "clean/peppercarrot/"
    private const val PAGE_URI_PREFIX = "futon-bundled://peppercarrot/"
    private const val SERIES_ID = 6_744_200_101L
    const val AUDIENCE = "Tous les âges"
    const val AUDIENCE_EVIDENCE = "https://$HOST$SERIES_PATH"

    val source = object : ParserMangaSource("PEPPERCARROT_FR", "Pepper&Carrot", "fr", ContentType.COMICS, false) {}

    private val episodes = listOf(
        Episode(1, "Potion d’envol", "ep01_Potion-of-Flight", 4),
        Episode(2, "Les potions arc-en-ciel", "ep02_Rainbow-potions", 6),
        Episode(3, "L’ingrédient secret", "ep03_The-secret-ingredients", 8),
    )

    val manga = Manga(
        id = SERIES_ID,
        title = "Pepper&Carrot",
        altTitles = setOf("Pepper et Carrot"),
        url = SERIES_PATH,
        publicUrl = AUDIENCE_EVIDENCE,
        rating = 0f,
        contentRating = ContentRating.SAFE,
        coverUrl = null,
        tags = setOf(
            MangaTag("Fantastique", "fantastique", source),
            MangaTag("Humour", "humour", source),
        ),
        state = null,
        authors = setOf("David Revoy"),
        description = "Une jeune sorcière et son chat explorent un monde de magie. " +
            "Épisodes 1 à 3 par David Revoy (peppercarrot.com), CC BY 4.0, pages françaises inchangées.",
        chapters = episodes.map { it.chapter },
        source = source,
    )

    fun pages(chapter: MangaChapter): List<MangaPage> {
        if (chapter.source !== source || !CleanContent.allows(manga)) throw RejectedContentException()
        return episodes.firstOrNull { it.chapter == chapter }?.pages ?: throw RejectedContentException()
    }

    fun pageAsset(page: MangaPage): String {
        if (page.source !== source || !CleanContent.allows(manga)) throw RejectedContentException()
        val approvedPage = episodes.asSequence().flatMap { it.pages.asSequence() }.firstOrNull { it == page }
            ?: throw RejectedContentException()
        return ASSET_ROOT + approvedPage.url.removePrefix(PAGE_URI_PREFIX)
    }

    private class Episode(number: Int, title: String, slug: String, lastPage: Int) {
        val chapter = MangaChapter(
            id = SERIES_ID + number,
            title = title,
            number = number.toFloat(),
            volume = 0,
            url = "/fr/webcomic/$slug.html",
            scanlator = "David Revoy · CC BY 4.0",
            uploadDate = 0,
            branch = null,
            source = source,
        )
        val pages = (0..lastPage).map { index ->
            MangaPage(
                id = SERIES_ID + number * 100 + index,
                url = PAGE_URI_PREFIX + String.format(Locale.ROOT, "e%02d-p%02d.jpg", number, index),
                preview = null,
                source = source,
            )
        }
    }
}
