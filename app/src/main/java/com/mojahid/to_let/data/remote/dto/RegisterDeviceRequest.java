package com.mojahid.to_let.data.remote.dto;

public class RegisterDeviceRequest {
    private final String token;
    private final String platform;

    public RegisterDeviceRequest(String token, String platform) {
        this.token = token;
        this.platform = platform;
    }
}
