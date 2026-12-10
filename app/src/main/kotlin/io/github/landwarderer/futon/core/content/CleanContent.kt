package io.github.landwarderer.futon.core.content

import io.github.landwarderer.futon.core.model.isNsfw
import io.github.landwarderer.futon.core.model.unwrap
import okhttp3.HttpUrl
import org.jsoup.Jsoup
import org.koitharu.kotatsu.parsers.MangaLoaderContext
import org.koitharu.kotatsu.parsers.MangaParser
import org.koitharu.kotatsu.parsers.ParsersApi
import org.koitharu.kotatsu.parsers.ParsersBundle
import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaSource
import org.koitharu.kotatsu.parsers.model.ParserMangaSource

/** Source adapters and their classification evidence must be explicitly registered in the app. */
internal object CleanContent : ParsersBundle {

    private val policy = ContentPolicy(emptyMap())

    override val apiVersion = ParsersApi.VERSION
    override val version = 0L
    override val revision = "clean"
    override val sources: List<ParserMangaSource> = emptyList()

    override fun findSource(name: String): ParserMangaSource? = sources.find { it.name == name }

    override fun newParser(source: ParserMangaSource, context: MangaLoaderContext): MangaParser =
        throw UnsupportedOperationException("No approved parser is registered")

    override suspend fun resolveLink(context: MangaLoaderContext, link: HttpUrl): Manga? = null

    fun allowsSource(source: MangaSource): Boolean {
        val candidate = source.unwrap()
        return policy.allowsSource(candidate.name) && findSource(candidate.name) === candidate
    }

    fun allows(manga: Manga): Boolean {
        if (!allowsSource(manga.source)) return false
        return policy.allows(
            ContentPolicy.Metadata(
                sourceId = manga.source.name,
                ageRating = when (manga.contentRating) {
                    ContentRating.ADULT -> ContentPolicy.AgeRating.MATURE
                    ContentRating.SUGGESTIVE -> ContentPolicy.AgeRating.TEEN
                    // The generic parser SAFE value is insufficient to establish a publisher age rating.
                    ContentRating.SAFE, null -> null
                },
                trustedClassification = false,
                nsfw = manga.isNsfw(),
                title = manga.title,
                alternateTitles = manga.altTitles,
                tagsAndGenres = manga.tags.flatMap { listOf(it.key, it.title) },
                description = manga.description?.let { Jsoup.parse(it).text() },
                classifications = emptyList(),
            ),
        )
    }

    fun allowsExternalPackage(packageName: String): Boolean = packageName in approvedPackages

    fun allowsExternalRepository(url: String): Boolean = url in approvedRepositories

    fun requireAllowed(manga: Manga): Manga {
        if (!allows(manga)) throw RejectedContentException()
        return manga
    }

    private val approvedPackages = emptySet<String>()
    private val approvedRepositories = emptySet<String>()
}

internal class RejectedContentException : IllegalArgumentException("Content could not be verified")
