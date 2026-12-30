package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Lightweight local store for liked books, keyed per userId so likes
 * stay strictly scoped to the signed-in account and update instantly
 * across Books, Book Detail, and Profile's Liked Items screens.
 */
object BookLikesStore {
    private const val PREFS_NAME = "chempion_book_likes"
    private const val KEY_PREFIX = "liked_books_"

    private val _likesByUser = MutableStateFlow<Map<String, Set<String>>>(emptyMap())
    val likesByUser: StateFlow<Map<String, Set<String>>> = _likesByUser.asStateFlow()

    private fun prefKey(userId: String): String =
        KEY_PREFIX + userId.trim().ifBlank { "default" }

    fun ensureLoaded(context: Context, userId: String) {
        val uid = userId.trim().ifBlank { "default" }
        if (_likesByUser.value.containsKey(uid)) return
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getStringSet(prefKey(uid), emptySet())?.toSet().orEmpty()
        _likesByUser.update { it + (uid to saved) }
    }

    fun isLiked(userId: String, bookId: String): Boolean {
        val uid = userId.trim().ifBlank { "default" }
        return _likesByUser.value[uid]?.contains(bookId) == true
    }

    fun likedIdsFor(userId: String): Set<String> {
        val uid = userId.trim().ifBlank { "default" }
        return _likesByUser.value[uid].orEmpty()
    }

    fun toggle(context: Context, userId: String, bookId: String) {
        val uid = userId.trim().ifBlank { "default" }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = _likesByUser.value[uid]
            ?: prefs.getStringSet(prefKey(uid), emptySet())?.toSet().orEmpty()
        val next = if (current.contains(bookId)) current - bookId else current + bookId
        prefs.edit().putStringSet(prefKey(uid), next).apply()
        _likesByUser.update { it + (uid to next) }
    }

    fun unlike(context: Context, userId: String, bookId: String) {
        val uid = userId.trim().ifBlank { "default" }
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val current = _likesByUser.value[uid]
            ?: prefs.getStringSet(prefKey(uid), emptySet())?.toSet().orEmpty()
        if (!current.contains(bookId)) return
        val next = current - bookId
        prefs.edit().putStringSet(prefKey(uid), next).apply()
        _likesByUser.update { it + (uid to next) }
    }
}
