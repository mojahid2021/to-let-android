package com.mojahid.to_let.data.remote;

import com.mojahid.to_let.data.remote.dto.AuthResponse;
import com.mojahid.to_let.data.remote.dto.ChangePasswordRequest;
import com.mojahid.to_let.data.remote.dto.ForgotPasswordRequest;
import com.mojahid.to_let.data.remote.dto.LoginRequest;
import com.mojahid.to_let.data.remote.dto.MeResponse;
import com.mojahid.to_let.data.remote.dto.MessageResponse;
import com.mojahid.to_let.data.remote.dto.RegisterRequest;
import com.mojahid.to_let.data.remote.dto.RegisterResponse;
import com.mojahid.to_let.data.remote.dto.ResendOtpRequest;
import com.mojahid.to_let.data.remote.dto.ResetPasswordRequest;
import com.mojahid.to_let.data.remote.dto.VerifyOtpRequest;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;

public interface AuthApiService {

    @POST("api/v1/auth/register")
    Call<RegisterResponse> register(@Body RegisterRequest request);

    @POST("api/v1/auth/verify-otp")
    Call<AuthResponse> verifyOtp(@Body VerifyOtpRequest request);

    @POST("api/v1/auth/resend-otp")
    Call<MessageResponse> resendOtp(@Body ResendOtpRequest request);

    @POST("api/v1/auth/login")
    Call<AuthResponse> login(@Body LoginRequest request);

    @GET("api/v1/auth/me")
    Call<MeResponse> getMe();

    @POST("api/v1/auth/logout")
    Call<MessageResponse> logout();

    @POST("api/v1/auth/change-password")
    Call<MessageResponse> changePassword(@Body ChangePasswordRequest request);

    @POST("api/v1/auth/forgot-password")
    Call<MessageResponse> forgotPassword(@Body ForgotPasswordRequest request);

    @POST("api/v1/auth/reset-password")
    Call<MessageResponse> resetPassword(@Body ResetPasswordRequest request);
}
