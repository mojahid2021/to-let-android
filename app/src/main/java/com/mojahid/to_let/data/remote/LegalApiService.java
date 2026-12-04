package com.mojahid.to_let.data.remote;

import com.mojahid.to_let.data.remote.dto.LegalDto;

import retrofit2.Call;
import retrofit2.http.GET;

public interface LegalApiService {

    @GET("api/v1/legal")
    Call<LegalDto> getLegal();
}
