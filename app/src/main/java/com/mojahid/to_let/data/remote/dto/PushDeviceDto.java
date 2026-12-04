package com.mojahid.to_let.data.remote.dto;

public class PushDeviceDto {
    private String id;
    private String token;
    private String platform;
    private String createdAt;
    private String lastSeenAt;

    public String getId() {
        return id;
    }

    public String getToken() {
        return token;
    }

    public String getPlatform() {
        return platform;
    }
}
