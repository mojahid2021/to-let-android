package com.mojahid.to_let.data.remote;

import androidx.annotation.NonNull;

import com.mojahid.to_let.data.local.SessionManager;

import java.io.IOException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Automatically attaches Authorization: Bearer <token> on protected endpoints.
 */
public class AuthInterceptor implements Interceptor {

    private static final Set<String> PUBLIC_PATHS = new HashSet<>(Arrays.asList(
            "/api/v1/auth/register",
            "/api/v1/auth/verify-otp",
            "/api/v1/auth/resend-otp",
            "/api/v1/auth/login",
            "/api/v1/auth/forgot-password",
            "/api/v1/auth/reset-password"
    ));

    private final SessionManager sessionManager;

    public AuthInterceptor(@NonNull SessionManager sessionManager) {
        this.sessionManager = sessionManager;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request original = chain.request();
        String path = original.url().encodedPath();
        String method = original.method();

        if (isPublicRequest(method, path)) {
            return chain.proceed(original);
        }

        String token = sessionManager.getToken();
        if (token == null || token.trim().isEmpty()) {
            return chain.proceed(original);
        }

        Request authenticated = original.newBuilder()
                .header("Authorization", "Bearer " + token)
                .build();
        return chain.proceed(authenticated);
    }

    private static boolean isPublicRequest(@NonNull String method, @NonNull String path) {
        if (PUBLIC_PATHS.contains(path)) {
            return true;
        }
        if ("GET".equalsIgnoreCase(method)) {
            if (path.startsWith("/api/v1/media/view/")) {
                return true;
            }
            if ("/api/v1/properties".equals(path)) {
                return true;
            }
            // Public GET /api/v1/properties/:id (exclude /my-properties)
            if (path.startsWith("/api/v1/properties/")
                    && !"/api/v1/properties/my-properties".equals(path)) {
                return true;
            }
        }
        return false;
    }
}
