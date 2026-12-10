package io.github.landwarderer.futon.core.db.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import io.github.landwarderer.futon.core.content.CLEAN_VISIBLE_IDS

class Migration32To33 : Migration(32, 33) {

    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE VIEW `clean_visible_manga` AS $CLEAN_VISIBLE_IDS")
    }
}
