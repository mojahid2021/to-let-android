package com.mojahid.to_let.data.local;

public final class PermissionConstants {

    private PermissionConstants() {
    }

    // Auth & Session
    public static final String AUTH_PROFILE_VIEW = "auth.profile.view";
    public static final String AUTH_SESSION_DELETE = "auth.session.delete";
    public static final String AUTH_PASSWORD_UPDATE = "auth.password.update";

    // Users & Upgrade Requests
    public static final String USER_PROFILE_VIEW = "user.profile.view";
    public static final String USER_PROFILE_UPDATE = "user.profile.update";
    public static final String USER_UPGRADE_REQUEST_CREATE = "user.upgrade-request.create";
    public static final String USER_UPGRADE_REQUEST_VIEW = "user.upgrade-request.view";

    // Properties & Flats
    public static final String PROPERTY_MY_PROPERTIES_VIEW = "property.my-properties.view";
    public static final String PROPERTY_CREATE = "property.property.create";
    public static final String PROPERTY_UPDATE = "property.property.update";
    public static final String PROPERTY_DELETE = "property.property.delete";
    public static final String FLAT_CREATE = "property.flat.create";
    public static final String FLAT_UPDATE = "property.flat.update";
    public static final String FLAT_DELETE = "property.flat.delete";

    // Bookings
    public static final String BOOKING_APPLICATION_CREATE = "booking.application.create";
    public static final String BOOKING_MY_APPLICATIONS_VIEW = "booking.my-applications.view";
    public static final String BOOKING_PROPERTY_APPLICATIONS_VIEW = "booking.property-applications.view";
    public static final String BOOKING_APPLICATION_STATUS_UPDATE = "booking.application-status.update";

    // Tours
    public static final String TOUR_REQUEST_CREATE = "tour.request.create";
    public static final String TOUR_MY_REQUESTS_VIEW = "tour.my-requests.view";
    public static final String TOUR_PROPERTY_REQUESTS_VIEW = "tour.property-requests.view";
    public static final String TOUR_REQUEST_STATUS_UPDATE = "tour.request-status.update";

    // Inquiries
    public static final String INQUIRY_THREAD_CREATE = "inquiry.thread.create";
    public static final String INQUIRY_MY_THREADS_VIEW = "inquiry.my-threads.view";
    public static final String INQUIRY_THREAD_MESSAGES_VIEW = "inquiry.thread-messages.view";
    public static final String INQUIRY_THREAD_MESSAGE_CREATE = "inquiry.thread-message.create";

    // Media
    public static final String MEDIA_FILE_CREATE = "media.file.create";

    // Bills and payments (landlord)
    public static final String BILL_BILL_VIEW = "bill.bill.view";
    public static final String BILL_SUMMARY_VIEW = "bill.summary.view";
    public static final String BILL_RENTAL_VIEW = "bill.rental.view";
    public static final String BILL_RENT_GENERATE = "bill.rent.generate";
    public static final String BILL_BILL_CREATE = "bill.bill.create";
    public static final String BILL_BILL_UPDATE = "bill.bill.update";
    public static final String BILL_STATUS_UPDATE = "bill.bill-status.update";
    public static final String BILL_PAYMENT_CREATE = "bill.bill-payment.create";
}
