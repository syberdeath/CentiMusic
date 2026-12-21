package com.centikeys.keyboard.gif

/** One GIF from the search service: a small animated preview, and the version that gets sent. */
data class Gif(
    val id: String,
    val title: String,
    val previewUrl: String,
    val sendUrl: String,
    /** The GIF's page, passed along as its link when sent as content. */
    val pageUrl: String,
    val width: Int,
    val height: Int,
)

/** What the GIF panel shows. */
data class GifUi(
    /** "" = trending. */
    val query: String = "",
    val items: List<Gif> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    /** False when there's no API key to search with. */
    val available: Boolean = true,
)
