package com.mojahid.to_let.data.remote.dto;

import java.util.List;

/** Request bodies for the maintenance API. Gson omits null fields. */
public final class MaintenanceRequests {

    private MaintenanceRequests() {
    }

    public static class Create {
        final String bookingId;
        final String title;
        final String description;
        final String priority;
        final List<String> images;

        public Create(String bookingId, String title, String description, String priority, List<String> images) {
            this.bookingId = bookingId;
            this.title = title;
            this.description = description;
            this.priority = priority;
            this.images = images;
        }
    }

    public static class SetStatus {
        final String status;
        final String assignee;
        final Double cost;
        final String resolutionNote;
        final Boolean chargeTenant;

        public SetStatus(String status, String assignee, Double cost, String resolutionNote, Boolean chargeTenant) {
            this.status = status;
            this.assignee = assignee;
            this.cost = cost;
            this.resolutionNote = resolutionNote;
            this.chargeTenant = chargeTenant;
        }
    }
}
