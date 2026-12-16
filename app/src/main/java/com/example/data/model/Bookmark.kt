package com.example.data.model

enum class BookmarkCategory(val label: String) {
    ALLGEMEIN("Allgemein"),
    NACHRICHTEN("Nachrichten"),
    WISSEN("Wissen"),
    TECHNIK("Technik"),
    ARBEIT("Arbeit"),
    FREIZEIT("Freizeit");

    companion object {
        fun fromRaw(raw: String?): BookmarkCategory =
            entries.firstOrNull { it.label == raw } ?: ALLGEMEIN
    }
}

data class Bookmark(
    val id: String = "",
    val title: String = "",
    val url: String = "",
    val category: String = BookmarkCategory.ALLGEMEIN.label,
    val note: String = "",
    val favorite: Boolean = false,
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L
)

data class BrowserTab(
    val id: String,
    val url: String,
    val title: String,
    val progress: Int = 0,
    val isLoading: Boolean = false,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isDesktopMode: Boolean = false,
    val errorMessage: String? = null,
    val loadNonce: Long = 0L
)

data class HistoryEntry(
    val url: String,
    val title: String,
    val domain: String,
    val visitedAtMillis: Long
)
