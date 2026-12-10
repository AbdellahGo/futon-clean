package io.github.landwarderer.futon.core.content

import io.github.landwarderer.futon.core.cache.MemoryContentCache
import io.github.landwarderer.futon.core.model.AnonymousMangaSource
import io.github.landwarderer.futon.core.parser.MangaDataRepository
import io.github.landwarderer.futon.core.parser.MangaRepository
import io.github.landwarderer.futon.core.parser.MirrorSwitcher
import io.github.landwarderer.futon.core.prefs.AppSettings
import io.github.landwarderer.futon.core.prefs.SourceSettings
import io.github.landwarderer.futon.search.domain.SearchKind
import io.github.landwarderer.futon.search.domain.SearchV2Helper
import kotlinx.coroutines.test.runTest
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.*
import org.junit.Test
import org.koitharu.kotatsu.parsers.MangaLoaderContext
import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.model.MangaTag
import org.koitharu.kotatsu.parsers.model.ParserMangaSource
import org.mockito.Mockito.CALLS_REAL_METHODS
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock

class OnoCatalogueIntegrationTest {
    private val source = OnoCatalogue.source
    private val approved = OnoCatalogue.editions.single().manga
    private val context = mock(MangaLoaderContext::class.java, CALLS_REAL_METHODS).apply {
        `when`(parsers).thenReturn(CleanContent)
        `when`(getConfig(source)).thenReturn(mock(SourceSettings::class.java))
    }
    private val repositoryFactory = MangaRepository.Factory(
        context,
        mock(MemoryContentCache::class.java),
        mock(MirrorSwitcher::class.java),
    )
    private val search = SearchV2Helper(
        source,
        repositoryFactory,
        mock(MangaDataRepository::class.java),
        mock(AppSettings::class.java).apply { `when`(isNsfwContentDisabled).thenReturn(true) },
    )

    @Test
    fun approvedEditionPassesBrowseLocalSearchAndGlobalSearch() = runTest {
        assertEquals(listOf(source), CleanContent.sources)
        val repo = repositoryFactory.create(source)
        assertEquals(listOf(approved), repo.getList(0, null, null))
        assertEquals(listOf(approved), repo.getList(0, null, MangaListFilter(query = "soeurs gremillet")))
        assertTrue(repo.getList(1, null, null).isEmpty())
        assertEquals(listOf(approved), search("gremillet", SearchKind.SIMPLE)?.manga)
        assertEquals(approved, context.newParserInstance(source).getDetails(approved.copy(chapters = null))
            .copy(chapters = emptyList()))
        assertNull(approved.coverUrl)
    }

    @Test
    fun searchDoesNotReturnUnreviewedWorksFromTheSameProvider() = runTest {
        val query = "Œuvre synthétique inconnue"
        assertTrue(repositoryFactory.create(source).getList(0, null, MangaListFilter(query = query)).isEmpty())
        assertNull(search(query, SearchKind.SIMPLE))
        assertNull(CleanContent.findCataloguePath(source, "/webtoon/fixture"))
    }

    @Test
    fun safeFlagAndCopiedIdentityDoNotApproveInjectedMetadata() = runTest {
        val chapter = MangaChapter(1, "Fixture", 1f, 0, "/fixture", null, 0, null, source)
        val rejected = listOf(
            approved.copy(id = 100L),
            approved.copy(contentRating = null),
            approved.copy(contentRating = ContentRating.ADULT),
            approved.copy(description = null),
            approved.copy(tags = emptySet()),
            approved.copy(tags = setOf(MangaTag("１６＋", "fixture", source))),
            approved.copy(title = "Titre injecté"),
            approved.copy(coverUrl = "https://example.invalid/fixture"),
            approved.copy(publicUrl = "https://example.invalid/fixture"),
            approved.copy(chapters = listOf(chapter)),
            approved.copy(source = AnonymousMangaSource(source.name)),
        )
        val repo = repositoryFactory.create(source)
        for (manga in rejected) {
            assertFalse(CleanContent.allows(manga))
            assertTrue(runCatching { repo.getDetails(manga) }.exceptionOrNull() is RejectedContentException)
        }
        assertTrue(runCatching { repo.getPages(chapter) }.exceptionOrNull() is RejectedContentException)
    }

    @Test
    fun exactPublisherLinkResolvesAndOtherUrlsStayClosed() = runTest {
        val url = approved.publicUrl
        assertEquals(approved, CleanContent.resolveLink(context, url.toHttpUrl()))
        assertEquals(approved, CleanContent.findCataloguePath(source, approved.url))
        for (candidate in listOf(
            "$url?next=fixture",
            "$url/episode-fixture",
            url.replace("https:", "http:"),
            url.replace("www.ono.live", "example.invalid"),
            "https://www.ono.live/webtoon/fixture",
        )) {
            assertNull(CleanContent.resolveLink(context, candidate.toHttpUrl()))
        }
    }

    @Test
    fun clonedSourceAndExtensionRemainUnapproved() {
        val clone = object : ParserMangaSource(source.name, source.title, source.locale, source.contentType, false) {}
        assertEquals(source, clone)
        assertFalse(CleanContent.allowsSource(clone))
        assertTrue(runCatching { context.newParserInstance(clone) }.exceptionOrNull() is RejectedContentException)
        assertFalse(CleanContent.allowsExternalPackage("eu.kanade.tachiyomi.extension.fr.fixture"))
        assertFalse(CleanContent.allowsExternalRepository("https://example.invalid/index.min.json"))
    }
}
