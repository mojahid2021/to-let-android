package com.mojahid.to_let;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.mojahid.to_let.data.remote.dto.BookingDto;
import com.mojahid.to_let.data.remote.dto.FlatDto;
import com.mojahid.to_let.data.remote.dto.InquiryMessageDto;
import com.mojahid.to_let.data.remote.dto.InquiryThreadDto;
import com.mojahid.to_let.data.remote.dto.PropertyDto;
import com.mojahid.to_let.data.remote.dto.TourDto;
import com.mojahid.to_let.ui.landlord.LandlordDashboardViewModel;
import com.mojahid.to_let.ui.messages.ChatViewModel;
import com.mojahid.to_let.ui.tenant.applications.TenantApplicationsViewModel;
import com.mojahid.to_let.ui.tenant.flat.FlatDetailViewModel;
import com.mojahid.to_let.ui.tenant.home.TenantHomeViewModel;
import com.mojahid.to_let.util.DateTimeUtils;
import com.mojahid.to_let.util.MediaUrlHelper;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;

public class RentalDomainLogicTest {

    private final Gson gson = new Gson();

    private FlatDto flat(String id, String flatNumber, String status) {
        String json = "{"
                + "\"id\":\"" + id + "\","
                + "\"propertyId\":\"prop-1\","
                + "\"flatNumber\":\"" + flatNumber + "\","
                + "\"floorNumber\":2,"
                + "\"bedrooms\":3,"
                + "\"bathrooms\":2,"
                + "\"rentAmount\":24000,"
                + "\"status\":\"" + status + "\""
                + "}";
        return gson.fromJson(json, FlatDto.class);
    }

    private TourDto tour(String id, String propertyId, String status, String scheduledAt) {
        String json = "{"
                + "\"id\":\"" + id + "\","
                + "\"propertyId\":\"" + propertyId + "\","
                + "\"tenantId\":\"user-1\","
                + "\"scheduledAt\":\"" + scheduledAt + "\","
                + "\"status\":\"" + status + "\""
                + "}";
        return gson.fromJson(json, TourDto.class);
    }

    private BookingDto booking(String id, String applicationId, String propertyId, String flatId, String status) {
        String appPart = applicationId != null ? "\"applicationId\":\"" + applicationId + "\"," : "";
        String json = "{"
                + "\"id\":\"" + id + "\","
                + appPart
                + "\"propertyId\":\"" + propertyId + "\","
                + "\"flatId\":\"" + flatId + "\","
                + "\"tenantId\":\"user-1\","
                + "\"startDate\":\"2027-01-01T00:00:00.000Z\","
                + "\"status\":\"" + status + "\","
                + "\"createdAt\":\"2026-11-15T10:00:00.000Z\""
                + "}";
        return gson.fromJson(json, BookingDto.class);
    }

    @Test
    public void computeStepState_transitionsThroughVisitApplyAndApproval() {
        FlatDto availableFlat = flat("flat-1", "2A", "AVAILABLE");
        FlatDto rentedFlat = flat("flat-2", "2B", "RENTED");

        String futureIso = DateTimeUtils.toIsoUtc(new Date(System.currentTimeMillis() + 3_600_000L));
        String pastIso = DateTimeUtils.toIsoUtc(new Date(System.currentTimeMillis() - 3_600_000L));

        FlatDetailViewModel.FlatStepState ownState = FlatDetailViewModel.computeStepState(
                "prop-1", availableFlat, true, Collections.emptyList(), Collections.emptyList()
        );
        assertEquals(FlatDetailViewModel.ActionMode.OWN_BUILDING, ownState.actionMode);
        assertFalse(ownState.ctaEnabled);

        FlatDetailViewModel.FlatStepState rentedState = FlatDetailViewModel.computeStepState(
                "prop-1", rentedFlat, false, Collections.emptyList(), Collections.emptyList()
        );
        assertEquals(FlatDetailViewModel.ActionMode.FLAT_RENTED, rentedState.actionMode);
        assertFalse(rentedState.ctaEnabled);

        FlatDetailViewModel.FlatStepState initial = FlatDetailViewModel.computeStepState(
                "prop-1", availableFlat, false, Collections.emptyList(), Collections.emptyList()
        );
        assertEquals(FlatDetailViewModel.ActionMode.BOOK_VISIT, initial.actionMode);
        assertTrue(initial.step1Active);
        assertFalse(initial.step2Active);

        FlatDetailViewModel.FlatStepState upcoming = FlatDetailViewModel.computeStepState(
                "prop-1",
                availableFlat,
                false,
                Collections.singletonList(tour("t-1", "prop-1", "CONFIRMED", futureIso)),
                Collections.emptyList()
        );
        assertEquals(FlatDetailViewModel.ActionMode.VIEW_VISIT, upcoming.actionMode);
        assertNotNull(upcoming.relevantTour);

        FlatDetailViewModel.FlatStepState eligibleToApply = FlatDetailViewModel.computeStepState(
                "prop-1",
                availableFlat,
                false,
                Collections.singletonList(tour("t-2", "prop-1", "CONFIRMED", pastIso)),
                Collections.emptyList()
        );
        assertEquals(FlatDetailViewModel.ActionMode.APPLY_NOW, eligibleToApply.actionMode);
        assertTrue(eligibleToApply.step1Done);
        assertTrue(eligibleToApply.step2Active);

        FlatDetailViewModel.FlatStepState applied = FlatDetailViewModel.computeStepState(
                "prop-1",
                availableFlat,
                false,
                Collections.singletonList(tour("t-2", "prop-1", "CONFIRMED", pastIso)),
                Collections.singletonList(booking("b-1", "app-1", "prop-1", "flat-1", "APPROVED"))
        );
        assertEquals(FlatDetailViewModel.ActionMode.VIEW_APPLICATION, applied.actionMode);
        assertTrue(applied.step3Done);
        assertNotNull(applied.relevantBooking);
    }

    @Test
    public void groupAndFilterApplications_combinesMultiFlatApplications() {
        List<BookingDto> rows = Arrays.asList(
                booking("b-1", "app-1", "prop-1", "flat-1", "PENDING"),
                booking("b-2", "app-1", "prop-1", "flat-2", "REJECTED"),
                booking("b-3", "app-2", "prop-1", "flat-3", "CANCELLED"),
                booking("b-4", null, "prop-2", "flat-4", "APPROVED")
        );

        List<TenantApplicationsViewModel.ApplicationGroup> groups =
                TenantApplicationsViewModel.groupBookingsByApplicationId(rows);
        assertEquals(3, groups.size());
        assertEquals(2, groups.get(0).rows.size());
        assertEquals("PENDING", groups.get(0).getAggregateStatus());
        assertTrue(groups.get(0).hasCancelableRow());
        assertFalse(groups.get(1).hasCancelableRow());
        assertEquals("APPROVED", groups.get(2).getAggregateStatus());

        assertEquals(
                2,
                TenantApplicationsViewModel.filterApplicationGroups(
                        groups, TenantApplicationsViewModel.FILTER_OPEN
                ).size()
        );
        assertEquals(
                1,
                TenantApplicationsViewModel.filterApplicationGroups(
                        groups, TenantApplicationsViewModel.FILTER_CLOSED
                ).size()
        );
    }

    @Test
    public void isOutgoingMessage_checksSenderIdAndSenderSideFallback() {
        InquiryThreadDto thread = gson.fromJson(
                "{\"id\":\"th-1\",\"tenantId\":\"u-tenant\",\"landlordId\":\"u-landlord\"}",
                InquiryThreadDto.class
        );
        InquiryMessageDto byId = gson.fromJson(
                "{\"id\":\"m-1\",\"senderId\":\"u-tenant\",\"message\":\"Hello\"}",
                InquiryMessageDto.class
        );
        InquiryMessageDto byInquirerSide = gson.fromJson(
                "{\"id\":\"m-2\",\"senderSide\":\"inquirer\",\"message\":\"Hi\"}",
                InquiryMessageDto.class
        );
        InquiryMessageDto byOwnerSide = gson.fromJson(
                "{\"id\":\"m-3\",\"senderSide\":\"owner\",\"message\":\"Welcome\"}",
                InquiryMessageDto.class
        );

        assertTrue(ChatViewModel.isOutgoingMessage("u-tenant", thread, byId));
        assertFalse(ChatViewModel.isOutgoingMessage("u-landlord", thread, byId));
        assertTrue(ChatViewModel.isOutgoingMessage("u-tenant", thread, byInquirerSide));
        assertFalse(ChatViewModel.isOutgoingMessage("u-landlord", thread, byInquirerSide));
        assertTrue(ChatViewModel.isOutgoingMessage("u-landlord", thread, byOwnerSide));
        assertFalse(ChatViewModel.isOutgoingMessage(null, thread, byOwnerSide));
    }

    @Test
    public void landlordKpisAndNextUpcomingTour_computeAccurateCounts() {
        PropertyDto property = gson.fromJson(
                "{"
                        + "\"id\":\"prop-1\","
                        + "\"flats\":["
                        + "  {\"id\":\"f-1\",\"status\":\"AVAILABLE\"},"
                        + "  {\"id\":\"f-2\",\"status\":\"RENTED\"},"
                        + "  {\"id\":\"f-3\",\"status\":\"AVAILABLE\"}"
                        + "]"
                        + "}",
                PropertyDto.class
        );

        String in2Days = DateTimeUtils.toIsoUtc(new Date(System.currentTimeMillis() + 2L * 86_400_000L));
        String in4Days = DateTimeUtils.toIsoUtc(new Date(System.currentTimeMillis() + 4L * 86_400_000L));
        String in10Days = DateTimeUtils.toIsoUtc(new Date(System.currentTimeMillis() + 10L * 86_400_000L));

        List<TourDto> tours = Arrays.asList(
                tour("t-1", "prop-1", "CONFIRMED", in4Days),
                tour("t-2", "prop-1", "PENDING", in2Days),
                tour("t-3", "prop-1", "CANCELLED", in2Days),
                tour("t-4", "prop-1", "PENDING", in10Days)
        );
        List<BookingDto> bookings = Arrays.asList(
                booking("b-1", "a-1", "prop-1", "f-1", "PENDING"),
                booking("b-2", "a-2", "prop-1", "f-2", "APPROVED")
        );

        LandlordDashboardViewModel.DashboardKpis kpis = LandlordDashboardViewModel.computeKpis(
                Collections.singletonList(property), tours, bookings
        );
        assertEquals(2, kpis.freeFlatsCount);
        assertEquals(2, kpis.visitsThisWeekCount);
        assertEquals(3, kpis.needsReplyCount); // 2 pending tours + 1 pending booking

        TourDto nearest = TenantHomeViewModel.pickNearestUpcomingTour(tours);
        assertNotNull(nearest);
        assertEquals("t-2", nearest.getId());
    }

    @Test
    public void mediaUrlHelperAndDateTimeUtils_formatExpectedValues() {
        String base = BuildConfig.BASE_URL.endsWith("/")
                ? BuildConfig.BASE_URL
                : BuildConfig.BASE_URL + "/";

        assertNull(MediaUrlHelper.buildViewUrl(" "));
        assertEquals("https://cdn.example.com/a.jpg", MediaUrlHelper.buildViewUrl("https://cdn.example.com/a.jpg"));
        assertEquals(base + "api/v1/media/view/properties/p1.jpg", MediaUrlHelper.buildViewUrl("properties/p1.jpg"));
        assertEquals(base + "api/v1/media/view/properties/p1.jpg", MediaUrlHelper.buildViewUrl("/api/v1/media/view/properties/p1.jpg"));

        Date parsed = DateTimeUtils.parseIsoUtc("2026-12-03T10:30:00.000Z");
        assertNotNull(parsed);
        assertEquals("2026-12-03T10:30:00.000Z", DateTimeUtils.toIsoUtc(parsed));
        assertEquals("৳ 25,000", DateTimeUtils.formatCurrencyBdt(25000));
    }
}
