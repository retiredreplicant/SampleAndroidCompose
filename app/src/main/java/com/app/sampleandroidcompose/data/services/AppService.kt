package com.app.sampleandroidcompose.data.services

import com.app.sampleandroidcompose.data.model.CharactersResponse
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface AppService {

    /** `api_key` and `format=json` are added to every request by an interceptor in NetworkModule. */
    @GET("characters/")
    suspend fun getCharacters(
        @Query("field_list") fieldList: String = "id,name,deck,image",
        @Query("limit") limit: Int = 100,
        @Query("offset") offset: Int = 0
    ): Response<CharactersResponse>

}
