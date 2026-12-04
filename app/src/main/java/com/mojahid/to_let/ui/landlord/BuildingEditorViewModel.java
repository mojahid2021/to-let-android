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
import com.mojahid.to_let.data.remote.dto.CreatePropertyRequest;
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

public class BuildingEditorViewModel extends AndroidViewModel {

    private final SessionManager sessionManager;
    private final PropertyRepository propertyRepository;
    private final MediaRepository mediaRepository;

    private final MutableLiveData<PropertyDto> existingProperty = new MutableLiveData<>();
    private final MutableLiveData<Boolean> saving = new MutableLiveData<>(false);
    private final MutableLiveData<String> errorMessage = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> savedSuccess = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> deletedSuccess = new MutableLiveData<>();
    private final MutableLiveData<Event<String>> batchDone = new MutableLiveData<>();

    private final List<EditorPhotoAdapter.PhotoItem> photos = new ArrayList<>();
    private final List<FlatPayloadDto> draftFlats = new ArrayList<>();

    public BuildingEditorViewModel(@NonNull Application application) {
        super(application);
        ToLetApplication app = (ToLetApplication) application;
        sessionManager = app.getSessionManager();
        propertyRepository = app.getPropertyRepository();
        mediaRepository = app.getMediaRepository();
    }

    public LiveData<PropertyDto> getExistingProperty() {
        return existingProperty;
    }

    public LiveData<Boolean> getSaving() {
        return saving;
    }

    public LiveData<String> getErrorMessage() {
        return errorMessage;
    }

    public LiveData<Event<String>> getSavedSuccess() {
        return savedSuccess;
    }

    public LiveData<Event<String>> getDeletedSuccess() {
        return deletedSuccess;
    }

    public LiveData<Event<String>> getBatchDone() {
        return batchDone;
    }

    public boolean canBatchFlats() {
        return sessionManager.hasPermission(PermissionConstants.PROPERTY_FLAT_BATCH_CREATE);
    }

    public boolean canViewManagers() {
        return sessionManager.hasAnyPermission(
                PermissionConstants.PROPERTY_MANAGER_VIEW, PermissionConstants.PROPERTY_MANAGER_CREATE);
    }

    /** Sends the queued draft flats of an existing building in one all-or-nothing request. */
    public void submitBatch() {
        PropertyDto editing = existingProperty.getValue();
        if (editing == null || editing.getId() == null || draftFlats.isEmpty()
                || Boolean.TRUE.equals(saving.getValue())) return;
        saving.setValue(true);
        errorMessage.setValue(null);
        propertyRepository.addFlatsBatch(editing.getId(), new ArrayList<>(draftFlats), result -> {
            saving.postValue(false);
            if (result.isSuccess()) {
                draftFlats.clear();
                batchDone.postValue(new Event<>("done"));
                refreshProperty(editing.getId());
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }

    public boolean canDeleteProperty() {
        return sessionManager.hasPermission(PermissionConstants.PROPERTY_DELETE);
    }

    public boolean canCreateFlat() {
        return sessionManager.hasPermission(PermissionConstants.FLAT_CREATE);
    }

    @NonNull
    public List<EditorPhotoAdapter.PhotoItem> getPhotos() {
        return photos;
    }

    @NonNull
    public List<FlatPayloadDto> getDraftFlats() {
        return draftFlats;
    }

    public void initWithProperty(@Nullable PropertyDto property) {
        if (property != null) {
            existingProperty.setValue(property);
            photos.clear();
            for (String key : property.getImages()) {
                if (key != null && !key.isEmpty()) {
                    photos.add(new EditorPhotoAdapter.PhotoItem(key));
                }
            }
        }
    }

    public void refreshProperty(@NonNull String propertyId) {
        propertyRepository.getPropertyById(propertyId, result -> {
            if (result.isSuccess() && result.getData() != null) {
                existingProperty.postValue(result.getData());
            }
        });
    }

    public int getHighestExistingFlatFloor() {
        PropertyDto prop = existingProperty.getValue();
        if (prop == null) return 1;
        int maxFloor = 1;
        for (FlatDto f : prop.getFlats()) {
            if (f.getFloorNumber() > maxFloor) {
                maxFloor = f.getFloorNumber();
            }
        }
        return maxFloor;
    }

    public void addPickedUris(@NonNull List<Uri> uris) {
        for (Uri uri : uris) {
            if (photos.size() >= 20) break;
            photos.add(new EditorPhotoAdapter.PhotoItem(uri));
        }
    }

    public void removePhotoAt(int position) {
        if (position >= 0 && position < photos.size()) {
            photos.remove(position);
        }
    }

    public void upsertDraftFlat(int index, @NonNull FlatPayloadDto draft) {
        if (index >= 0 && index < draftFlats.size()) {
            draftFlats.set(index, draft);
        } else {
            draftFlats.add(draft);
        }
    }

    public void removeDraftFlat(int index) {
        if (index >= 0 && index < draftFlats.size()) {
            draftFlats.remove(index);
        }
    }

    public void saveBuilding(
            @NonNull Context context,
            @NonNull String title,
            @NonNull String propertyType,
            @NonNull String address,
            @NonNull String city,
            double latitude,
            double longitude,
            int totalFloors,
            @NonNull String description
    ) {
        if (Boolean.TRUE.equals(saving.getValue())) return;

        String titleErr = InputValidator.validateLengthRange(title, "Building name", 3, 200);
        if (titleErr != null) {
            errorMessage.setValue(titleErr);
            return;
        }
        String addrErr = InputValidator.validateLengthRange(address, "Street address", 3, 200);
        if (addrErr != null) {
            errorMessage.setValue(addrErr);
            return;
        }
        String cityErr = InputValidator.validateLengthRange(city, "City", 2, 100);
        if (cityErr != null) {
            errorMessage.setValue(cityErr);
            return;
        }
        String floorsErr = InputValidator.validateTotalFloors(totalFloors);
        if (floorsErr != null) {
            errorMessage.setValue(floorsErr);
            return;
        }
        String coordErr = InputValidator.validateCoordinates(latitude, longitude);
        if (coordErr != null) {
            errorMessage.setValue(coordErr);
            return;
        }
        String descErr = InputValidator.validateLengthRange(description, "Description", 10, 5000);
        if (descErr != null) {
            errorMessage.setValue(descErr);
            return;
        }
        if (photos.isEmpty()) {
            errorMessage.setValue("Add at least 1 building photo.");
            return;
        }

        PropertyDto editing = existingProperty.getValue();
        if (editing == null) {
            if (draftFlats.isEmpty()) {
                errorMessage.setValue("Add at least 1 flat before creating the building.");
                return;
            }
            for (FlatPayloadDto f : draftFlats) {
                if (f.getFloorNumber() != null && f.getFloorNumber() > totalFloors) {
                    errorMessage.setValue("Flat " + f.getFlatNumber() + " is on floor "
                            + f.getFloorNumber() + ", which is above " + totalFloors + " floors.");
                    return;
                }
            }
        } else {
            int highest = getHighestExistingFlatFloor();
            if (totalFloors < highest) {
                errorMessage.setValue("Floors cannot be below floor " + highest + ", where an existing flat is listed.");
                return;
            }
        }

        saving.setValue(true);
        errorMessage.setValue(null);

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
            submitBuildingRequest(editing, title.trim(), propertyType, address.trim(), city.trim(),
                    latitude, longitude, totalFloors, description.trim());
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
            List<MediaUploadItem> items = uploadRes.getData();
            if (items.size() != pendingIndices.size()) {
                saving.postValue(false);
                errorMessage.postValue("Some building photos failed to upload. Please try again.");
                return;
            }
            for (int i = 0; i < pendingIndices.size(); i++) {
                photos.get(pendingIndices.get(i)).mediaKey = items.get(i).getKey();
            }
            submitBuildingRequest(editing, title.trim(), propertyType, address.trim(), city.trim(),
                    latitude, longitude, totalFloors, description.trim());
        });
    }

    private void submitBuildingRequest(
            @Nullable PropertyDto editing,
            @NonNull String title,
            @NonNull String propertyType,
            @NonNull String address,
            @NonNull String city,
            double latitude,
            double longitude,
            int totalFloors,
            @NonNull String description
    ) {
        Set<String> uniqueKeys = new LinkedHashSet<>();
        for (EditorPhotoAdapter.PhotoItem item : photos) {
            if (item.mediaKey != null && !item.mediaKey.isEmpty()) {
                uniqueKeys.add(item.mediaKey);
            }
        }
        List<String> imageKeys = new ArrayList<>(uniqueKeys);
        if (imageKeys.isEmpty()) {
            saving.postValue(false);
            errorMessage.postValue("Add at least 1 building photo.");
            return;
        }

        if (editing == null) {
            CreatePropertyRequest req = new CreatePropertyRequest(
                    title, description, propertyType, address, city,
                    latitude, longitude, totalFloors, imageKeys, new ArrayList<>(draftFlats)
            );
            propertyRepository.createProperty(req, result -> {
                saving.postValue(false);
                if (result.isSuccess()) {
                    savedSuccess.postValue(new Event<>("Building created and listed."));
                } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                    errorMessage.postValue(result.getMessage());
                }
            });
        } else {
            UpdatePropertyRequest req = new UpdatePropertyRequest(
                    title, description, propertyType, address, city,
                    latitude, longitude, totalFloors, imageKeys
            );
            propertyRepository.updateProperty(editing.getId(), req, result -> {
                saving.postValue(false);
                if (result.isSuccess()) {
                    savedSuccess.postValue(new Event<>("Building changes saved."));
                } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                    errorMessage.postValue(result.getMessage());
                }
            });
        }
    }

    public void deleteBuilding() {
        PropertyDto editing = existingProperty.getValue();
        if (editing == null || editing.getId() == null || Boolean.TRUE.equals(saving.getValue())) return;

        saving.setValue(true);
        errorMessage.setValue(null);
        propertyRepository.deleteProperty(editing.getId(), result -> {
            saving.postValue(false);
            if (result.isSuccess()) {
                deletedSuccess.postValue(new Event<>("Building deleted."));
            } else if (result.getStatus() != ApiResult.Status.UNAUTHORIZED) {
                errorMessage.postValue(result.getMessage());
            }
        });
    }
}
