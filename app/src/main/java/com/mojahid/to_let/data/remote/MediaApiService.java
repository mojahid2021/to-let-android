package com.mojahid.to_let.data.remote;

import com.mojahid.to_let.data.remote.dto.MediaUploadItem;

import java.util.List;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Query;

public interface MediaApiService {

    @Multipart
    @POST("api/v1/media/uploads")
    Call<List<MediaUploadItem>> uploadImages(
            @Query("purpose") String purpose,
            @Part List<MultipartBody.Part> images
    );
}
