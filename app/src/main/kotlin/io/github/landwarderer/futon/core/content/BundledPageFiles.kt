package io.github.landwarderer.futon.core.content

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import org.koitharu.kotatsu.parsers.model.MangaPage
import io.github.landwarderer.futon.BuildConfig
import java.io.File

internal object BundledPageFiles {

    suspend fun forReader(context: Context, page: MangaPage): File = runInterruptible(Dispatchers.IO) {
        val asset = PepperCarrotCatalogue.pageAsset(page)
        val directory = File(context.cacheDir, "clean-pages-${BuildConfig.VERSION_CODE}")
        check(directory.isDirectory || directory.mkdirs() || directory.isDirectory)
        val target = File(directory, asset.substringAfterLast('/'))
        if (target.isFile && target.length() > 0) return@runInterruptible target
        val staged = File.createTempFile("page-", ".tmp", directory)
        try {
            copyAsset(context, asset, staged)
            check(staged.renameTo(target) || (target.isFile && target.length() > 0))
            target
        } finally {
            staged.delete()
        }
    }

    suspend fun copyForDownload(context: Context, page: MangaPage, destination: File) =
        runInterruptible(Dispatchers.IO) {
            copyAsset(context, PepperCarrotCatalogue.pageAsset(page), destination)
        }

    private fun copyAsset(context: Context, asset: String, destination: File) {
        context.assets.open(asset).use { input ->
            destination.outputStream().use { output -> input.copyTo(output) }
        }
    }
}
