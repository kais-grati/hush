package com.hush.focus.data.remote

import retrofit2.http.GET
import retrofit2.http.Query

interface FreesoundService {
    @GET("search/text/")
    suspend fun search(
        @Query("query") query: String,
        @Query("filter") filter: String = "duration:[30 TO 240]",
        @Query("sort") sort: String = "rating_desc",
        @Query("fields") fields: String =
            "id,name,description,tags,duration,username,license,previews,images",
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 15,
        @Query("token") token: String
    ): SearchResponse
}
