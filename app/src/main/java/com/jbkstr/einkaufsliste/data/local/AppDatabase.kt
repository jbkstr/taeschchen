package com.jbkstr.einkaufsliste.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        ShoppingListEntity::class,
        ShoppingItemEntity::class,
        CatalogItemEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun shoppingDao(): ShoppingDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE shopping_items ADD COLUMN isByWeight INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE catalog_items ADD COLUMN lastIsByWeight INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE catalog_items ADD COLUMN purchaseCount INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE shopping_items ADD COLUMN sortOrder REAL NOT NULL DEFAULT 0.0"
                )
                db.execSQL(
                    "ALTER TABLE shopping_items ADD COLUMN hasPreferredPosition INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE catalog_items ADD COLUMN preferredPosition REAL"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "einkaufsliste.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
