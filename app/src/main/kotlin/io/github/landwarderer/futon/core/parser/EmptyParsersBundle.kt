package io.github.landwarderer.futon.core.parser

import okhttp3.HttpUrl
import org.koitharu.kotatsu.parsers.MangaLoaderContext
import org.koitharu.kotatsu.parsers.MangaParser
import org.koitharu.kotatsu.parsers.ParsersApi
import org.koitharu.kotatsu.parsers.ParsersBundle
import org.koitharu.kotatsu.parsers.model.Manga
import org.koitharu.kotatsu.parsers.model.ParserMangaSource

internal object EmptyParsersBundle : ParsersBundle {
    override val apiVersion = ParsersApi.VERSION
    override val version = 0L
    override val revision = "empty"
    override val sources: List<ParserMangaSource> = emptyList()

    override fun findSource(name: String): ParserMangaSource? = null

    override fun newParser(source: ParserMangaSource, context: MangaLoaderContext): MangaParser =
        throw UnsupportedOperationException("No built-in parsers are bundled")

    override suspend fun resolveLink(context: MangaLoaderContext, link: HttpUrl): Manga? = null
}
