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
        PepperCarrotCatalogue.source.name to ContentPolicy.SourceApproval(language = "fr", reliableClassification = true),
    ))

    private val editions = OnoCatalogue.editions.map { Edition(it.manga, it.publisherAudience, it.publisherEvidence) } +
        Edition(PepperCarrotCatalogue.manga, PepperCarrotCatalogue.AUDIENCE, PepperCarrotCatalogue.AUDIENCE_EVIDENCE)

    override val apiVersion = ParsersApi.VERSION
    override val version = 0L
    override val revision = "clean"
    override val sources: List<ParserMangaSource> = listOf(OnoCatalogue.source, PepperCarrotCatalogue.source)

    override fun findSource(name: String): ParserMangaSource? = sources.find { it.name == name }

    override fun newParser(source: ParserMangaSource, context: MangaLoaderContext): MangaParser {
        val domain = when {
            source === OnoCatalogue.source -> OnoCatalogue.HOST
            source === PepperCarrotCatalogue.source -> PepperCarrotCatalogue.HOST
            else -> throw RejectedContentException()
        }
        return ReviewedCatalogueParser(source, domain, context.getConfig(source))
    }

    override suspend fun resolveLink(context: MangaLoaderContext, link: HttpUrl): Manga? =
        findApprovedLink(link.toString())

    fun catalogue(source: MangaSource): List<Manga> =
        editions.map { it.manga }.filter { it.source === source.unwrap() && allows(it) }

    fun findCataloguePath(source: MangaSource, path: String): Manga? =
        catalogue(source).firstOrNull { it.url == path }

    fun findApprovedLink(url: String): Manga? =
        editions.firstOrNull { it.manga.publicUrl == url }?.manga?.takeIf(::allows)

    fun findBundledManga(id: Long): Manga? =
        PepperCarrotCatalogue.manga.takeIf { it.id == id && allows(it) }

    fun isWebsiteOnly(source: MangaSource): Boolean = source.unwrap() === OnoCatalogue.source

    fun isBundledSource(source: MangaSource): Boolean = source.unwrap() === PepperCarrotCatalogue.source

    fun allowsChapterAccess(source: MangaSource): Boolean = allowsSource(source) && isBundledSource(source)

    fun allowsSource(source: MangaSource): Boolean {
        val candidate = source.unwrap()
        return policy.allowsSource(candidate.name) && findSource(candidate.name) === candidate
    }

    fun allows(manga: Manga): Boolean = findApprovedEdition(manga) != null

    private fun findApprovedEdition(manga: Manga): Edition? {
        if (!allowsSource(manga.source)) return null
        val edition = editions.firstOrNull { it.manga.id == manga.id } ?: return null
        // A parcel omits chapters. Any chapter list that is present must match the reviewed edition.
        if (manga.copy(source = manga.source.unwrap(), chapters = manga.chapters ?: edition.manga.chapters)
            != edition.manga
        ) return null
        val age = when (edition.audience) {
            "Dupuis \"Tous Publics\"", PepperCarrotCatalogue.AUDIENCE -> ContentPolicy.AgeRating.ALL_AGES
            else -> null
        }
        return edition.takeIf { policy.allows(
            ContentPolicy.Metadata(
                sourceId = manga.source.name,
                ageRating = age,
                trustedClassification = edition.evidence.isNotBlank(),
                nsfw = when (manga.contentRating) {
                    ContentRating.SAFE -> false
                    ContentRating.ADULT, ContentRating.SUGGESTIVE -> true
                    null -> null
                },
                title = manga.title,
                alternateTitles = manga.altTitles,
                tagsAndGenres = manga.tags.flatMap { listOf(it.key, it.title) },
                description = manga.description?.let { Jsoup.parse(it).text() },
                classifications = listOf(edition.audience),
            ),
        ) }
    }

    fun allowsExternalPackage(packageName: String): Boolean = packageName in approvedPackages

    fun allowsExternalRepository(url: String): Boolean = url in approvedRepositories

    fun requireAllowed(manga: Manga): Manga =
        findApprovedEdition(manga)?.manga ?: throw RejectedContentException()

    private data class Edition(val manga: Manga, val audience: String, val evidence: String)

    private val approvedPackages = emptySet<String>()
    private val approvedRepositories = emptySet<String>()
}

internal class RejectedContentException : IllegalArgumentException("Content could not be verified")
