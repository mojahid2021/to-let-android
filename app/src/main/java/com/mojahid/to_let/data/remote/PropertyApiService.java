package com.mojahid.to_let.data.remote;

import androidx.annotation.Nullable;

import com.mojahid.to_let.data.remote.dto.CreatePropertyRequest;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.FlatPayloadDto;
import com.mojahid.to_let.data.remote.dto.ManagerDto;
import com.mojahid.to_let.data.remote.dto.MessageResponse;
import com.mojahid.to_let.data.remote.dto.PagedResponse;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.RentChangeDto;
import com.mojahid.to_let.data.remote.dto.UpdatePropertyRequest;

import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.QueryMap;

public interface PropertyApiService {

    @GET("api/v1/properties")
    Call<PagedResponse<PropertyDto>> searchProperties(
            @Nullable @Query("city") String city,
            @Nullable @Query("propertyType") String propertyType,
            @Nullable @Query("minRent") Double minRent,
            @Nullable @Query("maxRent") Double maxRent,
            @Nullable @Query("bedrooms") Integer bedrooms,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    /** Search with any filter of the docs (division, district, area, amenities, furnishing, sort, map box...). */
    @GET("api/v1/properties")
    Call<PagedResponse<PropertyDto>> searchPropertiesBy(@QueryMap Map<String, String> filters);

    @GET("api/v1/properties/{id}")
    Call<PropertyDto> getPropertyById(@Path("id") String id);

    @GET("api/v1/properties/my-properties")
    Call<List<PropertyDto>> getMyProperties(
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @POST("api/v1/properties")
    Call<PropertyDto> createProperty(@Body CreatePropertyRequest request);

    @PUT("api/v1/properties/{id}")
    Call<PropertyDto> updateProperty(@Path("id") String id, @Body UpdatePropertyRequest request);

    @DELETE("api/v1/properties/{id}")
    Call<MessageResponse> deleteProperty(@Path("id") String id);

    @POST("api/v1/properties/{id}/flats")
    Call<FlatDto> addFlat(@Path("id") String propertyId, @Body FlatPayloadDto flat);

    @PUT("api/v1/properties/{id}/flats/{flatId}")
    Call<FlatDto> updateFlat(
            @Path("id") String propertyId,
            @Path("flatId") String flatId,
            @Body FlatPayloadDto flat
    );

    @GET("api/v1/properties/{id}/managers")
    Call<List<ManagerDto>> getManagers(@Path("id") String propertyId);

    @POST("api/v1/properties/{id}/managers")
    Call<ManagerDto> addManager(@Path("id") String propertyId, @Body Map<String, String> body);

    @DELETE("api/v1/properties/{id}/managers/{userId}")
    Call<Void> removeManager(@Path("id") String propertyId, @Path("userId") String userId);

    @PATCH("api/v1/properties/{id}/listing")
    Call<PropertyDto> setListingState(@Path("id") String propertyId, @Body Map<String, String> state);

    @GET("api/v1/properties/{id}/flats/{flatId}/rent-history")
    Call<List<RentChangeDto>> getRentHistory(
            @Path("id") String propertyId,
            @Path("flatId") String flatId,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @POST("api/v1/properties/{id}/flats/batch")
    Call<List<FlatDto>> addFlatsBatch(@Path("id") String propertyId, @Body Map<String, List<FlatPayloadDto>> body);

    @DELETE("api/v1/properties/{id}/flats/{flatId}")
    Call<MessageResponse> deleteFlat(@Path("id") String propertyId, @Path("flatId") String flatId);
}
