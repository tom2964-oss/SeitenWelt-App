package com.example.data.model

import com.squareup.moshi.JsonClass

data class MailMessage(
    val id: String,
    val threadId: String,
    val senderName: String,
    val senderEmail: String,
    val to: String,
    val subject: String,
    val snippet: String,
    val body: String,
    val dateMillis: Long,
    val formattedDate: String,
    val isUnread: Boolean,
    val messageIdHeader: String? = null
)

@JsonClass(generateAdapter = true)
data class GmailMessageListResponse(
    val messages: List<GmailMessageRefDto>? = null,
    val resultSizeEstimate: Int? = null
)

@JsonClass(generateAdapter = true)
data class GmailMessageRefDto(
    val id: String,
    val threadId: String? = null
)

@JsonClass(generateAdapter = true)
data class GmailMessageDto(
    val id: String? = null,
    val threadId: String? = null,
    val labelIds: List<String>? = null,
    val snippet: String? = null,
    val internalDate: String? = null,
    val payload: GmailPayloadDto? = null
)

@JsonClass(generateAdapter = true)
data class GmailPayloadDto(
    val mimeType: String? = null,
    val headers: List<GmailHeaderDto>? = null,
    val body: GmailBodyDto? = null,
    val parts: List<GmailPayloadDto>? = null
)

@JsonClass(generateAdapter = true)
data class GmailHeaderDto(
    val name: String? = null,
    val value: String? = null
)

@JsonClass(generateAdapter = true)
data class GmailBodyDto(
    val size: Int? = null,
    val data: String? = null
)

@JsonClass(generateAdapter = true)
data class SendGmailMessageRequest(
    val raw: String,
    val threadId: String? = null
)

@JsonClass(generateAdapter = true)
data class ModifyGmailMessageRequest(
    val addLabelIds: List<String>? = null,
    val removeLabelIds: List<String>? = null
)
