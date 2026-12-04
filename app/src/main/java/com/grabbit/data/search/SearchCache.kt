package com.grabbit.data.search

import com.grabbit.core.Cache
import com.grabbit.core.MediaPlatform
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Finished search result lists, so repeating a query renders instantly.
 *
 * Access-ordered LRU with a TTL; memory only, same shape as the fetch cache.
 */
@Singleton
class SearchCache
    internal constructor(
        private val maxSize: Int,
        private val ttlMs: Long,
        private val clock: () -> Long,
    ) {
        private data class Entry(
            val results: List<MediaSearchResult>,
            val savedAtMs: Long,
        )

        // accessOrder = true makes the map iterate from the least recently used entry.
        private val cache = LinkedHashMap<String, Entry>(maxSize, LOAD_FACTOR, true)

        @Inject
        constructor() : this(
            maxSize = Cache.SEARCH_MEMORY_ENTRIES,
            ttlMs = Cache.SEARCH_TTL.inWholeMilliseconds,
            clock = System::currentTimeMillis,
        )

        fun get(key: String): List<MediaSearchResult>? =
            synchronized(cache) {
                val entry = cache[key] ?: return null
                if (clock() - entry.savedAtMs > ttlMs) {
                    cache.remove(key)
                    return null
                }
                entry.results
            }

        fun put(
            key: String,
            results: List<MediaSearchResult>,
        ) {
            if (results.isEmpty()) return
            synchronized(cache) {
                cache[key] = Entry(results, clock())
                while (cache.size > maxSize) {
                    val eldest = cache.keys.firstOrNull() ?: break
                    cache.remove(eldest)
                }
            }
        }

        fun clear() {
            synchronized(cache) { cache.clear() }
        }

        companion object {
            private const val LOAD_FACTOR = 0.75f

            fun key(
                platform: MediaPlatform,
                query: String,
                limit: Int,
            ): String = "${platform.name}|$limit|${query.trim().lowercase()}"
        }
    }
