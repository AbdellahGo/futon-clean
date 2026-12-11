package io.github.landwarderer.futon.core.db.migrations

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

class Migration33To34 : Migration(33, 34) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("DROP VIEW IF EXISTS `clean_visible_manga`")
        db.execSQL("ALTER TABLE external_extension_repos ADD COLUMN indexUrl TEXT")
        db.execSQL("ALTER TABLE external_extension_repos ADD COLUMN localIndex TEXT")
    }
}
