package com.grabbit.di

import android.content.Context
import androidx.room.Room
import com.grabbit.core.Cache
import com.grabbit.data.db.AppDatabase
import com.grabbit.data.db.HistoryDao
import com.grabbit.data.db.Migrations
import com.grabbit.data.newpipe.newPipeOkHttpClient
import com.grabbit.data.update.AndroidApkInstaller
import com.grabbit.data.update.AppUpdateSource
import com.grabbit.data.update.GitHubReleasesUpdateSource
import com.grabbit.data.update.UpdateInstaller
import com.grabbit.data.ytdlp.FetchCacheDao
import com.grabbit.data.ytdlp.FetchCacheDatabase
import com.grabbit.data.ytdlp.FetchMemoryCache
import com.grabbit.data.ytdlp.InfoCacheStore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import java.io.File
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideDatabase(
        @ApplicationContext context: Context,
    ): AppDatabase =
        Room
            .databaseBuilder(context, AppDatabase::class.java, "grabbit.db")
            .apply { Migrations.ALL.forEach { migration -> addMigrations(migration) } }
            .build()

    @Provides
    fun provideHistoryDao(database: AppDatabase): HistoryDao = database.historyDao()

    @Provides
    @Singleton
    fun provideFetchMemoryCache(): FetchMemoryCache = FetchMemoryCache()

    /** One OkHttp client for NewPipe, search HTTP and oEmbed: shared pool, HTTP/2, one TLS setup per host. */
    @Provides
    @Singleton
    fun provideHttpClient(): OkHttpClient = newPipeOkHttpClient()

    @Provides
    @Singleton
    fun provideFetchCacheDatabase(
        @ApplicationContext context: Context,
    ): FetchCacheDatabase =
        Room
            .databaseBuilder(context.applicationContext, FetchCacheDatabase::class.java, "fetch_cache.db")
            .apply { Migrations.CACHE.forEach { migration -> addMigrations(migration) } }
            .build()

    @Provides
    fun provideFetchCacheDao(database: FetchCacheDatabase): FetchCacheDao = database.fetchCacheDao()

    @Provides
    @Singleton
    fun provideAppUpdateSource(): AppUpdateSource = GitHubReleasesUpdateSource()

    @Provides
    @Singleton
    fun provideUpdateInstaller(
        @ApplicationContext context: Context,
    ): UpdateInstaller = AndroidApkInstaller(context)

    @Provides
    @Singleton
    fun provideInfoCacheStore(
        @ApplicationContext context: Context,
    ): InfoCacheStore =
        InfoCacheStore(
            root = File(context.cacheDir, Cache.INFO_DIR),
            ttlMs = Cache.INFO_JSON_TTL.inWholeMilliseconds,
            retentionMs = Cache.INFO_JSON_RETENTION.inWholeMilliseconds,
        )
}
