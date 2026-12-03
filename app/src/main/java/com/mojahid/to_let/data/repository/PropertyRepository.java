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
import com.mojahid.to_let.data.remote.dto.MessageResponse;
import com.mojahid.to_let.data.remote.dto.PagedResponse;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.UpdatePropertyRequest;

import java.util.List;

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
