package com.antor.boipodo.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration

@Database(entities = [BookEntity::class], version = 1, exportSchema = true)
abstract class AppDatabase : RoomDatabase() {
    abstract fun bookDao(): BookDao

    companion object {
        /**
         * ভবিষ্যতে Database বদলালে version বাড়িয়ে এখানে Migration যোগ করুন।
         * কখনো fallbackToDestructiveMigration() ব্যবহার করবেন না — তাহলে ব্যবহারকারীর Data হারাবে।
         */
        private val MIGRATIONS: Array<Migration> = arrayOf()

        @Volatile private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext, AppDatabase::class.java, "boipodo.db"
            ).addMigrations(*MIGRATIONS).build().also { instance = it }
        }
    }
}
