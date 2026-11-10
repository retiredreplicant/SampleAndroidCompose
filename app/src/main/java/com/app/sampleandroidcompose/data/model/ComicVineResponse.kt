package com.app.sampleandroidcompose.data.model

import com.google.gson.annotations.SerializedName

/**
 * Envelope returned by every Comic Vine API call.
 * `status_code` is 1 on success; other values (e.g. 100 = invalid API key) indicate an error.
 */
data class CharactersResponse(
    @SerializedName("status_code") val statusCode: Int? = null,
    @SerializedName("error") val error: String? = null,
    @SerializedName("results") val results: List<ComicVineCharacter>? = null
)

data class ComicVineCharacter(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("name") val name: String? = null,
    /** Short plain-text summary. (`description` is long HTML, so it isn't requested.) */
    @SerializedName("deck") val deck: String? = null,
    @SerializedName("image") val image: ComicVineImage? = null
)

data class ComicVineImage(
    @SerializedName("screen_url") val screenUrl: String? = null,
    @SerializedName("medium_url") val mediumUrl: String? = null,
    @SerializedName("super_url") val superUrl: String? = null
)
