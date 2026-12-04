package com.mojahid.to_let.ui.landlord;

import android.app.Application;
import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.mojahid.to_let.ToLetApplication;
import com.mojahid.to_let.data.local.PermissionConstants;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.FlatPayloadDto;
import com.mojahid.to_let.data.remote.dto.MediaUploadItem;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.UpdatePropertyRequest;
import com.mojahid.to_let.data.repository.ApiResult;
import com.mojahid.to_let.data.repository.MediaRepository;
import com.mojahid.to_let.data.repository.PropertyRepository;
import com.mojahid.to_let.util.Event;
import com.mojahid.to_let.util.InputValidator;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class FlatEditorViewModel extends AndroidViewModel {

    private final SessionManager sessionManager;
    private final PropertyRepository propertyRepository;
    private final MediaRepository mediaRepository;

    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<FlatPayloadDto>> draftReady = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> savedSuccess = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> deletedSuccess = new MutableLiveData<>();

    private final List<EditorPhotoAdapter.PhotoItem> photos = new ArrayList<>();

    public FlatEditorViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        sessionManager = app.getSessionManager();
        propertyRepository = app.getPropertyRepository();
        mediaRepository = app.getMediaRepository();
    }

    public LiveData<Boolean> getSaving() {
        return saving;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Event<FlatPayloadDto>> getDraftReady() {
        return draftReady;
    }

    public LiveData<Event<String>> getSavedSuccess() {
        return savedSuccess;
    }

    public LiveData<Event<String>> getDeletedSuccess() {
        return deletedSuccess;
    }

    @NonNull
    public List<EditorPhotoAdapter.PhotoItem> getPhotos() {
        return photos;
    }

    public boolean canViewRentHistory() {
        return sessionManager.hasPermission(PermissionConstants.PROPERTY_RENT_HISTORY_VIEW);
    }

    public boolean canDeleteFlat() {
        return sessionManager.hasPermission(PermissionConstants.FLAT_DELETE);
    }

    public boolean canUpdateBuildingCoordinates() {
        return sessionManager.hasPermission(PermissionConstants.PROPERTY_UPDATE);
    }

    public void initPhotos(@Nullable List<String> initialKeys) {
        photos.clear();
        if (initialKeys != null) {
            for (String key : initialKeys) {
                if (key != null && !key.isEmpty()) {
                    photos.add(new EditorPhotoAdapter.PhotoItem(key));
                }
            }
        }
    }

    public void addPickedUris(@NonNull List<Uri> uris) {
        for (Uri uri : uris) {
            if (photos.size() >= 10) break;
            photos.add(new EditorPhotoAdapter.PhotoItem(uri));
        }
    }

    public void removePhotoAt(int position) {
        if (position >= 0 && position < photos.size()) {
            photos.remove(position);
        }
    }

    public void saveFlat(
            @NonNull Context context,
            @Nullable PropertyDto property,
            @Nullable FlatDto existingFlat,
            int maxFloors,
            @NonNull String flatNumber,
            int floorNumber,
            int bedrooms,
            int bathrooms,
            @NonNull String sizeRaw,
            @NonNull String rentRaw,
            @NonNull String seatsRaw,
            @Nullable String statusIfEditing,
            double latitude,
            double longitude,
            boolean coordinatesChanged
    ) {
        if (Boolean.TRUE.equals(saving.getValue())) return;

        String flatNumErr = InputValidator.validateLengthRange(flatNumber, "Flat number", 1, 20);
        if (flatNumErr != null) {
            errorMessage.setValue(flatNumErr);
            return;
        }
        String floorErr = InputValidator.validateFloorNumber(floorNumber, maxFloors);
        if (floorErr != null) {
            errorMessage.setValue(floorErr);
            return;
        }
        String bedErr = InputValidator.validateBedrooms(bedrooms);
        if (bedErr != null) {
            errorMessage.setValue(bedErr);
            return;
        }
        String bathErr = InputValidator.validateBathrooms(bathrooms);
        if (bathErr != null) {
            errorMessage.setValue(bathErr);
            return;
        }

        Integer sizeSqFt = null;
        String trimmedSize = sizeRaw.trim();
        if (!trimmedSize.isEmpty()) {
            try {
                sizeSqFt = Integer.parseInt(trimmedSize);
            } catch (NumberFormatException e) {
                errorMessage.setValue("Enter a valid whole number for size (sq ft).");
                return;
            }
            String sizeErr = InputValidator.validateSizeSqFt(sizeSqFt);
            if (sizeErr != null) {
                errorMessage.setValue(sizeErr);
                return;
            }
        }

        double rentAmount;
        try {
            rentAmount = Double.parseDouble(rentRaw.trim());
        } catch (NumberFormatException e) {
            errorMessage.setValue("Enter a valid monthly rent amount.");
            return;
        }
        String rentErr = InputValidator.validateRentAmount(rentAmount);
        if (rentErr != null) {
            errorMessage.setValue(rentErr);
            return;
        }

        int seats;
        try {
            seats = Integer.parseInt(seatsRaw.trim());
        } catch (NumberFormatException e) {
            seats = 0;
        }
        if (seats < 1 || seats > 20) {
            errorMessage.setValue("Seats must be a whole number from 1 to 20.");
            return;
        }

        if (photos.isEmpty()) {
            errorMessage.setValue("Add at least 1 photo of this flat.");
            return;
        }

        saving.setValue(true);
        errorMessage.setValue(null);

        final Integer finalSize = sizeSqFt;
        final int finalSeats = seats;
        List<Uri> pendingUris = new ArrayList<>();
        List<Integer> pendingIndices = new ArrayList<>();
        for (int i = 0; i < photos.size(); i++) {
            EditorPhotoAdapter.PhotoItem item = photos.get(i);
            if ((item.mediaKey == null || item.mediaKey.isEmpty()) && item.localUri != null) {
                pendingUris.add(item.localUri);
                pendingIndices.add(i);
            }
        }

        if (pendingUris.isEmpty()) {
            finishSave(property, existingFlat, flatNumber.trim(), floorNumber, bedrooms, bathrooms,
                    rentAmount, finalSize, finalSeats, statusIfEditing, latitude, longitude, coordinatesChanged);
            return;
        }

        mediaRepository.uploadImages(context, pendingUris, MediaRepository.PURPOSE_MEDIA, uploadRes -> {
            if (!uploadRes.isSuccess() || uploadRes.getData() == null) {
                saving.postValue(false);
                if (uploadRes.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                    errorMessage.postValue(uploadRes.getMessage());
                }
                return;
            }
            List<MediaUploadItem> uploaded = uploadRes.getData();
            if (uploaded.size() != pendingIndices.size()) {
                saving.postValue(false);
                errorMessage.postValue("Some flat photos failed to upload. Please try again.");
                return;
            }
            for (int i = 0; i < pendingIndices.size(); i++) {
                photos.get(pendingIndices.get(i)).mediaKey = uploaded.get(i).getKey();
            }
            finishSave(property, existingFlat, flatNumber.trim(), floorNumber, bedrooms, bathrooms,
                    rentAmount, finalSize, finalSeats, statusIfEditing, latitude, longitude, coordinatesChanged);
        });
    }

    private void finishSave(
            @Nullable PropertyDto property,
            @Nullable FlatDto existingFlat,
            @NonNull String flatNumber,
            int floorNumber,
            int bedrooms,
            int bathrooms,
            double rentAmount,
            @Nullable Integer sizeSqFt,
            int seats,
            @Nullable String statusIfEditing,
            double latitude,
            double longitude,
            boolean coordinatesChanged
    ) {
        Set<String> uniqueKeys = new LinkedHashSet<>();
        for (EditorPhotoAdapter.PhotoItem item : photos) {
            if (item.mediaKey != null && !item.mediaKey.isEmpty()) {
                uniqueKeys.add(item.mediaKey);
            }
        }
        List<String> keys = new ArrayList<>(uniqueKeys);
        if (keys.isEmpty()) {
            saving.postValue(false);
            errorMessage.postValue("Add at least 1 photo of this flat.");
            return;
        }

        if (property == null) {
            FlatPayloadDto draft = new FlatPayloadDto(
                    flatNumber, floorNumber, bedrooms, bathrooms, rentAmount, sizeSqFt, keys, null, seats
            );
            saving.postValue(false);
            draftReady.postValue(new Event<>(draft));
            return;
        }

        if (coordinatesChanged && property.getId() != null && canUpdateBuildingCoordinates()) {
            UpdatePropertyRequest coordReq = new UpdatePropertyRequest(
                    null, null, null, null, null, latitude, longitude, null, null
            );
            propertyRepository.updateProperty(property.getId(), coordReq, coordRes -> {
                if (!coordRes.isSuccess()) {
                    saving.postValue(false);
                    if (coordRes.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                        errorMessage.postValue(coordRes.getMessage());
                    }
                    return;
                }
                submitFlatMutation(property.getId(), existingFlat, flatNumber, floorNumber,
                        bedrooms, bathrooms, rentAmount, sizeSqFt, keys, statusIfEditing, seats);
            });
            return;
        }

        submitFlatMutation(property.getId(), existingFlat, flatNumber, floorNumber,
                bedrooms, bathrooms, rentAmount, sizeSqFt, keys, statusIfEditing, seats);
    }

    private void submitFlatMutation(
            @NonNull String propertyId,
            @Nullable FlatDto existingFlat,
            @NonNull String flatNumber,
            int floorNumber,
            int bedrooms,
            int bathrooms,
            double rentAmount,
            @Nullable Integer sizeSqFt,
            @NonNull List<String> keys,
            @Nullable String statusIfEditing,
            int seats
    ) {
        if (existingFlat == null) {
            FlatPayloadDto payload = new FlatPayloadDto(
                    flatNumber, floorNumber, bedrooms, bathrooms, rentAmount, sizeSqFt, keys, null, seats
            );
            propertyRepository.addFlat(propertyId, payload, result -> {
                saving.postValue(false);
                if (result.isSuccess()) {
                    savedSuccess.postValue(new Event<>("Flat " + flatNumber + " added."));
                } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                    errorMessage.postValue(result.getMessage());
                }
            });
        } else {
            FlatPayloadDto payload = new FlatPayloadDto(
                    flatNumber, floorNumber, bedrooms, bathrooms, rentAmount, sizeSqFt, keys, statusIfEditing, seats
            );
            propertyRepository.updateFlat(propertyId, existingFlat.getId(), payload, result -> {
                saving.postValue(false);
                if (result.isSuccess()) {
                    savedSuccess.postValue(new Event<>("Flat " + flatNumber + " updated."));
                } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                    errorMessage.postValue(result.getMessage());
                }
            });
        }
    }

    public void deleteFlat(@NonNull String propertyId, @NonNull String flatId) {
        if (Boolean.TRUE.equals(saving.getValue())) return;
        saving.setValue(true);
        errorMessage.setValue(null);
        propertyRepository.deleteFlat(propertyId, flatId, result -> {
            saving.postValue(false);
            if (result.isSuccess()) {
                deletedSuccess.postValue(new Event<>("Flat deleted."));
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }
}
