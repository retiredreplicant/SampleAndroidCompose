package com.app.sampleandroidcompose.data.model

import com.google.gson.annotations.SerializedName

/**
 * Envelope returned by every Comic Vine API call.
 * `status_code` is 1 on success; other values (e.g. 100 = invalid API key) indicate an error.
 * `results` is a list for collection endpoints and a single object for detail endpoints.
 */
data class ComicVineResponse<T>(
    @SerializedName("status_code") val statusCode: Int? = null,
    @SerializedName("error") val error: String? = null,
    @SerializedName("results") val results: T? = null
)

data class ComicVineCharacter(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("real_name") val realName: String? = null,
    /** Short plain-text summary. (`description` is long HTML, so it isn't requested.) */
    @SerializedName("deck") val deck: String? = null,
    @SerializedName("image") val image: ComicVineImage? = null,
    @SerializedName("count_of_issue_appearances") val countOfIssueAppearances: Int? = null,
    @SerializedName("powers") val powers: List<ComicVinePower>? = null
)

data class ComicVineImage(
    @SerializedName("screen_url") val screenUrl: String? = null,
    @SerializedName("medium_url") val mediumUrl: String? = null,
    @SerializedName("super_url") val superUrl: String? = null
)

data class ComicVinePower(
    @SerializedName("id") val id: Int? = null,
    @SerializedName("name") val name: String? = null
)
