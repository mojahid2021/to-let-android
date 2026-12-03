package com.mojahid.to_let;

import android.app.Application;

import com.google.gson.Gson;
import com.mojahid.to_let.data.local.SessionEventBus;
import com.mojahid.to_let.data.local.SessionManager;
import com.mojahid.to_let.data.remote.ApiClient;
import com.mojahid.to_let.data.remote.ApiErrorParser;
import com.mojahid.to_let.data.repository.AuthRepository;
import com.mojahid.to_let.data.repository.BookingRepository;
import com.mojahid.to_let.data.repository.BillRepository;
import com.mojahid.to_let.data.repository.InquiryRepository;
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
    private InquiryRepository inquiryRepository;
    private BillRepository billRepository;

    @Override
    public void onCreate() {
        super.onCreate();
        Configuration.getInstance().setUserAgentValue(getPackageName());

        Gson gson = new Gson();
        sessionManager = new SessionManager(this, gson);
        sessionEventBus = new SessionEventBus();
        ApiClient apiClient = new ApiClient(sessionManager, gson);
        ApiErrorParser errorParser = new ApiErrorParser(gson);

        authRepository = new AuthRepository(apiClient.getAuthApiService(), sessionManager, errorParser);
        userRepository = new UserRepository(apiClient.getUserApiService(), sessionManager, errorParser, sessionEventBus);
        mediaRepository = new MediaRepository(apiClient.getMediaApiService(), sessionManager, errorParser, sessionEventBus);
        propertyRepository = new PropertyRepository(apiClient.getPropertyApiService(), sessionManager, errorParser, sessionEventBus);
        tourRepository = new TourRepository(apiClient.getTourApiService(), sessionManager, errorParser, sessionEventBus);
        bookingRepository = new BookingRepository(apiClient.getBookingApiService(), sessionManager, errorParser, sessionEventBus);
        inquiryRepository = new InquiryRepository(apiClient.getInquiryApiService(), sessionManager, errorParser, sessionEventBus);
        billRepository = new BillRepository(apiClient.getBillApiService(), sessionManager, errorParser, sessionEventBus);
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

    public BillRepository getBillRepository() {
        return billRepository;
    }

    public InquiryRepository getInquiryRepository() {
        return inquiryRepository;
    }
}
