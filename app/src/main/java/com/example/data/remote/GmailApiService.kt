package com.example.data.remote

import com.example.data.model.GmailMessageDto
import com.example.data.model.GmailMessageListResponse
import com.example.data.model.ModifyGmailMessageRequest
import com.example.data.model.SendGmailMessageRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface GmailApiService {

    @GET("users/me/messages")
    suspend fun listMessages(
        @Header("Authorization") bearerToken: String,
        @Query("q") query: String? = null,
        @Query("labelIds") labelId: String? = null,
        @Query("maxResults") maxResults: Int = 20
    ): GmailMessageListResponse

    @GET("users/me/messages/{id}")
    suspend fun getMessage(
        @Header("Authorization") bearerToken: String,
        @Path("id") messageId: String,
        @Query("format") format: String = "full"
    ): GmailMessageDto

    @POST("users/me/messages/send")
    suspend fun sendMessage(
        @Header("Authorization") bearerToken: String,
        @Body request: SendGmailMessageRequest
    ): GmailMessageDto

    @POST("users/me/messages/{id}/modify")
    suspend fun modifyMessage(
        @Header("Authorization") bearerToken: String,
        @Path("id") messageId: String,
        @Body request: ModifyGmailMessageRequest
    ): GmailMessageDto

    @POST("users/me/messages/{id}/trash")
    suspend fun trashMessage(
        @Header("Authorization") bearerToken: String,
        @Path("id") messageId: String
    ): GmailMessageDto
}
