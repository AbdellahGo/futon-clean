package io.github.landwarderer.futon.core.parser

import android.util.Log
import androidx.collection.MutableLongSet
import coil3.request.CachePolicy
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainCoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.currentCoroutineContext
import io.github.landwarderer.futon.BuildConfig
import io.github.landwarderer.futon.core.cache.MemoryContentCache
import io.github.landwarderer.futon.core.cache.SafeDeferred
import io.github.landwarderer.futon.core.content.CleanContent
import io.github.landwarderer.futon.core.content.RejectedContentException
import io.github.landwarderer.futon.core.util.MultiMutex
import io.github.landwarderer.futon.core.util.ext.processLifecycleScope
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.MangaChapter
import org.koitharu.kotatsu.parsers.model.MangaPage
import org.koitharu.kotatsu.parsers.util.runCatchingCancellable

abstract class CachingMangaRepository(
	private val cache: MemoryContentCache,
) : MangaRepository {

	private val detailsMutex = MultiMutex<Long>()
	private val relatedMangaMutex = MultiMutex<Long>()
	private val pagesMutex = MultiMutex<Long>()

	final override suspend fun getDetails(manga: Manga): Manga = getDetails(manga, CachePolicy.ENABLED)

	final override suspend fun getPages(chapter: MangaChapter): List<MangaPage> {
		if (!CleanContent.allowsChapterAccess(source) || chapter.source !== source) throw RejectedContentException()
		if (CleanContent.isBundledSource(source)) {
			return getPagesImpl(chapter)
		}
		return pagesMutex.withLock(chapter.id) {
			cache.getPages(source, chapter.url)?.let { return it }
			val pages = asyncSafe {
				getPagesImpl(chapter).distinctById()
			}
			cache.putPages(source, chapter.url, pages)
			pages
		}.await()
	}

	final override suspend fun getRelated(seed: Manga): List<Manga> = relatedMangaMutex.withLock(seed.id) {
		CleanContent.requireAllowed(seed)
		cache.getRelatedManga(source, seed.url)?.let { return it.filter(CleanContent::allows) }
		val related = asyncSafe {
			getRelatedMangaImpl(seed).filter { it.id != seed.id && CleanContent.allows(it) }
		}
		cache.putRelatedManga(source, seed.url, related)
		related
	}.await()

	suspend fun getDetails(manga: Manga, cachePolicy: CachePolicy): Manga {
		if (!CleanContent.allowsSource(source) || manga.source != source) throw RejectedContentException()
		if (CleanContent.isWebsiteOnly(source) || CleanContent.isBundledSource(source)) {
			return CleanContent.requireAllowed(manga)
		}
		return detailsMutex.withLock(manga.id) {
			if (cachePolicy.readEnabled) {
				cache.getDetails(source, manga.url)?.takeIf(CleanContent::allows)?.let { return it }
			}
			val details = asyncSafe {
				CleanContent.requireAllowed(getDetailsImpl(manga))
			}
			if (cachePolicy.writeEnabled) {
				cache.putDetails(source, manga.url, details)
			}
			details
		}.await()
	}

	suspend fun peekDetails(manga: Manga): Manga? {
		if (CleanContent.isBundledSource(source)) {
			return manga.takeIf(CleanContent::allows)?.let(CleanContent::requireAllowed)
		}
		return cache.getDetails(source, manga.url)?.takeIf(CleanContent::allows)
	}

	fun invalidateCache() {
		cache.clear(source)
	}

	protected abstract suspend fun getDetailsImpl(manga: Manga): Manga

	protected abstract suspend fun getRelatedMangaImpl(seed: Manga): List<Manga>

	protected abstract suspend fun getPagesImpl(chapter: MangaChapter): List<MangaPage>

	private suspend fun <T> asyncSafe(block: suspend CoroutineScope.() -> T): SafeDeferred<T> {
		var dispatcher = currentCoroutineContext()[CoroutineDispatcher.Key]
		if (dispatcher == null || dispatcher is MainCoroutineDispatcher) {
			dispatcher = Dispatchers.IO
		}
		return SafeDeferred(
			processLifecycleScope.async(dispatcher) {
				runCatchingCancellable { block() }
			},
		)
	}

	private fun List<MangaPage>.distinctById(): List<MangaPage> {
		if (isEmpty()) {
			return emptyList()
		}
		val result = ArrayList<MangaPage>(size)
		val set = MutableLongSet(size)
		for (page in this) {
			if (set.add(page.id)) {
				result.add(page)
			} else if (BuildConfig.DEBUG) {
				Log.w(null, "Duplicate page: $page")
			}
		}
		return result
	}
}
