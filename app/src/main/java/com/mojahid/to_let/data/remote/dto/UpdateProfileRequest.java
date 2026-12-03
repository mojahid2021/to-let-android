package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class UpdateProfileRequest {
    @SerializedName("firstName")
    private final String firstName;

    @SerializedName("lastName")
    private final String lastName;

    public UpdateProfileRequest(String firstName, String lastName) {
        this.firstName = firstName;
        this.lastName = lastName;
    }
}
