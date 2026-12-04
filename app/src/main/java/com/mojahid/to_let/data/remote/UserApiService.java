package com.mojahid.to_let.data.remote;

import com.google.gson.JsonObject;
import com.mojahid.to_let.data.remote.dto.DeleteAccountRequest;
import com.mojahid.to_let.data.remote.dto.LandlordUpgradeRequestBody;
import com.mojahid.to_let.data.remote.dto.LandlordUpgradeRequestDto;
import com.mojahid.to_let.data.remote.dto.UpdateProfileRequest;
import com.mojahid.to_let.data.remote.dto.UserDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.HTTP;
import retrofit2.http.POST;
import retrofit2.http.PUT;

public interface UserApiService {

    @GET("api/v1/users/profile")
    Call<UserDto> getProfile();

    @PUT("api/v1/users/profile")
    Call<UserDto> updateProfile(@Body UpdateProfileRequest request);

    @POST("api/v1/users/landlord-upgrade-requests")
    Call<LandlordUpgradeRequestDto> createUpgradeRequest(@Body LandlordUpgradeRequestBody body);

    @GET("api/v1/users/landlord-upgrade-requests")
    Call<List<LandlordUpgradeRequestDto>> getMyUpgradeRequests();

    @POST("api/v1/users/tenant-verification")
    Call<LandlordUpgradeRequestDto> createTenantVerification(@Body LandlordUpgradeRequestBody body);

    @GET("api/v1/users/tenant-verification")
    Call<List<LandlordUpgradeRequestDto>> getMyTenantVerifications();

    @GET("api/v1/users/me/export")
    Call<JsonObject> exportMyData();

    @HTTP(method = "DELETE", path = "api/v1/users/me", hasBody = true)
    Call<Void> deleteMyAccount(@Body DeleteAccountRequest body);
}
