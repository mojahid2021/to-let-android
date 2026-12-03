package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.util.Collections;
import java.util.List;

public class MeResponse {
    @SerializedName("id")
    private String id;

    @SerializedName("email")
    private String email;

    @SerializedName("firstName")
    private String firstName;

    @SerializedName("lastName")
    private String lastName;

    @SerializedName("phone")
    private String phone;

    @SerializedName("isActive")
    private boolean isActive;

    @SerializedName("isVerified")
    private boolean isVerified;

    @SerializedName("role")
    private String role;

    @SerializedName("permissions")
    private List<String> permissions;

    @SerializedName("createdAt")
    private String createdAt;

    public String getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getPhone() {
        return phone;
    }

    public boolean isActive() {
        return isActive;
    }

    public boolean isVerified() {
        return isVerified;
    }

    public String getRole() {
        return role;
    }

    public List<String> getPermissions() {
        return permissions != null ? permissions : Collections.emptyList();
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public UserDto toUserDto() {
        return new UserDto(id, email, firstName, lastName, phone, isActive, isVerified, role, createdAt);
    }
}
