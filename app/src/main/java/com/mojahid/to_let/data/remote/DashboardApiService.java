package com.mojahid.to_let.data.remote;

import com.mojahid.to_let.data.remote.dto.LandlordDashboardDto;

import retrofit2.Call;
import retrofit2.http.GET;

public interface DashboardApiService {

    @GET("api/v1/dashboard/landlord")
    Call<LandlordDashboardDto> getLandlordDashboard();
}
