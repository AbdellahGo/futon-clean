@file:Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")

package io.github.landwarderer.futon.core.content

import okhttp3.Headers
import okhttp3.Interceptor
import okhttp3.Response
import org.koitharu.kotatsu.parsers.InternalParsersApi
import org.koitharu.kotatsu.parsers.MangaParser
import org.koitharu.kotatsu.parsers.config.ConfigKey
import org.koitharu.kotatsu.parsers.config.MangaSourceConfig
import org.koitharu.kotatsu.parsers.model.Favicons
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaListFilterCapabilities
import org.koitharu.kotatsu.parsers.model.MangaListFilterOptions
import org.koitharu.kotatsu.parsers.model.MangaPage
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import org.koitharu.kotatsu.parsers.model.SortOrder
import org.koitharu.kotatsu.parsers.model.YEAR_UNKNOWN
import org.koitharu.kotatsu.parsers.model.search.MangaSearchQuery
import org.koitharu.kotatsu.parsers.model.search.MangaSearchQueryCapabilities
import org.koitharu.kotatsu.parsers.model.search.QueryCriteria
import org.koitharu.kotatsu.parsers.model.search.SearchCapability
import org.koitharu.kotatsu.parsers.model.search.SearchableField
import java.io.IOException
import java.text.Normalizer
import java.util.Locale

/** Adapts the reviewed local catalogue to Futon's normal source and search entry points. */
@OptIn(InternalParsersApi::class)
internal class ReviewedCatalogueParser(
    override val source: ParserMangaSource,
    override val domain: String,
    override val config: MangaSourceConfig,
) : MangaParser {
    override val availableSortOrders = setOf(SortOrder.RELEVANCE, SortOrder.ALPHABETICAL, SortOrder.ALPHABETICAL_DESC)
    override val searchQueryCapabilities = MangaSearchQueryCapabilities(
        SearchCapability(SearchableField.TITLE_NAME, setOf(QueryCriteria.Match::class), isMultiple = false),
    )
    override val filterCapabilities = MangaListFilterCapabilities(
        isMultipleTagsSupported = true,
        isTagsExclusionSupported = true,
        isSearchSupported = true,
        isSearchWithFiltersSupported = true,
        isAuthorSearchSupported = true,
    )
    override val authorizationProvider = null
    override val configKeyDomain = ConfigKey.Domain(domain)

    override suspend fun getList(query: MangaSearchQuery): List<Manga> {
        val criterion = query.criteria.singleOrNull()
        if (query.criteria.isNotEmpty() &&
            (criterion !is QueryCriteria.Match<*> || criterion.field != SearchableField.TITLE_NAME)
        ) return emptyList()
        return getList(
            query.offset,
            query.order ?: SortOrder.RELEVANCE,
            MangaListFilter(query = (criterion as? QueryCriteria.Match<*>)?.value as? String),
        )
    }

    override suspend fun getList(offset: Int, order: SortOrder, filter: MangaListFilter): List<Manga> {
        if (offset < 0 || filter.locale?.language?.let { it != "fr" } == true ||
            filter.originalLocale != null || filter.demographics.isNotEmpty() ||
            filter.year != YEAR_UNKNOWN || filter.yearFrom != YEAR_UNKNOWN || filter.yearTo != YEAR_UNKNOWN ||
            (filter.types.isNotEmpty() && source.contentType !in filter.types)
        ) return emptyList()
        val query = filter.query?.let(::searchText).orEmpty()
        val author = filter.author?.let(::searchText).orEmpty()
        val matching = catalogue().filter { manga ->
            (query.isEmpty() || (manga.altTitles + manga.title).any { query in searchText(it) }) &&
                (author.isEmpty() || manga.authors.any { author in searchText(it) }) &&
                manga.tags.containsAll(filter.tags) && manga.tags.none { it in filter.tagsExclude } &&
                (filter.states.isEmpty() || manga.state in filter.states) &&
                (filter.contentRating.isEmpty() || manga.contentRating in filter.contentRating)
        }
        return when (order) {
            SortOrder.ALPHABETICAL -> matching.sortedBy { searchText(it.title) }
            SortOrder.ALPHABETICAL_DESC -> matching.sortedByDescending { searchText(it.title) }
            else -> matching
        }.drop(offset)
    }

    override suspend fun getDetails(manga: Manga): Manga {
        if (manga.source !== source) throw RejectedContentException()
        return CleanContent.requireAllowed(manga)
    }

    override suspend fun getRelatedManga(seed: Manga): List<Manga> {
        CleanContent.requireAllowed(seed)
        return catalogue().filter { it.id != seed.id && it.tags.any(seed.tags::contains) }
    }

    override suspend fun getFilterOptions() = MangaListFilterOptions(
        availableTags = catalogue().flatMapTo(linkedSetOf()) { it.tags },
        availableStates = catalogue().mapNotNullTo(linkedSetOf()) { it.state },
    )

    override suspend fun getPages(chapter: MangaChapter): List<MangaPage> {
        if (chapter.source !== source || !CleanContent.isBundledSource(source)) throw RejectedContentException()
        return PepperCarrotCatalogue.pages(chapter)
    }

    override suspend fun getPageUrl(page: MangaPage): String {
        if (page.source !== source || !CleanContent.isBundledSource(source)) throw RejectedContentException()
        PepperCarrotCatalogue.pageAsset(page)
        return page.url
    }
    override suspend fun getFavicons() = Favicons.EMPTY
    override fun onCreateConfig(keys: MutableCollection<ConfigKey<*>>) = Unit
    override fun getRequestHeaders(): Headers = EMPTY_HEADERS
    override fun intercept(chain: Interceptor.Chain): Response = throw IOException("Catalogue is offline")

    private fun catalogue() = CleanContent.catalogue(source)

    private fun searchText(text: String): String = Normalizer.normalize(text.lowercase(Locale.ROOT), Normalizer.Form.NFD)
        .replace(COMBINING_MARKS, "")
        .replace("œ", "oe")
        .trim()

    private companion object {
        val COMBINING_MARKS = Regex("\\p{M}+")
        val EMPTY_HEADERS = Headers.Builder().build()
    }
}
