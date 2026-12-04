package com.mojahid.to_let.data.remote.dto;

/** Response of unread-count (`count`) and read-all (`updated`). */
public class NotificationCountDto {
    private int count;
    private int updated;

    public int getCount() {
        return count;
    }

    public int getUpdated() {
        return updated;
    }
}
