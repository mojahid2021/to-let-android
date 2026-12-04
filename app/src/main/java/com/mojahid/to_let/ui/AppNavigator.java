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

    void openBuildingDetail(@NonNull String propertyId);

    void openFlatDetail(@NonNull PropertyDto property, @NonNull FlatDto flat);

    void openNeighborhoods();

    void openNeighborhood(@NonNull String slug);

    void openInfoPage(@NonNull InfoPage page);

    void openContact();

    void openListYourHome();

    // Tenant visits and applications
    void openBookVisit(@NonNull PropertyDto property);

    void openApplyFlat(@NonNull PropertyDto property, @NonNull FlatDto initialFlat);

    void openApplicationDetail(@NonNull List<BookingDto> applicationRows);

    // Dashboard sections (website: DashboardShell)
    void openTourRequests();

    void openApplications();

    void openMyProperties();

    void openInquiries();

    void openBills();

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

    // Landlord workspace
    void openBuildingEditor(@Nullable PropertyDto existingProperty);

    void openFlatEditorForProperty(@NonNull PropertyDto property, @Nullable FlatDto existingFlat);

    void openFlatEditorForDraft(int totalFloors, @Nullable FlatPayloadDto existingDraft);

    void openApplicationReview(@NonNull BookingDto booking);
}
