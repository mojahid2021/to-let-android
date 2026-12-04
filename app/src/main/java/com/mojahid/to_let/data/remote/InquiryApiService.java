package com.mojahid.to_let.data.remote;

import androidx.annotation.Nullable;

import com.mojahid.to_let.data.remote.dto.InquiryMessageDto;
import com.mojahid.to_let.data.remote.dto.InquiryReadDto;
import com.mojahid.to_let.data.remote.dto.InquiryThreadDto;
import com.mojahid.to_let.data.remote.dto.ReplyInquiryRequest;
import com.mojahid.to_let.data.remote.dto.StartInquiryRequest;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface InquiryApiService {

    @POST("api/v1/inquiries")
    Call<InquiryThreadDto> startOrContinueInquiry(@Body StartInquiryRequest request);

    @GET("api/v1/inquiries/my-threads")
    Call<List<InquiryThreadDto>> getMyThreads(
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @GET("api/v1/inquiries/thread/{threadId}")
    Call<InquiryThreadDto> getThreadMessages(
            @Path("threadId") String threadId,
            @Nullable @Query("page") Integer page,
            @Nullable @Query("limit") Integer limit
    );

    @POST("api/v1/inquiries/thread/{threadId}/read")
    Call<InquiryReadDto> markThreadRead(@Path("threadId") String threadId);

    @POST("api/v1/inquiries/thread/{threadId}/messages")
    Call<InquiryMessageDto> replyToThread(
            @Path("threadId") String threadId,
            @Body ReplyInquiryRequest request
    );
}
