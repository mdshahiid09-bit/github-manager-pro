package com.githubmanager.shahid.app.core.storage

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RepoDao {
    @Query("SELECT * FROM cached_repos WHERE accountId = :accountId ORDER BY isFavorite DESC, updatedAt DESC")
    fun observeRepos(accountId: Long): Flow<List<CachedRepoEntity>>

    @Query("SELECT * FROM cached_repos WHERE accountId = :accountId AND fullName = :fullName LIMIT 1")
    suspend fun getRepo(accountId: Long, fullName: String): CachedRepoEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(repos: List<CachedRepoEntity>)

    @Query("UPDATE cached_repos SET isFavorite = :favorite WHERE id = :repoId")
    suspend fun setFavorite(repoId: Long, favorite: Boolean)

    @Query("DELETE FROM cached_repos WHERE accountId = :accountId AND fullName = :fullName")
    suspend fun deleteRepo(accountId: Long, fullName: String)

    @Query("DELETE FROM cached_repos")
    suspend fun clearAll()
}

@Dao
interface FileCacheDao {
    @Query("SELECT * FROM cached_files WHERE repoFullName = :repoFullName AND branch = :branch AND path = :path LIMIT 1")
    suspend fun getFile(repoFullName: String, branch: String, path: String): CachedFileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(file: CachedFileEntity)

    @Query("DELETE FROM cached_files")
    suspend fun clearAll()
}

@Dao
interface PendingOperationDao {
    @Query("SELECT * FROM pending_operations ORDER BY createdAtMillis ASC")
    fun observeAll(): Flow<List<PendingOperationEntity>>

    @Query("SELECT * FROM pending_operations ORDER BY createdAtMillis ASC")
    suspend fun getAllOnce(): List<PendingOperationEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(op: PendingOperationEntity): Long

    @Query("UPDATE pending_operations SET retryCount = retryCount + 1, lastError = :error WHERE id = :id")
    suspend fun recordFailure(id: Long, error: String)

    @Query("DELETE FROM pending_operations WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM pending_operations")
    suspend fun clearAll()
}

@Dao
interface BuildHistoryDao {
    @Query("SELECT * FROM build_history WHERE accountId = :accountId ORDER BY updatedAt DESC LIMIT 50")
    fun observeRecent(accountId: Long): Flow<List<BuildHistoryEntity>>

    @Query("SELECT * FROM build_history WHERE accountId = :accountId ORDER BY updatedAt DESC LIMIT 1")
    fun observeLatest(accountId: Long): Flow<BuildHistoryEntity?>

    @Query("SELECT * FROM build_history WHERE runId = :runId LIMIT 1")
    suspend fun getByRunId(runId: Long): BuildHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: BuildHistoryEntity)

    @Query("DELETE FROM build_history")
    suspend fun clearAll()
}
