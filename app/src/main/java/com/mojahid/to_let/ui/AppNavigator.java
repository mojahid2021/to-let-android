package com.mojahid.to_let.ui;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.FlatPayloadDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.ui.info.InfoPage;

import java.util.List;

public interface AppNavigator extends AuthNavigator {

    void navigateToMainShell();

    void switchShellTab(int tabIndex);

    void openLoginForAccount();

    void openExploreSearch();

    void openDrawerMenu();

    // Public discovery (website: Explore, Neighborhoods, static pages)
    void openSearchResults(
            @Nullable String city,
            @Nullable String propertyType,
            @Nullable Double minRent,
            @Nullable Double maxRent,
            @Nullable Integer bedrooms
    );

    /** Opens search results with the extra filters of a saved search (division, amenities, sort...). */
    void openSearchResults(
            @Nullable String city,
            @Nullable String propertyType,
            @Nullable Double minRent,
            @Nullable Double maxRent,
            @Nullable Integer bedrooms,
            @Nullable java.util.Map<String, String> extras
    );

    void openBuildingDetail(@NonNull String propertyId);

    void openFlatDetail(@NonNull PropertyDto property, @NonNull FlatDto flat);

    void openNeighborhoods();

    void openNeighborhood(@NonNull String slug);

    void openInfoPage(@NonNull InfoPage page);

    void openContact();

    void openListYourHome();

    // Tenant visits and applications
    void openBookVisit(@NonNull PropertyDto property, @NonNull FlatDto flat);

    void openApplyFlat(@NonNull PropertyDto property, @NonNull FlatDto initialFlat);

    void openApplicationDetail(@NonNull List<BookingDto> applicationRows);

    // Dashboard sections (website: DashboardShell)
    void openDashboard();

    void openTourRequests();

    void openApplications();

    void openMyProperties();

    void openInquiries();

    void openBills();

    void openDeposits();

    void openMaintenance();

    void openNotifications();

    void openAnnouncements();

    void openLandlordSummary();

    // Messaging
    void openChatByThread(
            @NonNull String threadId,
            @NonNull String propertyId,
            @NonNull String propertyTitle
    );

    void openChatForProperty(
            @NonNull String propertyId,
            @NonNull String propertyTitle
    );

    // Profile and account
    void openEditProfile();

    void openChangePassword();

    void openBecomeLandlord();

    void openSavedSearches();

    void openReviewsReceived();

    void openTenantVerification();

    void openAccountData();

    // Landlord workspace
    void openBuildingEditor(@Nullable PropertyDto existingProperty);

    void openFlatEditorForProperty(@NonNull PropertyDto property, @Nullable FlatDto existingFlat);

    void openFlatEditorForDraft(int totalFloors, @Nullable FlatPayloadDto existingDraft);

    void openFlatEditorForDraft(
            int totalFloors,
            @Nullable FlatPayloadDto existingDraft,
            @Nullable Double initialLat,
            @Nullable Double initialLng
    );

    void openApplicationReview(@NonNull BookingDto booking);

    // Visit windows, flat-scoped lists, inspections and documents
    void openVisitSlots(@NonNull String flatId, @Nullable String label);

    void openFlatActivity(
            @NonNull String flatId, @NonNull String propertyId, @Nullable String label, boolean tours);

    void openInspections(@NonNull String bookingId, boolean asLandlord);

    /** Give a propertyId or a bookingId. */
    void openDocuments(@Nullable String propertyId, @Nullable String bookingId);
}
