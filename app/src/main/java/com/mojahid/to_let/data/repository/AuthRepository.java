package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.AuthApiService;
import com.mojahid.to_let.data.remote.dto.ApiError;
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
import retrofit2.Callback;
import retrofit2.Response;

public class AuthRepository {

    public interface ResultCallback<T> {
        void onComplete(@NonNull AuthResult<T> result);
    }

    private final AuthApiService api;
    private final SessionManager sessionManager;
    private final ApiErrorParser errorParser;
    private final SessionEventBus sessionEventBus;

    public AuthRepository(
            @NonNull AuthApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        this.api = api;
        this.sessionManager = sessionManager;
        this.errorParser = errorParser;
        this.sessionEventBus = sessionEventBus;
    }

    public void register(
            @NonNull String firstName,
            @NonNull String lastName,
            @NonNull String email,
            @NonNull String phone,
            @NonNull String password,
            @NonNull ResultCallback<RegisterResponse> callback
    ) {
        RegisterRequest request = new RegisterRequest(firstName, lastName, email, phone, password);
        api.register(request).enqueue(new BaseCallback<>(callback, false));
    }

    public void verifyOtp(
            @NonNull String phone,
            @NonNull String otp,
            @NonNull ResultCallback<AuthResponse> callback
    ) {
        api.verifyOtp(new VerifyOtpRequest(phone, otp)).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponse body = response.body();
                    if (body.getToken() != null && !body.getToken().isEmpty()) {
                        completeSessionEstablishment(body, callback);
                    } else {
                        callback.onComplete(AuthResult.error(500, "Server did not return an access token."));
                    }
                    return;
                }
                ApiError err = errorParser.parse(response);
                callback.onComplete(AuthResult.error(err.getStatusCode(), err.getMessage()));
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                callback.onComplete(AuthResult.error(0, networkErrorMessage(t)));
            }
        });
    }

    public void resendOtp(@NonNull String phone, @NonNull ResultCallback<MessageResponse> callback) {
        api.resendOtp(new ResendOtpRequest(phone)).enqueue(new BaseCallback<>(callback, false));
    }

    public void login(
            @NonNull String email,
            @NonNull String password,
            @NonNull ResultCallback<AuthResponse> callback
    ) {
        api.login(new LoginRequest(email, password)).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<AuthResponse> call, @NonNull Response<AuthResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    AuthResponse body = response.body();
                    if (body.getToken() != null && !body.getToken().isEmpty()) {
                        completeSessionEstablishment(body, callback);
                    } else {
                        callback.onComplete(AuthResult.error(500, "Server did not return an access token."));
                    }
                    return;
                }

                ApiError err = errorParser.parse(response);
                if (err.getStatusCode() == 403 && err.isRequiresVerification() && err.getPhone() != null) {
                    callback.onComplete(AuthResult.verificationRequired(err.getPhone(), err.getMessage()));
                } else {
                    callback.onComplete(AuthResult.error(err.getStatusCode(), err.getMessage()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<AuthResponse> call, @NonNull Throwable t) {
                callback.onComplete(AuthResult.error(0, networkErrorMessage(t)));
            }
        });
    }

    private void completeSessionEstablishment(
            @NonNull AuthResponse body,
            @NonNull ResultCallback<AuthResponse> callback
    ) {
        sessionManager.saveAuthSession(body.getToken(), body.getUser());
        sessionEventBus.emitSessionUpdated();
        fetchMe(meResult -> {
            if (meResult.getStatus() == AuthResult.Status.UNAUTHORIZED) {
                callback.onComplete(AuthResult.unauthorized(meResult.getMessage()));
            } else {
                callback.onComplete(AuthResult.success(body));
            }
        });
    }

    public void fetchMe(@NonNull ResultCallback<MeResponse> callback) {
        api.getMe().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<MeResponse> call, @NonNull Response<MeResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    MeResponse body = response.body();
                    sessionManager.updateProfile(body);
                    sessionEventBus.emitSessionUpdated();
                    callback.onComplete(AuthResult.success(body));
                    return;
                }
                ApiError err = errorParser.parse(response);
                if (err.getStatusCode() == 401) {
                    sessionManager.clearSession();
                    sessionEventBus.emitSessionUpdated();
                    callback.onComplete(AuthResult.unauthorized(err.getMessage()));
                } else {
                    callback.onComplete(AuthResult.error(err.getStatusCode(), err.getMessage()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<MeResponse> call, @NonNull Throwable t) {
                callback.onComplete(AuthResult.error(0, networkErrorMessage(t)));
            }
        });
    }

    public void logout(@NonNull ResultCallback<MessageResponse> callback) {
        api.logout().enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<MessageResponse> call, @NonNull Response<MessageResponse> response) {
                sessionManager.clearSession();
                sessionEventBus.emitSessionUpdated();
                if (response.isSuccessful() && response.body() != null) {
                    callback.onComplete(AuthResult.success(response.body()));
                    return;
                }
                if (response.code() == 401) {
                    // Token was already invalid/expired; treat local logout as successful.
                    callback.onComplete(AuthResult.success(new MessageResponse()));
                } else {
                    ApiError err = errorParser.parse(response);
                    callback.onComplete(AuthResult.error(err.getStatusCode(), err.getMessage()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<MessageResponse> call, @NonNull Throwable t) {
                // Still clear local token on explicit logout? Keep safe: inform error or clear.
                callback.onComplete(AuthResult.error(0, networkErrorMessage(t)));
            }
        });
    }

    public void changePassword(
            @NonNull String currentPassword,
            @NonNull String newPassword,
            @NonNull ResultCallback<MessageResponse> callback
    ) {
        api.changePassword(new ChangePasswordRequest(currentPassword, newPassword))
                .enqueue(new Callback<>() {
                    @Override
                    public void onResponse(@NonNull Call<MessageResponse> call, @NonNull Response<MessageResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            // Server revokes every issued token after password change.
                            sessionManager.clearSession();
                            sessionEventBus.emitSessionUpdated();
                            callback.onComplete(AuthResult.success(response.body()));
                            return;
                        }
                        ApiError err = errorParser.parse(response);
                        if (err.getStatusCode() == 401) {
                            sessionManager.clearSession();
                            sessionEventBus.emitSessionUpdated();
                            callback.onComplete(AuthResult.unauthorized(err.getMessage()));
                        } else {
                            callback.onComplete(AuthResult.error(err.getStatusCode(), err.getMessage()));
                        }
                    }

                    @Override
                    public void onFailure(@NonNull Call<MessageResponse> call, @NonNull Throwable t) {
                        callback.onComplete(AuthResult.error(0, networkErrorMessage(t)));
                    }
                });
    }

    public void forgotPassword(@NonNull String phone, @NonNull ResultCallback<MessageResponse> callback) {
        api.forgotPassword(new ForgotPasswordRequest(phone)).enqueue(new BaseCallback<>(callback, false));
    }

    public void resetPassword(
            @NonNull String phone,
            @NonNull String otp,
            @NonNull String newPassword,
            @NonNull ResultCallback<MessageResponse> callback
    ) {
        api.resetPassword(new ResetPasswordRequest(phone, otp, newPassword)).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<MessageResponse> call, @NonNull Response<MessageResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    sessionManager.clearSession();
                    sessionEventBus.emitSessionUpdated();
                    callback.onComplete(AuthResult.success(response.body()));
                    return;
                }
                ApiError err = errorParser.parse(response);
                callback.onComplete(AuthResult.error(err.getStatusCode(), err.getMessage()));
            }

            @Override
            public void onFailure(@NonNull Call<MessageResponse> call, @NonNull Throwable t) {
                callback.onComplete(AuthResult.error(0, networkErrorMessage(t)));
            }
        });
    }

    private class BaseCallback<T> implements Callback<T> {
        private final ResultCallback<T> callback;
        private final boolean clearSessionOn401;

        BaseCallback(ResultCallback<T> callback, boolean clearSessionOn401) {
            this.callback = callback;
            this.clearSessionOn401 = clearSessionOn401;
        }

        @Override
        public void onResponse(@NonNull Call<T> call, @NonNull Response<T> response) {
            if (response.isSuccessful() && response.body() != null) {
                callback.onComplete(AuthResult.success(response.body()));
                return;
            }
            ApiError err = errorParser.parse(response);
            if (clearSessionOn401 && err.getStatusCode() == 401) {
                sessionManager.clearSession();
                callback.onComplete(AuthResult.unauthorized(err.getMessage()));
            } else {
                callback.onComplete(AuthResult.error(err.getStatusCode(), err.getMessage()));
            }
        }

        @Override
        public void onFailure(@NonNull Call<T> call, @NonNull Throwable t) {
            callback.onComplete(AuthResult.error(0, networkErrorMessage(t)));
        }
    }

    @NonNull
    private static String networkErrorMessage(@NonNull Throwable t) {
        return "Unable to reach the server. Please check your internet connection.";
    }
}
