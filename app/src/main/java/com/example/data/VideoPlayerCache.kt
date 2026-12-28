package com.example.data

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.LeastRecentlyUsedCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient
import okhttp3.Protocol
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Shared Instagram Reels-style ExoPlayer + SimpleCache engine:
 * - 256 MB LRU disk cache for instant replays and smooth swiping
 * - Shared OkHttp connection pool (HTTP/2 + redirects) for fast Google Drive progressive streaming
 * - Aggressive fast-start buffer tuning (starts playback in < 1s with large background buffer)
 * - Pre-caches the head (first 2.5 MB) of upcoming Shorts videos before the user swipes to them
 */
@OptIn(UnstableApi::class)
object VideoPlayerCache {
    private const val MAX_CACHE_BYTES = 512L * 1024L * 1024L // 512 MB LRU video cache
    private const val PRELOAD_BYTES = 4_194_304L // 4 MB head preload for instant start

    @Volatile
    private var cacheInstance: SimpleCache? = null

    @Volatile
    private var okHttpInstance: OkHttpClient? = null

    fun getOkHttpClient(): OkHttpClient {
        return okHttpInstance ?: synchronized(this) {
            okHttpInstance ?: OkHttpClient.Builder()
                .followRedirects(true)
                .followSslRedirects(true)
                .retryOnConnectionFailure(true)
                .protocols(listOf(Protocol.HTTP_2, Protocol.HTTP_1_1))
                .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(120, TimeUnit.SECONDS)
                .build()
                .also { okHttpInstance = it }
        }
    }

    fun getCache(context: Context): SimpleCache {
        return cacheInstance ?: synchronized(this) {
            cacheInstance ?: run {
                val appCtx = context.applicationContext
                val dir = File(appCtx.cacheDir, "reels_exo_cache").apply { mkdirs() }
                val evictor = LeastRecentlyUsedCacheEvictor(MAX_CACHE_BYTES)
                val dbProvider = StandaloneDatabaseProvider(appCtx)
                SimpleCache(dir, evictor, dbProvider)
            }.also { cacheInstance = it }
        }
    }

    fun buildCacheDataSourceFactory(context: Context): CacheDataSource.Factory {
        val appCtx = context.applicationContext
        val okHttpFactory = OkHttpDataSource.Factory(getOkHttpClient())
            .setUserAgent("ChempionMen/1.0 (Android; ExoPlayer)")
        val upstreamFactory = DefaultDataSource.Factory(appCtx, okHttpFactory)
        return CacheDataSource.Factory()
            .setCache(getCache(appCtx))
            .setUpstreamDataSourceFactory(upstreamFactory)
            .setFlags(CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR)
    }

    /**
     * Creates a tuned ExoPlayer configured for instant start and stutter-free looping/streaming.
     */
    fun buildExoPlayer(
        context: Context,
        repeatOne: Boolean,
        fastStart: Boolean = true
    ): ExoPlayer {
        val appCtx = context.applicationContext
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                /* minBufferMs = */ if (fastStart) 6_000 else 12_000,
                /* maxBufferMs = */ if (fastStart) 45_000 else 90_000,
                /* bufferForPlaybackMs = */ if (fastStart) 500 else 800,
                /* bufferForPlaybackAfterRebufferMs = */ if (fastStart) 1_500 else 2_500
            )
            .setBackBuffer(5_000, true)
            .setPrioritizeTimeOverSizeThresholds(true)
            .build()

        val mediaSourceFactory = DefaultMediaSourceFactory(buildCacheDataSourceFactory(appCtx))
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
            .build()

        return ExoPlayer.Builder(appCtx)
            .setMediaSourceFactory(mediaSourceFactory)
            .setLoadControl(loadControl)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                repeatMode = if (repeatOne) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
            }
    }

    /**
     * Background-caches the first ~2.5 MB of [url] into [SimpleCache] so swiping to it starts immediately.
     */
    suspend fun preloadVideoHead(context: Context, url: String) = withContext(Dispatchers.IO) {
        if (url.isBlank() || !url.startsWith("https://")) return@withContext
        runCatching {
            val cache = getCache(context)
            val dataSpec = DataSpec.Builder()
                .setUri(Uri.parse(url))
                .setPosition(0L)
                .setLength(PRELOAD_BYTES)
                .build()
            val cachedBytes = cache.getCachedBytes(url, 0L, PRELOAD_BYTES)
            if (cachedBytes >= PRELOAD_BYTES / 2) return@withContext

            val dataSource = buildCacheDataSourceFactory(context).createDataSource()
            val writer = CacheWriter(dataSource, dataSpec, ByteArray(64 * 1024), null)
            writer.cache()
        }
    }
}
