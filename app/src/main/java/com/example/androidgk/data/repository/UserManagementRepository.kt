package com.example.androidgk.data.repository

import com.example.androidgk.data.models.ManagedUser
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.tasks.await
import java.util.UUID

class UserManagementRepository {
    private val auth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()
    private val managedUsersCollection = "managed_users"
    private val usersCollection = "users"

    private fun usernameToEmail(username: String): String {
        return "${username.trim().lowercase()}@androidgk.local"
    }

    suspend fun getAllUsers(): Result<List<ManagedUser>> {
        return try {
            val snapshot = firestore.collection(managedUsersCollection)
                .orderBy("username", Query.Direction.ASCENDING)
                .get()
                .await()

            val users = snapshot.documents.map { doc ->
                ManagedUser(
                    id = doc.id,
                    username = doc.getString("username") ?: "",
                    password = doc.getString("password") ?: "",
                    role = doc.getString("role") ?: "user",
                    filePath = doc.getString("filePath") ?: ""
                )
            }

            Result.success(users)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createUser(user: ManagedUser): Result<Unit> {
        return try {
            val normalizedUsername = user.username.trim()
            val email = usernameToEmail(normalizedUsername)

            val defaultApp = FirebaseApp.getInstance()
            val tempAppName = "temp_auth_${UUID.randomUUID()}"
            val tempApp = FirebaseApp.initializeApp(defaultApp.applicationContext, defaultApp.options, tempAppName)
                ?: throw IllegalStateException("Không tạo được Firebase app tạm")

            val tempAuth = FirebaseAuth.getInstance(tempApp)
            val authResult = tempAuth.createUserWithEmailAndPassword(email, user.password).await()
            val newId = authResult.user?.uid ?: throw IllegalStateException("Không tạo được tài khoản Auth")

            val payload = mapOf(
                "username" to normalizedUsername,
                "password" to user.password,
                "role" to user.role,
                "filePath" to user.filePath
            )

            val batch = firestore.batch()
            batch.set(firestore.collection(managedUsersCollection).document(newId), payload)
            batch.set(firestore.collection(usersCollection).document(newId), payload)
            batch.commit().await()

            tempAuth.signOut()
            tempApp.delete()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun updateUser(user: ManagedUser): Result<Unit> {
        return try {
            val targetId = user.id
            val currentUserId = auth.currentUser?.uid

            if (currentUserId.isNullOrBlank()) {
                return Result.failure(IllegalStateException("Phiên đăng nhập đã hết, vui lòng đăng nhập lại"))
            }

            if (targetId.isBlank()) {
                return Result.failure(IllegalStateException("Thiếu userId khi cập nhật"))
            }
            if (currentUserId != null && targetId != currentUserId && auth.currentUser?.uid == currentUserId) {
                // Non-admin users can only update their own account.
                val currentRole = firestore.collection(usersCollection).document(currentUserId).get().await()
                    .getString("role") ?: "user"
                if (currentRole != "admin") {
                    return Result.failure(IllegalStateException("Bạn chỉ có thể cập nhật tài khoản của chính mình"))
                }
            }

            val existingUserDoc = firestore.collection(usersCollection).document(targetId).get().await()
            val currentStoredPassword = existingUserDoc.getString("password") ?: ""
            val currentStoredRole = existingUserDoc.getString("role") ?: "user"
            val currentStoredFilePath = existingUserDoc.getString("filePath") ?: ""
            val isSelfUpdate = targetId == currentUserId
            val isPasswordChanged = user.password.isNotBlank() && user.password != currentStoredPassword

            val passwordToSave = if (isSelfUpdate) {
                user.password.ifBlank { currentStoredPassword }
            } else {
                if (isPasswordChanged) user.password else currentStoredPassword
            }
            val roleToSave = if (isSelfUpdate) currentStoredRole else user.role
            val filePathToSave = user.filePath.ifBlank { currentStoredFilePath }

            if (isSelfUpdate && isPasswordChanged) {
                auth.currentUser?.updatePassword(user.password)?.await()
            } else if (!isSelfUpdate && isPasswordChanged) {
                val targetEmail = usernameToEmail(existingUserDoc.getString("username") ?: user.username)

                val defaultApp = FirebaseApp.getInstance()
                val tempAppName = "temp_auth_update_${UUID.randomUUID()}"
                val tempApp = FirebaseApp.initializeApp(defaultApp.applicationContext, defaultApp.options, tempAppName)
                    ?: throw IllegalStateException("Không tạo được Firebase app tạm")

                try {
                    val tempAuth = FirebaseAuth.getInstance(tempApp)
                    tempAuth.signInWithEmailAndPassword(targetEmail, currentStoredPassword).await()
                    tempAuth.currentUser?.updatePassword(user.password)?.await()
                    tempAuth.signOut()
                } finally {
                    tempApp.delete()
                }
            }

            val payload = mapOf(
                "username" to user.username.trim(),
                "password" to passwordToSave,
                "role" to roleToSave,
                "filePath" to filePathToSave
            )

            val usersDocRef = firestore.collection(usersCollection).document(targetId)
            val managedUsersDocRef = firestore.collection(managedUsersCollection).document(targetId)

            if (isSelfUpdate) {
                usersDocRef.set(payload, SetOptions.merge()).await()

                try {
                    managedUsersDocRef.set(payload, SetOptions.merge()).await()
                } catch (e: FirebaseFirestoreException) {
                    if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        throw e
                    }
                }
            } else {
                val batch = firestore.batch()
                batch.set(managedUsersDocRef, payload, SetOptions.merge())
                batch.set(usersDocRef, payload, SetOptions.merge())
                batch.commit().await()
            }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteUser(userId: String): Result<Unit> {
        return try {
            val currentUserId = auth.currentUser?.uid
            if (currentUserId != null && userId == currentUserId) {
                return Result.failure(IllegalStateException("Không thể xóa tài khoản đang đăng nhập"))
            }

            val targetUserDoc = firestore.collection(usersCollection).document(userId).get().await()
            if (!targetUserDoc.exists()) {
                return Result.failure(IllegalStateException("Không tìm thấy user cần xóa"))
            }

            val targetUsername = targetUserDoc.getString("username") ?: ""
            val targetPassword = targetUserDoc.getString("password") ?: ""

            if (targetUsername.isBlank() || targetPassword.isBlank()) {
                return Result.failure(IllegalStateException("Thiếu thông tin tài khoản để xóa trên Auth"))
            }

            val targetEmail = usernameToEmail(targetUsername)

            val defaultApp = FirebaseApp.getInstance()
            val tempAppName = "temp_auth_delete_${UUID.randomUUID()}"
            val tempApp = FirebaseApp.initializeApp(defaultApp.applicationContext, defaultApp.options, tempAppName)
                ?: throw IllegalStateException("Không tạo được Firebase app tạm")

            try {
                val tempAuth = FirebaseAuth.getInstance(tempApp)
                tempAuth.signInWithEmailAndPassword(targetEmail, targetPassword).await()
                tempAuth.currentUser?.delete()?.await()
                tempAuth.signOut()
            } finally {
                tempApp.delete()
            }

            val batch = firestore.batch()
            batch.delete(firestore.collection(managedUsersCollection).document(userId))
            batch.delete(firestore.collection(usersCollection).document(userId))
            batch.commit().await()

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchUsers(query: String): Result<List<ManagedUser>> {
        return try {
            val allUsersResult = getAllUsers()
            allUsersResult.map { users ->
                users.filter { user ->
                    user.username.contains(query, ignoreCase = true)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
