package com.example.androidgk.data.models

data class User(
    val id: String = "",
    val username: String = "",
    val email: String = "",
    val role: String = "user", // "admin" or "user"
    val filePath: String = "",
    val profileImageUrl: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class UserRole {
    ADMIN, USER
}