package com.githubmanager.shahid.app.core.storage

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CachedRepoEntity::class,
        CachedFileEntity::class,
        PendingOperationEntity::class,
        BuildHistoryEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun repoDao(): RepoDao
    abstract fun fileCacheDao(): FileCacheDao
    abstract fun pendingOperationDao(): PendingOperationDao
    abstract fun buildHistoryDao(): BuildHistoryDao

    companion object {
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "github_manager_pro.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}
