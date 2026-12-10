package io.github.landwarderer.futon.core.content

import androidx.room.ColumnInfo
import androidx.room.DatabaseView

// Persisted rows lack authenticated age and metadata evidence. Retain them for backup and sync.
// A reviewed source must introduce a trusted persistence mechanism before any row can be visible.
internal const val CLEAN_VISIBLE_IDS = "SELECT manga_id FROM manga WHERE 0"
internal const val CLEAN_VISIBLE_ID_QUERY = "SELECT manga_id FROM clean_visible_manga"

@DatabaseView(value = CLEAN_VISIBLE_IDS, viewName = "clean_visible_manga")
data class VisibleManga(@ColumnInfo(name = "manga_id") val id: Long)
