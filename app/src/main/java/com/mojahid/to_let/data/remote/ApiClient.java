package com.mojahid.to_let.data.remote;

import androidx.annotation.NonNull;

import com.google.gson.Gson;
import com.mojahid.to_let.BuildConfig;
import com.mojahid.to_let.data.local.SessionManager;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class ApiClient {

    private final AuthApiService authApiService;
    private final UserApiService userApiService;
    private final MediaApiService mediaApiService;
    private final PropertyApiService propertyApiService;
    private final TourApiService tourApiService;
    private final BookingApiService bookingApiService;
    private final InspectionApiService inspectionApiService;
    private final DocumentApiService documentApiService;
    private final InquiryApiService inquiryApiService;
    private final BillApiService billApiService;
    private final DepositApiService depositApiService;
    private final MaintenanceApiService maintenanceApiService;
    private final EngagementApiService engagementApiService;
    private final NotificationApiService notificationApiService;
    private final AnnouncementApiService announcementApiService;
    private final DashboardApiService dashboardApiService;
    private final LegalApiService legalApiService;

    public ApiClient(@NonNull SessionManager sessionManager, @NonNull Gson gson) {
        OkHttpClient.Builder okHttpBuilder = new OkHttpClient.Builder()
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(45, TimeUnit.SECONDS)
                .addInterceptor(new AuthInterceptor(sessionManager));

        if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BODY);
            okHttpBuilder.addInterceptor(logging);
        }

        String baseUrl = BuildConfig.BASE_URL;
        if (!baseUrl.endsWith("/")) {
            baseUrl = baseUrl + "/";
        }

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(okHttpBuilder.build())
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build();

        this.authApiService = retrofit.create(AuthApiService.class);
        this.userApiService = retrofit.create(UserApiService.class);
        this.mediaApiService = retrofit.create(MediaApiService.class);
        this.propertyApiService = retrofit.create(PropertyApiService.class);
        this.tourApiService = retrofit.create(TourApiService.class);
        this.bookingApiService = retrofit.create(BookingApiService.class);
        this.inspectionApiService = retrofit.create(InspectionApiService.class);
        this.documentApiService = retrofit.create(DocumentApiService.class);
        this.inquiryApiService = retrofit.create(InquiryApiService.class);
        this.billApiService = retrofit.create(BillApiService.class);
        this.depositApiService = retrofit.create(DepositApiService.class);
        this.maintenanceApiService = retrofit.create(MaintenanceApiService.class);
        this.engagementApiService = retrofit.create(EngagementApiService.class);
        this.notificationApiService = retrofit.create(NotificationApiService.class);
        this.announcementApiService = retrofit.create(AnnouncementApiService.class);
        this.dashboardApiService = retrofit.create(DashboardApiService.class);
        this.legalApiService = retrofit.create(LegalApiService.class);
    }

    @NonNull
    public AuthApiService getAuthApiService() {
        return authApiService;
    }

    @NonNull
    public UserApiService getUserApiService() {
        return userApiService;
    }

    @NonNull
    public MediaApiService getMediaApiService() {
        return mediaApiService;
    }

    @NonNull
    public PropertyApiService getPropertyApiService() {
        return propertyApiService;
    }

    @NonNull
    public TourApiService getTourApiService() {
        return tourApiService;
    }

    @NonNull
    public BookingApiService getBookingApiService() {
        return bookingApiService;
    }

    @NonNull
    public InspectionApiService getInspectionApiService() {
        return inspectionApiService;
    }

    @NonNull
    public DocumentApiService getDocumentApiService() {
        return documentApiService;
    }

    @NonNull
    public BillApiService getBillApiService() {
        return billApiService;
    }

    @NonNull
    public EngagementApiService getEngagementApiService() {
        return engagementApiService;
    }

    @NonNull
    public LegalApiService getLegalApiService() {
        return legalApiService;
    }

    @NonNull
    public NotificationApiService getNotificationApiService() {
        return notificationApiService;
    }

    @NonNull
    public AnnouncementApiService getAnnouncementApiService() {
        return announcementApiService;
    }

    @NonNull
    public DashboardApiService getDashboardApiService() {
        return dashboardApiService;
    }

    @NonNull
    public DepositApiService getDepositApiService() {
        return depositApiService;
    }

    @NonNull
    public MaintenanceApiService getMaintenanceApiService() {
        return maintenanceApiService;
    }

    public InquiryApiService getInquiryApiService() {
        return inquiryApiService;
    }
}
