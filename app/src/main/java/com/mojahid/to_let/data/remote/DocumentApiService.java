package com.mojahid.to_let.data.remote;

import androidx.annotation.Nullable;

import com.mojahid.to_let.data.remote.dto.CreateDocumentRequest;
import com.mojahid.to_let.data.remote.dto.DocumentDto;

import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Streaming;

public interface DocumentApiService {

    @POST("api/v1/documents")
    Call<DocumentDto> createDocument(@Body CreateDocumentRequest request);

    @GET("api/v1/documents")
    Call<List<DocumentDto>> getDocuments(
            @Nullable @Query("propertyId") String propertyId,
            @Nullable @Query("bookingId") String bookingId,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @Streaming
    @GET("api/v1/documents/{id}/file")
    Call<ResponseBody> downloadFile(@Path("id") String documentId);
}
