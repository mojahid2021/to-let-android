package com.mojahid.to_let;

import android.app.Application;

import com.google.gson.Gson;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiClient;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.repository.AuthRepository;

public class ToLetApplication extends Application {

    private SessionManager sessionManager;
    private AuthRepository authRepository;

    @Override
    public void onCreate() {
        super.onCreate();
        Gson gson = new Gson();
        sessionManager = new SessionManager(this, gson);
        ApiClient apiClient = new ApiClient(sessionManager, gson);
        ApiErrorParser errorParser = new ApiErrorParser(gson);
        authRepository = new AuthRepository(apiClient.getAuthApiService(), sessionManager, errorParser);
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    public AuthRepository getAuthRepository() {
        return authRepository;
    }
}
