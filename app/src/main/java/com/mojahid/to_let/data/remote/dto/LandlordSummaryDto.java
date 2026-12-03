package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;

public class LandlordSummaryDto implements Serializable {
    @SerializedName("id")
    private String id;

    @SerializedName("firstName")
    private String firstName;

    @SerializedName("lastName")
    private String lastName;

    public String getId() {
        return id;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getFullName() {
        String first = firstName != null ? firstName.trim() : "";
        String last = lastName != null ? lastName.trim() : "";
        if (first.isEmpty()) return last;
        if (last.isEmpty()) return first;
        return first + " " + last;
    }

    public String getInitials() {
        String first = firstName != null ? firstName.trim() : "";
        String last = lastName != null ? lastName.trim() : "";
        StringBuilder sb = new StringBuilder();
        if (!first.isEmpty()) sb.append(Character.toUpperCase(first.charAt(0)));
        if (!last.isEmpty()) sb.append(Character.toUpperCase(last.charAt(0)));
        return sb.length() > 0 ? sb.toString() : "L";
    }
}
