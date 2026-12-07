package com.hush.focus.data.remote.javaport;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/** Freesound search API, the Java equivalent of the Kotlin Retrofit interface. */
public interface FreesoundService {

    String DEFAULT_FILTER = "duration:[30 TO 240]";
    String DEFAULT_SORT = "rating_desc";
    String DEFAULT_FIELDS =
            "id,name,description,tags,duration,username,license,previews,images";
    int DEFAULT_PAGE = 1;
    int DEFAULT_PAGE_SIZE = 15;

    @GET("search/text/")
    Call<SearchResponse> search(
            @Query("query") String query,
            @Query("filter") String filter,
            @Query("sort") String sort,
            @Query("fields") String fields,
            @Query("page") int page,
            @Query("page_size") int pageSize,
            @Query("token") String token
    );
}
