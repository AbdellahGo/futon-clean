package io.github.landwarderer.futon.core.content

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

    private val policy = ContentPolicy(mapOf(
        OnoCatalogue.source.name to ContentPolicy.SourceApproval(language = "fr", reliableClassification = true),
    ))

    override val apiVersion = ParsersApi.VERSION
    override val version = 0L
    override val revision = "clean"
    override val sources: List<ParserMangaSource> = listOf(OnoCatalogue.source)

    override fun findSource(name: String): ParserMangaSource? = sources.find { it.name == name }

    override fun newParser(source: ParserMangaSource, context: MangaLoaderContext): MangaParser {
        if (source !== OnoCatalogue.source) throw RejectedContentException()
        return OnoCatalogueParser(context.getConfig(source))
    }

    override suspend fun resolveLink(context: MangaLoaderContext, link: HttpUrl): Manga? =
        findApprovedLink(link.toString())

    fun findCataloguePath(source: MangaSource, path: String): Manga? {
        if (!isWebsiteOnly(source)) return null
        return OnoCatalogue.editions.firstOrNull { it.manga.url == path }?.manga?.takeIf(::allows)
    }

    fun findApprovedLink(url: String): Manga? =
        OnoCatalogue.editions.firstOrNull { it.manga.publicUrl == url }?.manga?.takeIf(::allows)

    fun isWebsiteOnly(source: MangaSource): Boolean = source.unwrap() === OnoCatalogue.source

    fun allowsChapterAccess(source: MangaSource): Boolean = allowsSource(source) && !isWebsiteOnly(source)

    fun allowsSource(source: MangaSource): Boolean {
        val candidate = source.unwrap()
        return policy.allowsSource(candidate.name) && findSource(candidate.name) === candidate
    }

    fun allows(manga: Manga): Boolean {
        if (!allowsSource(manga.source)) return false
        val edition = OnoCatalogue.editions.firstOrNull { it.manga.id == manga.id } ?: return false
        // A parcel can omit chapters. Every other field must match the reviewed edition.
        // Imported covers, descriptions, tags and chapter references cannot inherit its approval.
        if (!manga.chapters.isNullOrEmpty() ||
            manga.copy(source = manga.source.unwrap(), chapters = emptyList()) != edition.manga
        ) return false
        val age = when (edition.publisherAudience) {
            "Dupuis \"Tous Publics\"" -> ContentPolicy.AgeRating.ALL_AGES
            else -> null
        }
        return policy.allows(
            ContentPolicy.Metadata(
                sourceId = manga.source.name,
                ageRating = age,
                trustedClassification = edition.publisherEvidence.isNotBlank(),
                nsfw = when (manga.contentRating) {
                    ContentRating.SAFE -> false
                    ContentRating.ADULT, ContentRating.SUGGESTIVE -> true
                    null -> null
                },
                title = manga.title,
                alternateTitles = manga.altTitles,
                tagsAndGenres = manga.tags.flatMap { listOf(it.key, it.title) },
                description = manga.description?.let { Jsoup.parse(it).text() },
                classifications = listOf(edition.publisherAudience),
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
