package com.app.sampleandroidcompose.data.services

import com.app.sampleandroidcompose.data.model.ComicVineCharacter
import com.app.sampleandroidcompose.data.model.ComicVineResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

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
