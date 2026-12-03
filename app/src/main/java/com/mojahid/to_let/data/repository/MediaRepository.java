package com.mojahid.to_let.data.repository;

import android.content.Context;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.MediaApiService;
import com.mojahid.to_let.data.remote.dto.ApiError;
import com.mojahid.to_let.data.remote.dto.MediaUploadItem;
import com.mojahid.to_let.util.ImageUploadHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import okhttp3.MultipartBody;
import retrofit2.Response;

public class MediaRepository extends BaseRepository {

    public static final String PURPOSE_MEDIA = "media";
    public static final String PURPOSE_KYC = "kyc";
    private static final int MAX_PER_BATCH = 4;

    private final MediaApiService api;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public MediaRepository(
            @NonNull MediaApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        super(sessionManager, errorParser, sessionEventBus);
        this.api = api;
    }

    public void uploadImages(
            @NonNull Context context,
            @NonNull List<Uri> uris,
            @NonNull String purpose,
            @NonNull ResultCallback<List<MediaUploadItem>> callback
    ) {
        if (uris.isEmpty()) {
            mainHandler.post(() -> callback.onComplete(ApiResult.error(400, "Select at least one image.")));
            return;
        }
        Context appCtx = context.getApplicationContext();
        executor.execute(() -> {
            List<MediaUploadItem> allUploaded = new ArrayList<>();
            try {
                for (int start = 0; start < uris.size(); start += MAX_PER_BATCH) {
                    int end = Math.min(start + MAX_PER_BATCH, uris.size());
                    List<Uri> batch = uris.subList(start, end);
                    List<MultipartBody.Part> parts = ImageUploadHelper.prepareImageParts(appCtx, batch);
                    Response<List<MediaUploadItem>> response = api.uploadImages(purpose, parts).execute();
                    if (response.isSuccessful() && response.body() != null) {
                        allUploaded.addAll(response.body());
                    } else {
                        ApiError err = errorParser.parse(response);
                        if (err.getStatusCode() == 401 && sessionManager.hasToken()) {
                            sessionManager.clearSession();
                            sessionEventBus.emitSessionExpired("Your session has expired. Please sign in again.");
                            postResult(callback, ApiResult.unauthorized(err.getMessage()));
                        } else {
                            postResult(callback, ApiResult.error(err.getStatusCode(), err.getMessage()));
                        }
                        return;
                    }
                }
                postResult(callback, ApiResult.success(allUploaded));
            } catch (Exception e) {
                String msg = e.getMessage() != null && !e.getMessage().isEmpty()
                        ? e.getMessage()
                        : "Unable to upload images. Please check your connection.";
                postResult(callback, ApiResult.error(0, msg));
            }
        });
    }

    private <T> void postResult(@NonNull ResultCallback<T> callback, @NonNull ApiResult<T> result) {
        mainHandler.post(() -> callback.onComplete(result));
    }
}
