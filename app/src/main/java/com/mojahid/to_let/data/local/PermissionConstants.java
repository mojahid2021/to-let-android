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
    public static final String USER_TENANT_VERIFICATION_CREATE = "user.tenant-verification.create";
    public static final String USER_TENANT_VERIFICATION_VIEW = "user.tenant-verification.view";
    public static final String USER_DATA_EXPORT = "user.data.export";
    public static final String USER_ACCOUNT_DELETE = "user.account.delete";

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
    public static final String BOOKING_LANDLORD_INBOX_VIEW = "booking.landlord-inbox.view";
    public static final String BOOKING_FLAT_APPLICATIONS_VIEW = "booking.flat-applications.view";
    public static final String BOOKING_APPLICATION_STATUS_UPDATE = "booking.application-status.update";
    public static final String BOOKING_RENTAL_RENEWAL_CREATE = "booking.rental-renewal.create";
    public static final String BOOKING_AGREEMENT_SIGN = "booking.agreement.sign";

    // Tours
    public static final String TOUR_REQUEST_CREATE = "tour.request.create";
    public static final String TOUR_MY_REQUESTS_VIEW = "tour.my-requests.view";
    public static final String TOUR_LANDLORD_INBOX_VIEW = "tour.landlord-inbox.view";
    public static final String TOUR_FLAT_REQUESTS_VIEW = "tour.flat-requests.view";
    public static final String TOUR_REQUEST_STATUS_UPDATE = "tour.request-status.update";
    public static final String TOUR_REQUEST_SCHEDULE_UPDATE = "tour.request-schedule.update";
    public static final String TOUR_SLOT_CREATE = "tour.slot.create";
    public static final String TOUR_SLOT_VIEW = "tour.slot.view";
    public static final String TOUR_SLOT_DELETE = "tour.slot.delete";

    // Inspections
    public static final String INSPECTION_REPORT_CREATE = "inspection.report.create";
    public static final String INSPECTION_REPORT_VIEW = "inspection.report.view";
    public static final String INSPECTION_REPORT_SIGN = "inspection.report.sign";

    // Documents
    public static final String DOCUMENT_DOCUMENT_CREATE = "document.document.create";
    public static final String DOCUMENT_DOCUMENT_VIEW = "document.document.view";
    public static final String DOCUMENT_FILE_VIEW = "document.file.view";

    // Inquiries
    public static final String INQUIRY_THREAD_CREATE = "inquiry.thread.create";
    public static final String INQUIRY_MY_THREADS_VIEW = "inquiry.my-threads.view";
    public static final String INQUIRY_THREAD_MESSAGES_VIEW = "inquiry.thread-messages.view";
    public static final String INQUIRY_THREAD_MESSAGE_CREATE = "inquiry.thread-message.create";
    public static final String INQUIRY_THREAD_READ_UPDATE = "inquiry.thread-read.update";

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
    public static final String BILL_MY_BILLS_VIEW = "bill.my-bills.view";
    public static final String BILL_PAYMENT_REVERSE = "bill.bill-payment.reverse";
    public static final String BILL_INVOICE_VIEW = "bill.invoice.view";
    public static final String BILL_RECEIPT_VIEW = "bill.receipt.view";
    public static final String BILL_EXPORT_VIEW = "bill.export.view";
    public static final String BILL_METER_READING_CREATE = "bill.meter-reading.create";
    public static final String BILL_METER_READING_VIEW = "bill.meter-reading.view";
    public static final String BILL_METER_BILL_CREATE = "bill.meter-bill.create";

    // Deposits and advance rent
    public static final String DEPOSIT_CREATE = "deposit.deposit.create";
    public static final String DEPOSIT_VIEW = "deposit.deposit.view";
    public static final String DEPOSIT_MY_VIEW = "deposit.my-deposits.view";
    public static final String DEPOSIT_TRANSACTION_CREATE = "deposit.transaction.create";

    // Maintenance
    public static final String MAINTENANCE_REQUEST_CREATE = "maintenance.request.create";
    public static final String MAINTENANCE_MY_REQUESTS_VIEW = "maintenance.my-requests.view";
    public static final String MAINTENANCE_PROPERTY_REQUESTS_VIEW = "maintenance.property-requests.view";
    public static final String MAINTENANCE_STATUS_UPDATE = "maintenance.request-status.update";

    // Notifications
    public static final String NOTIFICATION_MY_NOTIFICATIONS_VIEW = "notification.my-notifications.view";
    public static final String NOTIFICATION_UNREAD_COUNT_VIEW = "notification.unread-count.view";
    public static final String NOTIFICATION_READ_STATUS_UPDATE = "notification.read-status.update";
    public static final String NOTIFICATION_READ_ALL_UPDATE = "notification.read-all.update";
    public static final String NOTIFICATION_DEVICE_CREATE = "notification.device.create";
    public static final String NOTIFICATION_DEVICE_DELETE = "notification.device.delete";

    // Dashboard
    public static final String DASHBOARD_LANDLORD_VIEW = "dashboard.landlord.view";

    // Favorites, saved searches, reviews, reports, listing publishing
    public static final String FAVORITE_MY_FAVORITES_VIEW = "favorite.my-favorites.view";
    public static final String FAVORITE_FAVORITE_CREATE = "favorite.favorite.create";
    public static final String FAVORITE_FAVORITE_DELETE = "favorite.favorite.delete";
    public static final String SEARCH_SAVED_SEARCH_VIEW = "search.saved-search.view";
    public static final String SEARCH_SAVED_SEARCH_CREATE = "search.saved-search.create";
    public static final String SEARCH_SAVED_SEARCH_DELETE = "search.saved-search.delete";
    public static final String REVIEW_REVIEW_CREATE = "review.review.create";
    public static final String REVIEW_RECEIVED_VIEW = "review.received.view";
    public static final String REPORT_REPORT_CREATE = "report.report.create";
    public static final String PROPERTY_LISTING_UPDATE = "property.listing.update";
    public static final String PROPERTY_RENT_HISTORY_VIEW = "property.rent-history.view";
    public static final String PROPERTY_FLAT_BATCH_CREATE = "property.flat-batch.create";
    public static final String PROPERTY_MANAGER_VIEW = "property.manager.view";
    public static final String PROPERTY_MANAGER_CREATE = "property.manager.create";
    public static final String PROPERTY_MANAGER_DELETE = "property.manager.delete";
}
