package com.hush.focus.data.remote;

import org.junit.Test;

import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * Tests for freesound service behavior.
 */
public class FreesoundServiceTest {



    /**
     * Tests search carries filters and paging.
     */
    @Test
    public void searchCarriesFiltersAndPaging() {
        FreesoundService service = new Retrofit.Builder()
                .baseUrl("https://freesound.org/apiv2/")
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(FreesoundService.class);

        Call<SearchResponse> call = service.search(
                "rain",
                FreesoundService.DEFAULT_FILTER,
                FreesoundService.DEFAULT_SORT,
                FreesoundService.DEFAULT_FIELDS,
                FreesoundService.DEFAULT_PAGE,
                FreesoundService.DEFAULT_PAGE_SIZE,
                "token"
        );
        String url = call.request().url().toString();
        assertEquals("GET", call.request().method());
        assertTrue(url.contains("search/text/"));
        assertTrue(url.contains("query=rain"));
        assertTrue(url.contains("sort=rating_desc"));
        assertTrue(url.contains("page=1"));
        assertTrue(url.contains("page_size=15"));
        assertTrue(url.contains("token=token"));
    }
}
