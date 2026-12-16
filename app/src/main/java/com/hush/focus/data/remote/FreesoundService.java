package com.hush.focus.data.remote;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/**
 * Service that manages freesound work.
 */
public interface FreesoundService {

    String DEFAULT_FILTER = "duration:[30 TO 240]";
    String DEFAULT_SORT = "rating_desc";
    String DEFAULT_FIELDS =
            "id,name,description,tags,duration,username,license,previews,images";
    int DEFAULT_PAGE = 1;
    int DEFAULT_PAGE_SIZE = 15;



    /**
     * Searches Freesound with the given filters and paging.
     *
     * @param query the query
     * @param filter the filter
     * @param sort the sort
     * @param fields the fields
     * @param page the page
     * @param pageSize the page size
     * @param token the token
     * @return the resulting value
     */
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
