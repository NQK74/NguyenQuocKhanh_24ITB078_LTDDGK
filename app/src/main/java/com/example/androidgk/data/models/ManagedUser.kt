package com.example.androidgk.data.models

data class ManagedUser(
    val id: String = "",
    val username: String = "",
    val password: String = "",
    val role: String = "user",
    val filePath: String = ""
)
