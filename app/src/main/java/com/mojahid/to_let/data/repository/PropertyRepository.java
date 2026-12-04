package com.mojahid.to_let.data.repository;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.remote.PropertyApiService;
import com.mojahid.to_let.data.remote.dto.CreatePropertyRequest;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.FlatPayloadDto;
import com.mojahid.to_let.data.remote.dto.ApiError;
import com.mojahid.to_let.data.remote.dto.ManagerDto;
import com.mojahid.to_let.data.remote.dto.MessageResponse;
import com.mojahid.to_let.data.remote.dto.PagedResponse;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.RentChangeDto;
import com.mojahid.to_let.data.remote.dto.UpdatePropertyRequest;

import java.util.Collections;
import java.util.List;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class PropertyRepository extends BaseRepository {

    private final PropertyApiService api;

    public PropertyRepository(
            @NonNull PropertyApiService api,
            @NonNull SessionManager sessionManager,
            @NonNull ApiErrorParser errorParser,
            @NonNull SessionEventBus sessionEventBus
    ) {
        super(sessionManager, errorParser, sessionEventBus);
        this.api = api;
    }

    public void searchProperties(
            @Nullable String city,
            @Nullable String propertyType,
            @Nullable Double minRent,
            @Nullable Double maxRent,
            @Nullable Integer bedrooms,
            int page,
            int limit,
            @NonNull ResultCallback<PagedResponse<PropertyDto>> callback
    ) {
        String cleanCity = (city != null && !city.trim().isEmpty()) ? city.trim() : null;
        String cleanType = (propertyType != null && !propertyType.trim().isEmpty()) ? propertyType.trim() : null;
        enqueue(
                api.searchProperties(cleanCity, cleanType, minRent, maxRent, bedrooms, page, limit),
                false,
                callback
        );
    }

    public void searchPropertiesBy(
            @NonNull Map<String, String> filters,
            @NonNull ResultCallback<PagedResponse<PropertyDto>> callback
    ) {
        enqueue(api.searchPropertiesBy(filters), false, callback);
    }

    /** state is PUBLISHED or PAUSED. */
    public void setListingState(
            @NonNull String propertyId,
            @NonNull String state,
            @NonNull ResultCallback<PropertyDto> callback
    ) {
        enqueue(api.setListingState(propertyId, Collections.singletonMap("state", state)), true, callback);
    }

    public void getManagers(@NonNull String propertyId, @NonNull ResultCallback<List<ManagerDto>> callback) {
        enqueue(api.getManagers(propertyId), true, callback);
    }

    public void addManager(
            @NonNull String propertyId,
            @NonNull String email,
            @NonNull ResultCallback<ManagerDto> callback
    ) {
        enqueue(api.addManager(propertyId, Collections.singletonMap("email", email)), true, callback);
    }

    /** The delete answer has no documented body, and enqueue() rejects an empty one, so this reads the status only. */
    public void removeManager(
            @NonNull String propertyId,
            @NonNull String userId,
            @NonNull ResultCallback<Boolean> callback
    ) {
        api.removeManager(propertyId, userId).enqueue(new Callback<>() {
            @Override
            public void onResponse(@NonNull Call<Void> c, @NonNull Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onComplete(ApiResult.success(Boolean.TRUE));
                    return;
                }
                ApiError err = errorParser.parse(response);
                if (err.getStatusCode() == 401) {
                    if (sessionManager.hasToken()) {
                        sessionManager.clearSession();
                        sessionEventBus.emitSessionExpired("Your session has expired. Please sign in again.");
                    }
                    callback.onComplete(ApiResult.unauthorized(err.getMessage()));
                } else {
                    callback.onComplete(ApiResult.error(err.getStatusCode(), err.getMessage()));
                }
            }

            @Override
            public void onFailure(@NonNull Call<Void> c, @NonNull Throwable t) {
                callback.onComplete(ApiResult.error(0, "Unable to reach the server. Please check your connection."));
            }
        });
    }

    public void getRentHistory(
            @NonNull String propertyId,
            @NonNull String flatId,
            @NonNull ResultCallback<List<RentChangeDto>> callback
    ) {
        enqueue(api.getRentHistory(propertyId, flatId, 1, 50), true, callback);
    }

    public void addFlatsBatch(
            @NonNull String propertyId,
            @NonNull List<FlatPayloadDto> flats,
            @NonNull ResultCallback<List<FlatDto>> callback
    ) {
        enqueue(api.addFlatsBatch(propertyId, Collections.singletonMap("flats", flats)), true, callback);
    }

    public void getPropertyById(
            @NonNull String propertyId,
            @NonNull ResultCallback<PropertyDto> callback
    ) {
        enqueue(api.getPropertyById(propertyId), false, callback);
    }

    public void getMyProperties(
            int page,
            int limit,
            @NonNull ResultCallback<List<PropertyDto>> callback
    ) {
        enqueue(api.getMyProperties(page, limit), true, callback);
    }

    public void createProperty(
            @NonNull CreatePropertyRequest request,
            @NonNull ResultCallback<PropertyDto> callback
    ) {
        enqueue(api.createProperty(request), true, callback);
    }

    public void updateProperty(
            @NonNull String propertyId,
            @NonNull UpdatePropertyRequest request,
            @NonNull ResultCallback<PropertyDto> callback
    ) {
        enqueue(api.updateProperty(propertyId, request), true, callback);
    }

    public void deleteProperty(
            @NonNull String propertyId,
            @NonNull ResultCallback<MessageResponse> callback
    ) {
        enqueue(api.deleteProperty(propertyId), true, callback);
    }

    public void addFlat(
            @NonNull String propertyId,
            @NonNull FlatPayloadDto flat,
            @NonNull ResultCallback<FlatDto> callback
    ) {
        enqueue(api.addFlat(propertyId, flat), true, callback);
    }

    public void updateFlat(
            @NonNull String propertyId,
            @NonNull String flatId,
            @NonNull FlatPayloadDto flat,
            @NonNull ResultCallback<FlatDto> callback
    ) {
        enqueue(api.updateFlat(propertyId, flatId, flat), true, callback);
    }

    public void deleteFlat(
            @NonNull String propertyId,
            @NonNull String flatId,
            @NonNull ResultCallback<MessageResponse> callback
    ) {
        enqueue(api.deleteFlat(propertyId, flatId), true, callback);
    }
}
