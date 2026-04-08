package com.example.androidgk.data.repository

import android.net.Uri
import com.example.androidgk.data.models.User
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import java.util.UUID

class AuthRepository {
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val storage = FirebaseStorage.getInstance()

    private fun usernameToEmail(username: String): String {
        return "${username.trim().lowercase()}@androidgk.local"
    }

    suspend fun register(username: String, password: String, role: String): Result<User> {
        return try {
            val normalizedUsername = username.trim()
            if (normalizedUsername.isBlank()) {
                return Result.failure(IllegalArgumentException("Username không được để trống"))
            }

            val email = usernameToEmail(normalizedUsername)

            // Create user in Firebase Auth
            val result = auth.createUserWithEmailAndPassword(email, password).await()
            val userId = result.user?.uid ?: throw Exception("User ID not found")

            val normalizedRole = if (role.lowercase() == "admin") "admin" else "user"

            // Create user document in Firestore
            val user = User(
                id = userId,
                username = normalizedUsername,
                email = "",
                role = normalizedRole
            )
            firestore.collection("users").document(userId).set(
                mapOf(
                    "username" to normalizedUsername,
                    "password" to password,
                    "role" to normalizedRole,
                    "filePath" to ""
                )
            ).await()

            // Keep admin user-management list in sync with newly registered accounts.
            firestore.collection("managed_users").document(userId).set(
                mapOf(
                    "username" to normalizedUsername,
                    "password" to password,
                    "role" to normalizedRole,
                    "filePath" to ""
                )
            ).await()

            // Keep flow aligned with requirement: register xong quay về đăng nhập.
            auth.signOut()

            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun login(username: String, password: String): Result<User> {
        return try {
            val normalizedUsername = username.trim()
            val email = usernameToEmail(normalizedUsername)

            auth.signInWithEmailAndPassword(email, password).await()
            val userId = auth.currentUser?.uid ?: throw Exception("User ID not found")
            
            val userDoc = firestore.collection("users").document(userId).get().await()
            val user = userDoc.toObject(User::class.java)?.copy(id = userDoc.id)
                ?: throw Exception("User data not found")
            
            Result.success(user)
        } catch (e: Exception) {
            if (e is FirebaseAuthException) {
                return Result.failure(Exception("Sai username hoặc mật khẩu. Nếu tài khoản được tạo trước đó, hãy tạo lại hoặc liên hệ admin."))
            }
            Result.failure(e)
        }
    }

    suspend fun logout(): Result<Unit> {
        return try {
            auth.signOut()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun getCurrentUser(): User? {
        val currentUser = auth.currentUser
        return if (currentUser != null) {
            User(
                id = currentUser.uid,
                email = currentUser.email ?: ""
            )
        } else {
            null
        }
    }

    suspend fun uploadProfileImage(imageUri: Uri, userId: String): Result<String> {
        return try {
            val fileName = "profile_$userId.jpg"
            val imageRef = storage.reference.child("profile_images/$fileName")
            
            imageRef.putFile(imageUri).await()
            val downloadUrl = imageRef.downloadUrl.await().toString()
            
            // Update user profile image URL in Firestore
            firestore.collection("users").document(userId)
                .update("profileImageUrl", downloadUrl).await()
            
            Result.success(downloadUrl)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun getUserById(userId: String): Result<User> {
        return try {
            val userDoc = firestore.collection("users").document(userId).get().await()
            val user = userDoc.toObject(User::class.java)?.copy(id = userDoc.id)
                ?: throw Exception("User not found")
            Result.success(user)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun isUserLoggedIn(): Boolean {
        return auth.currentUser != null
    }

    fun getCurrentUserId(): String? {
        return auth.currentUser?.uid
    }
}
