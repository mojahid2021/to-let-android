package com.mojahid.to_let;

import android.app.Application;

import com.google.gson.Gson;
import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiClient;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.repository.AnnouncementRepository;
import com.mojahid.to_let.data.repository.AuthRepository;
import com.mojahid.to_let.data.repository.DashboardRepository;
import com.mojahid.to_let.data.repository.NotificationRepository;
import com.mojahid.to_let.data.repository.BookingRepository;
import com.mojahid.to_let.data.repository.BillRepository;
import com.mojahid.to_let.data.repository.DepositRepository;
import com.mojahid.to_let.data.repository.MaintenanceRepository;
import com.mojahid.to_let.data.repository.EngagementRepository;
import com.mojahid.to_let.data.repository.InquiryRepository;
import com.mojahid.to_let.data.repository.LegalRepository;
import com.mojahid.to_let.data.repository.MediaRepository;
import com.mojahid.to_let.data.repository.PropertyRepository;
import com.mojahid.to_let.data.repository.TourRepository;
import com.mojahid.to_let.data.repository.UserRepository;

import org.osmdroid.config.Configuration;

public class ToLetApplication extends Application {

    private SessionManager sessionManager;
    private SessionEventBus sessionEventBus;
    private AuthRepository authRepository;
    private UserRepository userRepository;
    private MediaRepository mediaRepository;
    private PropertyRepository propertyRepository;
    private TourRepository tourRepository;
    private BookingRepository bookingRepository;
    private com.mojahid.to_let.data.repository.InspectionRepository inspectionRepository;
    private com.mojahid.to_let.data.repository.DocumentRepository documentRepository;
    private InquiryRepository inquiryRepository;
    private BillRepository billRepository;
    private DepositRepository depositRepository;
    private MaintenanceRepository maintenanceRepository;
    private EngagementRepository engagementRepository;
    private NotificationRepository notificationRepository;
    private AnnouncementRepository announcementRepository;
    private DashboardRepository dashboardRepository;
    private LegalRepository legalRepository;

    @Override
    public void onCreate() {
        super.onCreate();
        Configuration.getInstance().setUserAgentValue(getPackageName());

        Gson gson = new Gson();
        sessionManager = new SessionManager(this, gson);
        sessionEventBus = new SessionEventBus();
        ApiClient apiClient = new ApiClient(sessionManager, gson);
        ApiErrorParser errorParser = new ApiErrorParser(gson);

        authRepository = new AuthRepository(apiClient.getAuthApiService(), sessionManager, errorParser, sessionEventBus);
        userRepository = new UserRepository(apiClient.getUserApiService(), sessionManager, errorParser, sessionEventBus);
        mediaRepository = new MediaRepository(apiClient.getMediaApiService(), sessionManager, errorParser, sessionEventBus);
        propertyRepository = new PropertyRepository(apiClient.getPropertyApiService(), sessionManager, errorParser, sessionEventBus);
        tourRepository = new TourRepository(apiClient.getTourApiService(), sessionManager, errorParser, sessionEventBus);
        bookingRepository = new BookingRepository(apiClient.getBookingApiService(), sessionManager, errorParser, sessionEventBus);
        inspectionRepository = new com.mojahid.to_let.data.repository.InspectionRepository(apiClient.getInspectionApiService(), sessionManager, errorParser, sessionEventBus);
        documentRepository = new com.mojahid.to_let.data.repository.DocumentRepository(apiClient.getDocumentApiService(), sessionManager, errorParser, sessionEventBus);
        inquiryRepository = new InquiryRepository(apiClient.getInquiryApiService(), sessionManager, errorParser, sessionEventBus);
        billRepository = new BillRepository(apiClient.getBillApiService(), sessionManager, errorParser, sessionEventBus);
        depositRepository = new DepositRepository(apiClient.getDepositApiService(), sessionManager, errorParser, sessionEventBus);
        maintenanceRepository = new MaintenanceRepository(apiClient.getMaintenanceApiService(), sessionManager, errorParser, sessionEventBus);
        engagementRepository = new EngagementRepository(apiClient.getEngagementApiService(), sessionManager, errorParser, sessionEventBus);
        notificationRepository = new NotificationRepository(apiClient.getNotificationApiService(), sessionManager, errorParser, sessionEventBus);
        announcementRepository = new AnnouncementRepository(apiClient.getAnnouncementApiService(), sessionManager, errorParser, sessionEventBus);
        dashboardRepository = new DashboardRepository(apiClient.getDashboardApiService(), sessionManager, errorParser, sessionEventBus);
        legalRepository = new LegalRepository(apiClient.getLegalApiService(), sessionManager, errorParser, sessionEventBus);
    }

    public SessionManager getSessionManager() {
        return sessionManager;
    }

    public SessionEventBus getSessionEventBus() {
        return sessionEventBus;
    }

    public AuthRepository getAuthRepository() {
        return authRepository;
    }

    public UserRepository getUserRepository() {
        return userRepository;
    }

    public LegalRepository getLegalRepository() {
        return legalRepository;
    }

    public MediaRepository getMediaRepository() {
        return mediaRepository;
    }

    public PropertyRepository getPropertyRepository() {
        return propertyRepository;
    }

    public TourRepository getTourRepository() {
        return tourRepository;
    }

    public BookingRepository getBookingRepository() {
        return bookingRepository;
    }

    public com.mojahid.to_let.data.repository.InspectionRepository getInspectionRepository() {
        return inspectionRepository;
    }

    public com.mojahid.to_let.data.repository.DocumentRepository getDocumentRepository() {
        return documentRepository;
    }

    public BillRepository getBillRepository() {
        return billRepository;
    }

    public EngagementRepository getEngagementRepository() {
        return engagementRepository;
    }

    public NotificationRepository getNotificationRepository() {
        return notificationRepository;
    }

    public AnnouncementRepository getAnnouncementRepository() {
        return announcementRepository;
    }

    public DashboardRepository getDashboardRepository() {
        return dashboardRepository;
    }

    public DepositRepository getDepositRepository() {
        return depositRepository;
    }

    public MaintenanceRepository getMaintenanceRepository() {
        return maintenanceRepository;
    }

    public InquiryRepository getInquiryRepository() {
        return inquiryRepository;
    }
}
