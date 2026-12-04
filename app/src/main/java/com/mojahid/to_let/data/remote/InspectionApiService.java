package com.mojahid.to_let.data.remote;

import androidx.annotation.Nullable;

import com.mojahid.to_let.data.remote.dto.CreateInspectionRequest;
import com.mojahid.to_let.data.remote.dto.InspectionDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface InspectionApiService {

    @POST("api/v1/inspections")
    Call<InspectionDto> createInspection(@Body CreateInspectionRequest request);

    @GET("api/v1/inspections")
    Call<List<InspectionDto>> getInspections(
            @Query("bookingId") String bookingId,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @POST("api/v1/inspections/{id}/signatures")
    Call<InspectionDto> signInspection(@Path("id") String inspectionId);
}
