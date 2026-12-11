package io.github.landwarderer.futon.core.model

import io.github.landwarderer.futon.core.content.CleanContent
import io.github.landwarderer.futon.core.content.OnoCatalogue
import io.github.landwarderer.futon.core.content.PepperCarrotCatalogue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MangaSourceTest {

    @Test
    fun legacySourcesStayUnregisteredWhenOnoIsBuiltIn() {
        assertEquals(listOf(OnoCatalogue.source, PepperCarrotCatalogue.source), CleanContent.sources)
        assertTrue(CleanContent.allowsSource(MangaSource("ONO_FR_CURATED")))
        assertEquals(UnknownMangaSource, MangaSource("MANGADEX"))
        assertEquals(UnknownMangaSource, MangaSource("ROYALROAD"))
        assertEquals(UnknownMangaSource, MangaSource("content:fixture.extension/fixture.authority"))
        assertEquals(UnknownMangaSource, MangaSource(null))
        assertEquals(LocalMangaSource, MangaSource(LocalMangaSource.name))
        assertEquals(LocalNovelSource, MangaSource(LocalNovelSource.name))
        assertFalse(CleanContent.allowsSource(LocalMangaSource))
        assertFalse(CleanContent.allowsSource(MangaSource("mihon:123", "Fixture")))
    }
}
