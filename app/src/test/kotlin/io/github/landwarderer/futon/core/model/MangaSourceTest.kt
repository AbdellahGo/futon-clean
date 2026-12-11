package io.github.landwarderer.futon.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import io.github.landwarderer.futon.core.parser.EmptyParsersBundle
import io.github.landwarderer.futon.core.parser.external.ExternalMangaSource
import io.github.landwarderer.futon.novel.data.source.NovelParserSource

class MangaSourceTest {
    @Test
    fun builtInSourcesAreAbsentAndExternalIdentifiersStillResolve() {
        assertTrue(EmptyParsersBundle.sources.isEmpty())
        assertTrue(NovelParserSource.entries.isEmpty())
        assertEquals(UnknownMangaSource, MangaSource("MANGADEX"))
        assertEquals(LocalMangaSource, MangaSource(LocalMangaSource.name))
        assertEquals(LocalNovelSource, MangaSource(LocalNovelSource.name))
        assertTrue(MangaSource("mihon:123") is AnonymousMangaSource)
        assertTrue(MangaSource("content:fixture.extension/fixture.authority") is ExternalMangaSource)
    }
}
