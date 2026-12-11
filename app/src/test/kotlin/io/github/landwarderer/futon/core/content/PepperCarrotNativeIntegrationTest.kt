package io.github.landwarderer.futon.core.content

import android.content.Context
import android.content.res.AssetManager
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.koitharu.kotatsu.parsers.MangaLoaderContext
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable
import org.mockito.Mockito.CALLS_REAL_METHODS
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import io.github.landwarderer.futon.core.cache.MemoryContentCache
import io.github.landwarderer.futon.core.parser.MangaDataRepository
import io.github.landwarderer.futon.core.parser.MangaRepository
import io.github.landwarderer.futon.core.parser.MirrorSwitcher
import io.github.landwarderer.futon.core.prefs.AppSettings
import io.github.landwarderer.futon.core.prefs.SourceSettings
import io.github.landwarderer.futon.search.domain.SearchKind
import io.github.landwarderer.futon.search.domain.SearchV2Helper
import java.io.File

class PepperCarrotNativeIntegrationTest {

    @get:Rule val folder = TemporaryFolder()
    private val source = PepperCarrotCatalogue.source
    private val manga = PepperCarrotCatalogue.manga
    private val assetsDirectory = File("src/main/assets").takeIf(File::isDirectory) ?: File("app/src/main/assets")
    private val loader = mock(MangaLoaderContext::class.java, CALLS_REAL_METHODS).apply {
        `when`(parsers).thenReturn(CleanContent)
        `when`(getConfig(source)).thenReturn(mock(SourceSettings::class.java))
    }
    private val factory = MangaRepository.Factory(
        loader,
        mock(MemoryContentCache::class.java),
        mock(MirrorSwitcher::class.java),
    )
    private val repo = factory.create(source)

    @Test
    fun sourceAndGlobalSearchReturnReviewedFrenchEdition() = runTest {
        assertEquals(listOf(manga), repo.getList(0, null, null))
        assertEquals(listOf(manga), repo.getList(0, null, MangaListFilter(query = "pepper et carrot")))
        val global = SearchV2Helper(source, factory, mock(MangaDataRepository::class.java), mock(AppSettings::class.java))
        assertEquals(listOf(manga), global("Pepper", SearchKind.SIMPLE)?.manga)
        assertNull(global("Œuvre synthétique inconnue", SearchKind.SIMPLE))
        assertEquals(manga, repo.getDetails(manga.copy(chapters = null)))
    }

    @Test
    fun chapterIndexReturnsAllPackagedPagesAndReaderCopiesThemOffline() = runTest {
        val chapters = repo.getDetails(manga).chapters.orEmpty()
        assertEquals(listOf(1f, 2f, 3f), chapters.map { it.number })
        val context = mock(Context::class.java)
        val assets = mock(AssetManager::class.java)
        `when`(context.assets).thenReturn(assets)
        `when`(context.cacheDir).thenReturn(folder.newFolder())
        val pages = chapters.map { repo.getPages(it) }
        assertEquals(listOf(5, 7, 9), pages.map { it.size })
        for (page in pages.flatten()) {
            val path = PepperCarrotCatalogue.pageAsset(page)
            val original = File(assetsDirectory, path)
            `when`(assets.open(path)).thenAnswer { original.inputStream() }
            assertEquals(page.url, repo.getPageUrl(page))
            val readerFile = BundledPageFiles.forReader(context, page)
            assertArrayEquals(original.readBytes(), readerFile.readBytes())
        }
    }

    @Test
    fun offlineExportInputCopiesPublisherBytesUnchanged() = runTest {
        val page = repo.getPages(manga.chapters!!.first()).first()
        val path = PepperCarrotCatalogue.pageAsset(page)
        val original = File(assetsDirectory, path)
        val context = mock(Context::class.java)
        val assets = mock(AssetManager::class.java)
        `when`(context.assets).thenReturn(assets)
        `when`(assets.open(path)).thenAnswer { original.inputStream() }
        val exported = folder.newFile()
        BundledPageFiles.copyForDownload(context, page, exported)
        assertArrayEquals(original.readBytes(), exported.readBytes())
    }

    @Test
    fun forgedEditionChaptersPagesAndRepositoryCannotUseNativeAccess() = runTest {
        val chapter = manga.chapters!!.first()
        val page = repo.getPages(chapter).first()
        assertFalse(CleanContent.allows(manga.copy(description = null)))
        assertFalse(CleanContent.allows(manga.copy(chapters = listOf(chapter.copy(url = "/fixture")))))
        assertTrue(runCatchingCancellable { repo.getPages(chapter.copy(url = "/fixture")) }
            .exceptionOrNull() is RejectedContentException)
        assertTrue(runCatchingCancellable { repo.getPageUrl(page.copy(url = "https://example.invalid/fixture")) }
            .exceptionOrNull() is RejectedContentException)
        assertTrue(runCatchingCancellable { repo.getPageUrl(page.copy(id = 1L)) }
            .exceptionOrNull() is RejectedContentException)
        assertFalse(CleanContent.allowsExternalRepository("https://example.invalid/index.min.json"))
    }
}
