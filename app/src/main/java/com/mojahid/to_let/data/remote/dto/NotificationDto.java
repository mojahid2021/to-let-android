package com.mojahid.to_let.data.remote.dto;

import com.google.gson.JsonObject;

public class NotificationDto {
    private String id;
    private String type;
    private String title;
    private String body;
    private JsonObject data;
    private String readAt;
    private String createdAt;

    public String getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getBody() {
        return body;
    }

    public JsonObject getData() {
        return data;
    }

    public String getReadAt() {
        return readAt;
    }

    public boolean isRead() {
        return readAt != null;
    }

    public String getCreatedAt() {
        return createdAt;
    }
}
