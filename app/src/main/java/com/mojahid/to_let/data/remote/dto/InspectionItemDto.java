package com.mojahid.to_let.data.remote.dto;

import androidx.annotation.Nullable;

import com.google.gson.annotations.SerializedName;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

public class InspectionItemDto implements Serializable {
    @SerializedName("area")
    private final String area;

    @SerializedName("condition")
    private final String condition;

    @Nullable
    @SerializedName("note")
    private final String note;

    @SerializedName("imageKeys")
    private final List<String> imageKeys;

    public InspectionItemDto(String area, String condition, @Nullable String note, @Nullable List<String> imageKeys) {
        this.area = area;
        this.condition = condition;
        this.note = note;
        this.imageKeys = imageKeys;
    }

    public String getArea() {
        return area;
    }

    public String getCondition() {
        return condition;
    }

    @Nullable
    public String getNote() {
        return note;
    }

    public List<String> getImageKeys() {
        return imageKeys != null ? imageKeys : Collections.emptyList();
    }
}
