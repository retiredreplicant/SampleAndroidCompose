package com.app.sampleandroidcompose.data.services

import com.app.sampleandroidcompose.data.model.ComicVineCharacter
import com.app.sampleandroidcompose.data.model.ComicVineResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * The Comic Vine HTTP API, described as a Kotlin interface. There is no implementation in the
 * project: Retrofit generates one at runtime (retrofit.create in NetworkModule) by reading the
 * annotations:
 * - @GET("characters/") → the HTTP method and the path, appended to the base URL
 * - @Query("limit")     → adds ?limit=… to the URL
 * - @Path("id")         → fills the {id} placeholder in the path
 *
 * `suspend`: Retrofit runs the request on its own background threads and suspends the caller
 * until the response arrives, so these can be called from a coroutine without blocking.
 *
 * Response<T> (instead of returning T directly) gives access to the HTTP status code and lets
 * non-2xx responses come back as values instead of exceptions. AppRepositoryImpl.safeApiCall
 * checks them.
 */
interface AppService {

    /** `api_key` and `format=json` are added to every request by an interceptor in NetworkModule. */
    @GET("characters/")
    suspend fun getCharacters(
        @Query("field_list") fieldList: String = "id,name,deck,image",
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int = 0
    ): Response<ComicVineResponse<List<ComicVineCharacter>>>

    /** `4005` is Comic Vine's resource-type prefix for characters. */
    @GET("character/4005-{id}/")
    suspend fun getCharacter(
        @Path("id") id: Int,
        @Query("field_list") fieldList: String =
            "id,name,real_name,deck,image,count_of_issue_appearances,powers"
    ): Response<ComicVineResponse<ComicVineCharacter>>

}
