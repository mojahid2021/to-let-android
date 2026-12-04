package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

/** A property manager. The docs give no shape, so accept a flat row or a nested user, like the web client. */
public class ManagerDto {
    @SerializedName("id")
    private String id;

    @SerializedName("userId")
    private String userId;

    @SerializedName("email")
    private String email;

    @SerializedName("firstName")
    private String firstName;

    @SerializedName("lastName")
    private String lastName;

    @SerializedName("user")
    private ManagerDto user;

    /** The key DELETE /managers/:userId needs: userId, then user.id, then id. */
    public String getUserId() {
        if (userId != null) return userId;
        if (user != null && user.id != null) return user.id;
        return id;
    }

    public String getEmail() {
        return email != null ? email : (user != null ? user.email : null);
    }

    public String getDisplayName() {
        ManagerDto source = firstName != null || lastName != null ? this : user;
        if (source != null && (source.firstName != null || source.lastName != null)) {
            return ((source.firstName != null ? source.firstName : "") + " "
                    + (source.lastName != null ? source.lastName : "")).trim();
        }
        return getEmail();
    }
}
