package com.example.edulens // Kendi paket adınla değiştirmeyi unutma

data class ChatResponse(
    val choices: List<Choice>
)

data class Choice(
    val message: Message
)