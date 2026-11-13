package com.app.sampleandroidcompose.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Envelope returned by every Comic Vine API call.
 * `status_code` is 1 on success; other values (e.g. 100 = invalid API key) indicate an error.
 * `results` is a list for collection endpoints and a single object for detail endpoints.
 */
@Serializable
data class ComicVineResponse<T>(
    @SerialName("status_code") val statusCode: Int? = null,
    val error: String? = null,
    val results: T? = null
)

@Serializable
data class ComicVineCharacter(
    val id: Int? = null,
    val name: String? = null,
    @SerialName("real_name") val realName: String? = null,
    /** Short plain-text summary. (`description` is long HTML, so it isn't requested.) */
    val deck: String? = null,
    val image: ComicVineImage? = null,
    @SerialName("count_of_issue_appearances") val countOfIssueAppearances: Int? = null,
    val powers: List<ComicVinePower>? = null
)

@Serializable
data class ComicVineImage(
    @SerialName("screen_url") val screenUrl: String? = null,
    @SerialName("medium_url") val mediumUrl: String? = null,
    @SerialName("super_url") val superUrl: String? = null
)

@Serializable
data class ComicVinePower(
    val id: Int? = null,
    val name: String? = null
)
