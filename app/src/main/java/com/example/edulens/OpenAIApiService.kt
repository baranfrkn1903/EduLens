package com.example.edulens // Kendi paket adınla değiştirmeyi unutma

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Headers
import retrofit2.http.POST

interface OpenAIApiService {
    @Headers("Content-Type: application/json")
    @POST("v1/chat/completions")
    suspend fun sendMessage(
        @retrofit2.http.Header("Authorization") authHeader: String,
        @Body request: ChatRequest
    ): Response<ChatResponse>
}