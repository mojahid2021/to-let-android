package com.mojahid.to_let.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public class MediaUploadItem {
    @SerializedName("key")
    private String key;

    @SerializedName("url")
    private String url;

    @SerializedName("contentType")
    private String contentType;

    @SerializedName("size")
    private long size;

    public String getKey() {
        return key;
    }

    public String getUrl() {
        return url;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSize() {
        return size;
    }
}
