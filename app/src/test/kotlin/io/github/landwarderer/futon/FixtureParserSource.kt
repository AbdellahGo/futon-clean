package io.github.landwarderer.futon

import org.koitharu.kotatsu.parsers.model.ContentType
import org.koitharu.kotatsu.parsers.model.ParserMangaSource

val fixtureParserSources: List<ParserMangaSource> = listOf(
    FixtureParserSource("FIXTURE_EN", "en", ContentType.MANGA),
    FixtureParserSource("FIXTURE_FR", "fr", ContentType.MANGA),
    FixtureParserSource("FIXTURE_ALL", "", ContentType.MANGA),
    FixtureParserSource("FIXTURE_MANHWA", "en", ContentType.MANHWA),
)

private class FixtureParserSource(name: String, locale: String, type: ContentType) :
    ParserMangaSource(name, name, locale, type, false)
