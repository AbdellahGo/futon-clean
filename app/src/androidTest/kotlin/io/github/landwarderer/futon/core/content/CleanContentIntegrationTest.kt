package io.github.landwarderer.futon.core.content

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModelProvider
import androidx.room.Room
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.testing.HiltAndroidRule
import dagger.hilt.android.testing.HiltAndroidTest
import io.github.landwarderer.futon.backups.data.BackupRepository
import io.github.landwarderer.futon.backups.data.model.HistoryBackup
import io.github.landwarderer.futon.backups.data.model.MangaBackup
import io.github.landwarderer.futon.backups.data.model.VaultSnapshotDocument
import io.github.landwarderer.futon.backups.domain.BackupSection
import io.github.landwarderer.futon.core.cache.MemoryContentCache
import io.github.landwarderer.futon.core.cache.SafeDeferred
import io.github.landwarderer.futon.core.db.MangaDatabase
import io.github.landwarderer.futon.core.db.migrations.Migration32To33
import io.github.landwarderer.futon.core.exceptions.UnsupportedSourceException
import io.github.landwarderer.futon.core.model.AnonymousMangaSource
import io.github.landwarderer.futon.core.nav.AppRouter
import io.github.landwarderer.futon.core.nav.MangaIntent
import io.github.landwarderer.futon.core.nav.ReaderIntent
import io.github.landwarderer.futon.core.parser.MangaDataRepository
import io.github.landwarderer.futon.core.parser.MangaLinkResolver
import io.github.landwarderer.futon.core.parser.MangaRepository
import io.github.landwarderer.futon.core.prefs.AppSettings
import io.github.landwarderer.futon.explore.data.MangaSourcesRepository
import io.github.landwarderer.futon.mihon.MihonExtensionLoader
import io.github.landwarderer.futon.mihon.extensions.install.ExtensionInstallService
import io.github.landwarderer.futon.mihon.extensions.repo.ExternalExtensionRepoRepository
import io.github.landwarderer.futon.mihon.extensions.repo.ExternalExtensionType
import io.github.landwarderer.futon.mihon.extensions.repo.RepoAvailableExtension
import io.github.landwarderer.futon.search.domain.MangaSearchRepository
import io.github.landwarderer.futon.search.domain.SearchKind
import io.github.landwarderer.futon.search.domain.SearchV2Helper
import io.github.landwarderer.futon.search.ui.multi.SearchActivity
import io.github.landwarderer.futon.search.ui.multi.SearchResultsListModel
import io.github.landwarderer.futon.search.ui.multi.SearchViewModel
import io.github.landwarderer.futon.reader.initializeReaderTestWorkManager
import io.github.landwarderer.futon.reader.ui.ReaderActivity
import io.github.landwarderer.futon.reader.ui.ReaderViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.koitharu.kotatsu.parsers.model.ContentRating
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.model.MangaListFilter
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject

@HiltAndroidTest
@RunWith(AndroidJUnit4::class)
class CleanContentIntegrationTest {

    @get:Rule val hilt = HiltAndroidRule(this)
    @Inject @ApplicationContext lateinit var context: Context
    @Inject lateinit var db: MangaDatabase
    @Inject lateinit var data: MangaDataRepository
    @Inject lateinit var backup: BackupRepository
    @Inject lateinit var cache: MemoryContentCache
    @Inject lateinit var factory: MangaRepository.Factory
    @Inject lateinit var globalSearch: SearchV2Helper.Factory
    @Inject lateinit var librarySearch: MangaSearchRepository
    @Inject lateinit var resolver: MangaLinkResolver
    @Inject lateinit var loader: MihonExtensionLoader
    @Inject lateinit var installer: ExtensionInstallService
    @Inject lateinit var repositories: ExternalExtensionRepoRepository
    @Inject lateinit var sources: MangaSourcesRepository
    @Inject lateinit var settings: AppSettings

    private val source = AnonymousMangaSource("mihon:clean-integration-fixture")

    @Before
    fun inject() {
        hilt.inject()
    }

    @Test
    fun globalAndSourceSearchRejectAnUnregisteredSource() = runBlocking(Dispatchers.IO) {
        assertNull(globalSearch.create(source)("Fixture", SearchKind.SIMPLE))
        val repo = factory.create(source)
        assertTrue(repo.getList(0, null, MangaListFilter(query = "Fixture")).isEmpty())
        assertTrue(repo.getList(0, null, null).isEmpty())
        assertEquals(setOf(OnoCatalogue.source, PepperCarrotCatalogue.source), sources.allMangaSources)
        assertTrue(settings.isNsfwContentDisabled)
    }

    @Test
    fun approvedEditionUsesActualSourceSearchDetailsAndExactLink() = runBlocking(Dispatchers.IO) {
        val approved = OnoCatalogue.editions.single().manga
        assertTrue(sources.getEnabledSources().any { it.name == approved.source.name })
        val repo = factory.create(approved.source)
        assertEquals(approved, repo.getList(0, null, MangaListFilter(query = "gremillet")).single())
        assertEquals(approved, globalSearch.create(approved.source)("gremillet", SearchKind.SIMPLE)?.manga?.single())
        assertEquals(approved, resolver.resolve(Uri.parse(approved.publicUrl)))
        assertEquals(approved, data.resolveIntent(MangaIntent.of(approved), withChapters = true))
        val altered = approved.copy(description = null)
        assertNull(data.resolveIntent(MangaIntent.of(altered), withChapters = true))
        val unknownPath = "futon://fixture/manga?source=${approved.source.name}&name=Gremillet&url=%2Fwebtoon%2Ffixture"
        assertTrue(runCatching { resolver.resolve(Uri.parse(unknownPath)) }.exceptionOrNull() is RejectedContentException)
    }

    @Test
    fun nativeFrenchChapterLoadsFromSignedAssets() = runBlocking(Dispatchers.IO) {
        val approved = PepperCarrotCatalogue.manga
        val repo = factory.create(approved.source)
        assertEquals(approved, repo.getDetails(approved.copy(chapters = null)))
        val chapters = repo.getDetails(approved).chapters.orEmpty()
        assertEquals(listOf(1f, 2f, 3f), chapters.map { it.number })
        val pages = chapters.map { repo.getPages(it) }
        assertEquals(listOf(5, 7, 9), pages.map { it.size })
        for (page in pages.flatten()) {
            val image = BundledPageFiles.forReader(context, page)
            val decoded = BitmapFactory.decodeFile(image.path)
            assertTrue(decoded.width > 0 && decoded.height > 0)
            decoded.recycle()
        }
    }

    @Test
    fun nativeReaderOpensChapterFromRealMangaIntent() = runBlocking {
        initializeReaderTestWorkManager(context)
        val approved = PepperCarrotCatalogue.manga
        val intent = ReaderIntent.Builder(context).manga(approved).build().intent
        ActivityScenario.launch<ReaderActivity>(intent).use { scenario ->
            lateinit var model: ReaderViewModel
            scenario.onActivity { model = ViewModelProvider(it)[ReaderViewModel::class.java] }
            val content = withTimeout(20_000) { model.content.first { it.pages.isNotEmpty() } }
            assertEquals(approved.chapters!!.first().id, content.pages.first().chapterId)
        }
    }

    @Test
    fun globalSearchPublishesBundledResultWhenCatalogueReturnsImmediately() = runBlocking {
        initializeReaderTestWorkManager(context)
        val intent = Intent(context, SearchActivity::class.java).putExtra(AppRouter.KEY_QUERY, "Pepper")
        ActivityScenario.launch<SearchActivity>(intent).use { scenario ->
            lateinit var model: SearchViewModel
            scenario.onActivity { model = ViewModelProvider(it)[SearchViewModel::class.java] }
            val approvedId = PepperCarrotCatalogue.manga.id
            val results = withTimeout(20_000) {
                model.list.first { models ->
                    models.filterIsInstance<SearchResultsListModel>().any { group ->
                        group.list.any { it.id == approvedId }
                    }
                }
            }
            assertTrue(results.isNotEmpty())
        }
    }

    @Test
    fun forgedCacheParcelChapterAndLinksCannotOpenTheReader() = runBlocking(Dispatchers.IO) {
        val manga = fixture(601)
        cache.putDetails(source, manga.url, SafeDeferred(CompletableDeferred(Result.success(manga))))
        try {
            assertNull(data.resolveIntent(MangaIntent.of(manga), withChapters = true))
            val idIntent = MangaIntent(Intent().putExtra(AppRouter.KEY_ID, manga.id))
            assertNull(data.resolveIntent(idIntent, withChapters = true))
            assertTrue(runCatching {
                resolver.resolve(Uri.parse("futon://fixture/manga?id=${manga.id}"))
            }.exceptionOrNull() is RejectedContentException)
            assertTrue(runCatching {
                resolver.resolve(Uri.parse(manga.publicUrl))
            }.exceptionOrNull() is RejectedContentException)
            val chapter = MangaChapter(1, "Fixture", 1f, 0, "/chapter", null, 0, null, source)
            assertTrue(runCatching { factory.create(source).getDetails(manga) }
                .exceptionOrNull() is UnsupportedSourceException)
            assertTrue(runCatching { factory.create(source).getPages(chapter) }
                .exceptionOrNull() is UnsupportedSourceException)
        } finally {
            cache.clear(source)
        }
    }

    @Test
    fun restoredRecordsStayInBackupAndOutOfHistoryAndSearch() = runBlocking(Dispatchers.IO) {
        val native = fixture(602).toHistoryBackup()
        val vault = fixture(603).toHistoryBackup()
        ZipInputStream(historyZip(native).inputStream()).use {
            backup.restoreBackup(it, setOf(BackupSection.HISTORY), progress = null, isMerge = true)
        }
        backup.restoreVaultSnapshotBytes(
            Json.encodeToString(VaultSnapshotDocument(history = listOf(vault))).encodeToByteArray(),
        )
        for (id in listOf(native.mangaId, vault.mangaId)) {
            assertTrue(db.getHistoryDao().findAllIncludingDeleted().any { it.manga.id == id })
            assertNull(data.findMangaById(id, withChapters = true))
        }
        assertTrue(db.getHistoryDao().observeAll().first().none { it.manga.id in setOf(602L, 603L) })
        assertTrue(librarySearch.getMangaSuggestion("Clean fixture", 10, null).isEmpty())
        val exported = Json.decodeFromString<VaultSnapshotDocument>(backup.exportVaultSnapshotBytes().decodeToString())
        assertTrue(exported.history.map { it.mangaId }.containsAll(listOf(602L, 603L)))
    }

    @Test
    fun migrationHidesExistingHistoryWithoutDeletingIt() = runBlocking(Dispatchers.IO) {
        val name = "clean-migration-fixture-${System.nanoTime()}.db"
        val item = fixture(604).toHistoryBackup()
        try {
            val previous = Room.databaseBuilder(context, MangaDatabase::class.java, name).build()
            try {
                previous.getMangaDao().upsert(item.manga.toEntity(), emptyList())
                previous.getHistoryDao().upsert(item.toEntity())
            } finally {
                previous.close()
            }
            // Version 32 has the identical tables. Its schema has no Clean visibility view.
            context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null).use { previous ->
                previous.execSQL("DROP VIEW clean_visible_manga")
                previous.version = 32
            }
            val migrated = Room.databaseBuilder(context, MangaDatabase::class.java, name)
                .addMigrations(Migration32To33())
                .build()
            try {
                assertNull(migrated.getMangaDao().find(item.mangaId))
                assertTrue(migrated.getHistoryDao().observeAll().first().isEmpty())
                assertEquals(item.mangaId, migrated.getHistoryDao().findAllIncludingDeleted().single().manga.id)
            } finally {
                migrated.close()
            }
        } finally {
            context.deleteDatabase(name)
        }
    }

    @Test
    fun rejectsExternalPackageAndRepositoryBeforeLoadingOrDownloading() = runBlocking(Dispatchers.IO) {
        val pkg = "eu.kanade.tachiyomi.extension.fr.cleanfixture"
        val url = "https://example.invalid"
        assertNull(loader.loadExtension(context, pkg))
        assertNull(loader.loadExtension(context, context.packageName))
        assertTrue(loader.loadExtensions(context).isEmpty())
        assertTrue(sources.getExternalSources().isEmpty())
        assertEquals(
            ExternalExtensionRepoRepository.AddRepoResult.InvalidUrl,
            repositories.addRepo(ExternalExtensionType.MIHON, "$url/index.min.json"),
        )
        assertNull(installer.createInstallIntent(
            RepoAvailableExtension(
                type = ExternalExtensionType.MIHON,
                name = "Fixture", pkgName = pkg, versionName = "1.4.0", versionCode = 1,
                libVersion = 1.4, lang = "fr", isNsfw = false, sourceNames = listOf("Fixture A", "Fixture B"),
                apkName = "fixture.apk", iconUrl = "", repoUrl = url, repoName = "Fixture",
                signatureHash = "", isCompatible = true,
            ),
        ))
    }

    private fun fixture(id: Long) = Manga(
        id = id, title = "Clean fixture $id", altTitles = emptySet(), url = "/fixture/$id",
        publicUrl = "https://example.invalid/fixture/$id", rating = 0f, contentRating = ContentRating.SAFE,
        coverUrl = "https://example.invalid/cover/$id", tags = emptySet(), state = null, authors = emptySet(),
        source = source,
    )

    private fun Manga.toHistoryBackup() = HistoryBackup(
        mangaId = id, createdAt = 1, updatedAt = 1, chapterId = 1, page = 0, scroll = 0f,
        manga = MangaBackup(
            id = id, title = title, url = url, publicUrl = publicUrl, coverUrl = coverUrl.orEmpty(),
            source = source.name, contentRating = "SAFE",
        ),
    )

    private fun historyZip(item: HistoryBackup): ByteArray = ByteArrayOutputStream().use { output ->
        ZipOutputStream(output).use { zip ->
            zip.putNextEntry(ZipEntry(BackupSection.HISTORY.entryName))
            zip.write(Json.encodeToString(listOf(item)).encodeToByteArray())
            zip.closeEntry()
        }
        output.toByteArray()
    }
}
